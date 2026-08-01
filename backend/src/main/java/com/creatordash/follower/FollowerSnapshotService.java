package com.creatordash.follower;

import com.creatordash.common.exception.NotFoundException;
import com.creatordash.follower.dto.FollowerSnapshotRequest;
import com.creatordash.follower.dto.FollowerSnapshotResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FollowerSnapshotService {

    private final FollowerSnapshotRepository snapshotRepository;

    public FollowerSnapshotService(FollowerSnapshotRepository snapshotRepository) {
        this.snapshotRepository = snapshotRepository;
    }

    @Transactional(readOnly = true)
    public List<FollowerSnapshotResponse> list(UUID userId) {
        return snapshotRepository.findAllByUserIdOrderBySnapshotDateAsc(userId).stream()
                .map(FollowerSnapshotResponse::from)
                .toList();
    }

    /**
     * One snapshot per date: recording the same date twice overwrites the previous count.
     */
    @Transactional
    public FollowerSnapshotResponse record(UUID userId, FollowerSnapshotRequest request) {
        FollowerSnapshot snapshot = snapshotRepository
                .findByUserIdAndSnapshotDate(userId, request.snapshotDate())
                .map(existing -> {
                    existing.setFollowerCount(request.followerCount());
                    return existing;
                })
                .orElseGet(() -> snapshotRepository.save(
                        new FollowerSnapshot(userId, request.snapshotDate(), request.followerCount())));
        return FollowerSnapshotResponse.from(snapshot);
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        FollowerSnapshot snapshot = snapshotRepository.findById(id)
                .filter(s -> s.getUserId().equals(userId))
                .orElseThrow(() -> NotFoundException.of("Follower snapshot", id));
        snapshotRepository.delete(snapshot);
    }
}
