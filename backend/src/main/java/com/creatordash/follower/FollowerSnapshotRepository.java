package com.creatordash.follower;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FollowerSnapshotRepository extends JpaRepository<FollowerSnapshot, UUID> {

    Optional<FollowerSnapshot> findByUserIdAndSnapshotDate(UUID userId, LocalDate snapshotDate);

    List<FollowerSnapshot> findAllByUserIdOrderBySnapshotDateAsc(UUID userId);

    List<FollowerSnapshot> findAllByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
            UUID userId, LocalDate from, LocalDate to);

    Optional<FollowerSnapshot> findFirstByUserIdAndSnapshotDateLessThanEqualOrderBySnapshotDateDesc(
            UUID userId, LocalDate date);

    Optional<FollowerSnapshot> findFirstByUserIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
            UUID userId, LocalDate from, LocalDate to);

    Optional<FollowerSnapshot> findFirstByUserIdOrderBySnapshotDateDesc(UUID userId);

    void deleteAllByUserIdAndDemoTrue(UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);
}
