package com.creatordash.livestream;

import com.creatordash.common.Platform;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "livestreams")
public class Livestream {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String title;

    @Column(name = "stream_date", nullable = false)
    private LocalDate streamDate;

    @Column(name = "start_time")
    private LocalTime startTime;

    @Column(name = "end_time")
    private LocalTime endTime;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    private String category;

    @Column(name = "average_viewers")
    private Integer averageViewers;

    @Column(name = "peak_viewers")
    private Integer peakViewers;

    @Column(name = "new_followers")
    private Integer newFollowers;

    private Integer likes;

    @Column(name = "gifts_revenue", precision = 12, scale = 2)
    private BigDecimal giftsRevenue;

    private String notes;

    @Column(name = "is_demo", nullable = false)
    private boolean demo;

    @ElementCollection
    @CollectionTable(name = "livestream_tags", joinColumns = @JoinColumn(name = "livestream_id"))
    @Column(name = "tag")
    private Set<String> tags = new LinkedHashSet<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Livestream() {
    }

    public Livestream(UUID userId) {
        this.id = UUID.randomUUID();
        this.userId = userId;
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

    public UUID getUserId() {
        return userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public LocalDate getStreamDate() {
        return streamDate;
    }

    public void setStreamDate(LocalDate streamDate) {
        this.streamDate = streamDate;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public Platform getPlatform() {
        return platform;
    }

    public void setPlatform(Platform platform) {
        this.platform = platform;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getAverageViewers() {
        return averageViewers;
    }

    public void setAverageViewers(Integer averageViewers) {
        this.averageViewers = averageViewers;
    }

    public Integer getPeakViewers() {
        return peakViewers;
    }

    public void setPeakViewers(Integer peakViewers) {
        this.peakViewers = peakViewers;
    }

    public Integer getNewFollowers() {
        return newFollowers;
    }

    public void setNewFollowers(Integer newFollowers) {
        this.newFollowers = newFollowers;
    }

    public Integer getLikes() {
        return likes;
    }

    public void setLikes(Integer likes) {
        this.likes = likes;
    }

    public BigDecimal getGiftsRevenue() {
        return giftsRevenue;
    }

    public void setGiftsRevenue(BigDecimal giftsRevenue) {
        this.giftsRevenue = giftsRevenue;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public Set<String> getTags() {
        return tags;
    }

    public void setTags(Set<String> tags) {
        this.tags = tags;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
