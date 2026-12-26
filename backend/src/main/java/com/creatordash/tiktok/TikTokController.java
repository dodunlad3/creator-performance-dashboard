package com.creatordash.tiktok;

import com.creatordash.common.exception.ConflictException;
import com.creatordash.common.exception.UnauthorizedException;
import com.creatordash.security.UserPrincipal;
import com.creatordash.tiktok.dto.SyncResultResponse;
import com.creatordash.tiktok.dto.TikTokStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tiktok")
@Tag(name = "TikTok integration", description = "Connect a TikTok account and import stats via the Display API")
public class TikTokController {

    private static final Logger log = LoggerFactory.getLogger(TikTokController.class);

    private final TikTokConnectionService connectionService;
    private final TikTokSyncService syncService;
    private final TikTokConnectionRepository connectionRepository;

    public TikTokController(TikTokConnectionService connectionService,
                            TikTokSyncService syncService,
                            TikTokConnectionRepository connectionRepository) {
        this.connectionService = connectionService;
        this.syncService = syncService;
        this.connectionRepository = connectionRepository;
    }

    @GetMapping("/status")
    @Operation(summary = "Connection status for the current user")
    public TikTokStatusResponse status(@AuthenticationPrincipal UserPrincipal principal) {
        return connectionRepository.findByUserId(principal.getId())
                .map(connection -> new TikTokStatusResponse(
                        connectionService.isConfigured(),
                        true,
                        connection.getTiktokDisplayName(),
                        connection.getLastSyncAt()))
                .orElseGet(() -> new TikTokStatusResponse(
                        connectionService.isConfigured(), false, null, null));
    }

    @GetMapping("/connect")
    @Operation(summary = "Get the TikTok authorization URL to start the OAuth flow")
    public Map<String, String> connect(@AuthenticationPrincipal UserPrincipal principal) {
        return Map.of("authorizationUrl", connectionService.buildAuthorizationUrl(principal.getId()));
    }

    /**
     * Public endpoint hit by TikTok's browser redirect. The signed state
     * parameter, not a session, identifies the dashboard user.
     */
    @GetMapping("/callback")
    @Operation(summary = "OAuth callback (redirects back to the web app)")
    public ResponseEntity<Void> callback(@RequestParam(required = false) String code,
                                         @RequestParam(required = false) String state,
                                         @RequestParam(required = false) String error) {
        // This is a page load in the user's browser, so every outcome goes back to the app.
        String redirect;
        if (code == null || state == null) {
            log.info("TikTok authorization not completed: {}", "access_denied".equals(error) ? "denied" : "error");
            redirect = connectionService.callbackRedirect("access_denied".equals(error) ? "denied" : "error");
        } else {
            try {
                redirect = connectionService.handleCallback(code, state);
            } catch (TikTokApiException | UnauthorizedException | ConflictException ex) {
                log.warn("TikTok connection failed: {}", ex.getMessage());
                redirect = connectionService.callbackRedirect("error");
            }
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirect)).build();
    }

    @PostMapping("/sync")
    @Operation(summary = "Import video stats and today's follower count from TikTok")
    public SyncResultResponse sync(@AuthenticationPrincipal UserPrincipal principal) {
        return syncService.sync(principal.getId());
    }

    @DeleteMapping
    @Operation(summary = "Disconnect the TikTok account and revoke its token")
    public ResponseEntity<Void> disconnect(@AuthenticationPrincipal UserPrincipal principal) {
        connectionService.disconnect(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
