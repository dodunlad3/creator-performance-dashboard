package com.creatordash.follower.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDate;

public record FollowerSnapshotRequest(
        @NotNull(message = "Date is required")
        LocalDate snapshotDate,

        @NotNull(message = "Follower count is required")
        @PositiveOrZero(message = "Follower count must be zero or positive")
        Integer followerCount
) {
}
