package com.creatordash.follower.dto;

import com.creatordash.follower.FollowerSnapshot;
import java.time.LocalDate;
import java.util.UUID;

public record FollowerSnapshotResponse(
        UUID id,
        LocalDate snapshotDate,
        Integer followerCount,
        boolean demo
) {

    public static FollowerSnapshotResponse from(FollowerSnapshot snapshot) {
        return new FollowerSnapshotResponse(
                snapshot.getId(),
                snapshot.getSnapshotDate(),
                snapshot.getFollowerCount(),
                snapshot.isDemo());
    }
}
