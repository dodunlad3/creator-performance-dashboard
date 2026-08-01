package com.creatordash.review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Structured retrospective attached one-to-one to a livestream.
 */
@Entity
@Table(name = "stream_reviews")
public class StreamReview {

    @Id
    private UUID id;

    @Column(name = "livestream_id", nullable = false, unique = true)
    private UUID livestreamId;

    @Column(name = "went_well")
    private String wentWell;

    @Column(name = "went_poorly")
    private String wentPoorly;

    @Column(name = "memorable_moments")
    private String memorableMoments;

    @Column(name = "clip_timestamps")
    private String clipTimestamps;

    @Column(name = "technical_issues")
    private String technicalIssues;

    @Column(name = "next_stream_ideas")
    private String nextStreamIdeas;

    private Integer rating;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StreamReview() {
    }

    public StreamReview(UUID livestreamId) {
        this.id = UUID.randomUUID();
        this.livestreamId = livestreamId;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getLivestreamId() {
        return livestreamId;
    }

    public String getWentWell() {
        return wentWell;
    }

    public void setWentWell(String wentWell) {
        this.wentWell = wentWell;
    }

    public String getWentPoorly() {
        return wentPoorly;
    }

    public void setWentPoorly(String wentPoorly) {
        this.wentPoorly = wentPoorly;
    }

    public String getMemorableMoments() {
        return memorableMoments;
    }

    public void setMemorableMoments(String memorableMoments) {
        this.memorableMoments = memorableMoments;
    }

    public String getClipTimestamps() {
        return clipTimestamps;
    }

    public void setClipTimestamps(String clipTimestamps) {
        this.clipTimestamps = clipTimestamps;
    }

    public String getTechnicalIssues() {
        return technicalIssues;
    }

    public void setTechnicalIssues(String technicalIssues) {
        this.technicalIssues = technicalIssues;
    }

    public String getNextStreamIdeas() {
        return nextStreamIdeas;
    }

    public void setNextStreamIdeas(String nextStreamIdeas) {
        this.nextStreamIdeas = nextStreamIdeas;
    }

    public Integer getRating() {
        return rating;
    }

    public void setRating(Integer rating) {
        this.rating = rating;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
