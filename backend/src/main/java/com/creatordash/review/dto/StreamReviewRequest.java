package com.creatordash.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record StreamReviewRequest(
        @Size(max = 5000, message = "Must be at most 5000 characters")
        String wentWell,

        @Size(max = 5000, message = "Must be at most 5000 characters")
        String wentPoorly,

        @Size(max = 5000, message = "Must be at most 5000 characters")
        String memorableMoments,

        @Size(max = 5000, message = "Must be at most 5000 characters")
        String clipTimestamps,

        @Size(max = 5000, message = "Must be at most 5000 characters")
        String technicalIssues,

        @Size(max = 5000, message = "Must be at most 5000 characters")
        String nextStreamIdeas,

        @Min(value = 1, message = "Rating must be between 1 and 10")
        @Max(value = 10, message = "Rating must be between 1 and 10")
        Integer rating
) {
}
