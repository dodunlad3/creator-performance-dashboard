package com.creatordash.review;

import com.creatordash.review.dto.StreamReviewRequest;
import com.creatordash.review.dto.StreamReviewResponse;
import com.creatordash.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/livestreams/{livestreamId}/review")
@Tag(name = "Post-stream reviews", description = "Retrospectives attached to livestreams")
public class StreamReviewController {

    private final StreamReviewService reviewService;

    public StreamReviewController(StreamReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping
    @Operation(summary = "Get the review for a livestream")
    public StreamReviewResponse get(@AuthenticationPrincipal UserPrincipal principal,
                                    @PathVariable UUID livestreamId) {
        return reviewService.getForLivestream(principal.getId(), livestreamId);
    }

    @PutMapping
    @Operation(summary = "Create or update the review for a livestream")
    public StreamReviewResponse upsert(@AuthenticationPrincipal UserPrincipal principal,
                                       @PathVariable UUID livestreamId,
                                       @Valid @RequestBody StreamReviewRequest request) {
        return reviewService.upsert(principal.getId(), livestreamId, request);
    }

    @DeleteMapping
    @Operation(summary = "Delete the review for a livestream")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal,
                                       @PathVariable UUID livestreamId) {
        reviewService.delete(principal.getId(), livestreamId);
        return ResponseEntity.noContent().build();
    }
}
