package com.creatordash.follower;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A manually recorded follower count on a given date. The dashboard derives
 * growth from the difference between snapshots.
 */
@Entity
@Table(name = "follower_snapshots")
public class FollowerSnapshot {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "snapshot_date", nullable = false)
    private LocalDate snapshotDate;

    @Column(name = "follower_count", nullable = false)
    private Integer followerCount;

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected FollowerSnapshot() {
    }

    public FollowerSnapshot(UUID userId, LocalDate snapshotDate, Integer followerCount) {
        this.id = UUID.randomUUID();
        this.userId = userId;
        this.snapshotDate = snapshotDate;
        this.followerCount = followerCount;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public LocalDate getSnapshotDate() {
        return snapshotDate;
    }

    public Integer getFollowerCount() {
        return followerCount;
    }

    /** Records a real count; the row stops being demo data so clearing demos keeps it. */
    public void recordCount(Integer followerCount) {
        this.followerCount = followerCount;
        this.demo = false;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }
}
