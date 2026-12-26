package com.creatordash.tiktok;

import com.creatordash.common.exception.ConflictException;
import com.creatordash.common.exception.NotFoundException;
import com.creatordash.common.exception.UnauthorizedException;
import com.creatordash.config.TikTokProperties;
import com.creatordash.security.JwtService;
import com.creatordash.security.TokenEncryptor;
import com.creatordash.tiktok.TikTokApi.TokenResponse;
import io.jsonwebtoken.Claims;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the OAuth connect/disconnect lifecycle for TikTok accounts.
 * The state parameter is a short-lived signed token bound to the dashboard
 * user, so the callback can never attach a TikTok account to someone else.
 */
@Service
public class TikTokConnectionService {

    private static final String AUTHORIZE_URL = "https://www.tiktok.com/v2/auth/authorize/";
    private static final String SCOPES = "user.info.basic,user.info.stats,video.list";

    private final TikTokProperties properties;
    private final TikTokApi tikTokApi;
    private final TikTokConnectionRepository connectionRepository;
    private final TokenEncryptor tokenEncryptor;
    private final JwtService jwtService;

    public TikTokConnectionService(TikTokProperties properties,
                                   TikTokApi tikTokApi,
                                   TikTokConnectionRepository connectionRepository,
                                   TokenEncryptor tokenEncryptor,
                                   JwtService jwtService) {
        this.properties = properties;
        this.tikTokApi = tikTokApi;
        this.connectionRepository = connectionRepository;
        this.tokenEncryptor = tokenEncryptor;
        this.jwtService = jwtService;
    }

    public boolean isConfigured() {
        return properties.configured();
    }

    public String buildAuthorizationUrl(UUID userId) {
        requireConfigured();
        String state = jwtService.generateStateToken(userId);
        return AUTHORIZE_URL
                + "?client_key=" + encode(properties.clientKey())
                + "&scope=" + encode(SCOPES)
                + "&response_type=code"
                + "&redirect_uri=" + encode(properties.redirectUri())
                + "&state=" + encode(state);
    }

    /**
     * Completes the OAuth flow after TikTok redirects back with a code.
     * @return the frontend URL to redirect the browser to.
     */
    @Transactional
    public String handleCallback(String code, String state) {
        requireConfigured();
        Claims claims = jwtService.parseStateToken(state);
        if (claims == null) {
            throw new UnauthorizedException("Invalid or expired TikTok authorization state");
        }
        UUID userId = UUID.fromString(claims.getSubject());

        TokenResponse tokens = tikTokApi.exchangeCode(code);
        TikTokConnection connection = connectionRepository.findByUserId(userId)
                .orElseGet(() -> new TikTokConnection(userId));
        applyTokens(connection, tokens);
        try {
            TikTokApi.UserInfo info = tikTokApi.fetchUserInfo(tokens.accessToken());
            connection.setTiktokDisplayName(info.displayName());
        } catch (TikTokApiException ex) {
            // Display name is cosmetic; the connection is still valid without it.
        }
        connectionRepository.save(connection);
        return callbackRedirect("connected");
    }

    /** Frontend URL carrying the outcome of the OAuth flow: connected, denied or error. */
    public String callbackRedirect(String outcome) {
        return properties.frontendRedirect() + "?tiktok=" + outcome;
    }

    @Transactional
    public void disconnect(UUID userId) {
        connectionRepository.findByUserId(userId).ifPresent(connection -> {
            tikTokApi.revoke(tokenEncryptor.decrypt(connection.getAccessToken()));
            connectionRepository.delete(connection);
        });
    }

    @Transactional(readOnly = true)
    public TikTokConnection getConnection(UUID userId) {
        return connectionRepository.findByUserId(userId)
                .orElseThrow(() -> NotFoundException.of("TikTok connection for user", userId));
    }

    /** Returns a currently valid (refreshing when necessary) decrypted access token. */
    @Transactional(noRollbackFor = TikTokApiException.class)
    public String validAccessToken(TikTokConnection connection) {
        if (connection.getAccessTokenExpiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return tokenEncryptor.decrypt(connection.getAccessToken());
        }
        TokenResponse refreshed = tikTokApi.refreshAccessToken(
                tokenEncryptor.decrypt(connection.getRefreshToken()));
        applyTokens(connection, refreshed);
        connectionRepository.save(connection);
        return refreshed.accessToken();
    }

    private void applyTokens(TikTokConnection connection, TokenResponse tokens) {
        connection.setOpenId(tokens.openId());
        connection.setAccessToken(tokenEncryptor.encrypt(tokens.accessToken()));
        connection.setRefreshToken(tokenEncryptor.encrypt(tokens.refreshToken()));
        connection.setAccessTokenExpiresAt(
                Instant.now().plusSeconds(tokens.expiresIn() == null ? 3600 : tokens.expiresIn()));
        connection.setScope(tokens.scope());
    }

    private void requireConfigured() {
        if (!properties.configured()) {
            throw new ConflictException(
                    "TikTok integration is not configured. Set TIKTOK_CLIENT_KEY and TIKTOK_CLIENT_SECRET.");
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
