package com.creatordash.security;

import com.creatordash.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Issues and validates short-lived HMAC-signed access tokens.
 * Refresh tokens are opaque random values managed by {@code AuthService}, not JWTs.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        if (properties.secret() == null || properties.secret().isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET is not configured. Generate one with: openssl rand -base64 48");
        }
        byte[] keyBytes = Decoders.BASE64.decode(properties.secret());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.properties = properties;
    }

    public String generateAccessToken(UUID userId, String email) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(properties.accessTokenTtl())))
                .signWith(key)
                .compact();
    }

    /**
     * Short-lived signed state parameter for OAuth flows (e.g. TikTok connect),
     * binding the callback to the initiating dashboard user.
     */
    public String generateStateToken(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim("purpose", "oauth_state")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(600)))
                .signWith(key)
                .compact();
    }

    /**
     * @return claims of a valid state token, or null when invalid, expired or
     * not an OAuth state token.
     */
    public Claims parseStateToken(String token) {
        Claims claims = parseToken(token);
        if (claims == null || !"oauth_state".equals(claims.get("purpose", String.class))) {
            return null;
        }
        return claims;
    }

    /**
     * @return claims of a valid access token, or null when invalid or expired.
     * Special-purpose tokens (such as OAuth state, which is visible in URLs) are
     * signed with the same key and must never authenticate a request.
     */
    public Claims parseAccessToken(String token) {
        Claims claims = parseToken(token);
        return claims == null || claims.get("purpose") != null ? null : claims;
    }

    private Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            return null;
        }
    }
}
