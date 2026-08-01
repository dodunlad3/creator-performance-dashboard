package com.creatordash.review.dto;

import com.creatordash.review.StreamReview;
import java.time.Instant;
import java.util.UUID;

public record StreamReviewResponse(
        UUID id,
        UUID livestreamId,
        String wentWell,
        String wentPoorly,
        String memorableMoments,
        String clipTimestamps,
        String technicalIssues,
        String nextStreamIdeas,
        Integer rating,
        Instant updatedAt
) {

    public static StreamReviewResponse from(StreamReview review) {
        return new StreamReviewResponse(
                review.getId(),
                review.getLivestreamId(),
                review.getWentWell(),
                review.getWentPoorly(),
                review.getMemorableMoments(),
                review.getClipTimestamps(),
                review.getTechnicalIssues(),
                review.getNextStreamIdeas(),
                review.getRating(),
                review.getUpdatedAt());
    }
}
