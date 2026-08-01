package com.creatordash.video;

import com.creatordash.common.Metrics;
import com.creatordash.video.dto.VideoRequest;
import com.creatordash.video.dto.VideoResponse;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class VideoMapper {

    public VideoResponse toResponse(Video video, ZoneId zone) {
        long engagementCount = Metrics.engagementCount(
                video.getLikes(), video.getComments(), video.getShares(), video.getSaves());
        return new VideoResponse(
                video.getId(),
                video.getTitle(),
                video.getPlatform(),
                LocalDateTime.ofInstant(video.getPublishedAt(), zone),
                video.getContentCategory(),
                video.getGame(),
                video.getViews(),
                video.getLikes(),
                video.getComments(),
                video.getShares(),
                video.getSaves(),
                video.getNewFollowers(),
                video.getDurationSeconds(),
                video.getVideoUrl(),
                video.getCaption(),
                new ArrayList<>(video.getHashtags()),
                video.getNotes(),
                engagementCount,
                Metrics.engagementRate(engagementCount, video.getViews()),
                Metrics.viewToFollowerRate(video.getNewFollowers(), video.getViews()),
                video.isDemo(),
                video.getCreatedAt());
    }

    public void applyRequest(Video video, VideoRequest request, ZoneId zone) {
        video.setTitle(request.title().trim());
        video.setPlatform(request.platform());
        video.setPublishedAt(request.publishedAt().atZone(zone).toInstant());
        video.setContentCategory(trimOrNull(request.contentCategory()));
        video.setGame(trimOrNull(request.game()));
        video.setViews(request.views());
        video.setLikes(request.likes());
        video.setComments(request.comments());
        video.setShares(request.shares());
        video.setSaves(request.saves());
        video.setNewFollowers(request.newFollowers());
        video.setDurationSeconds(request.durationSeconds());
        video.setVideoUrl(trimOrNull(request.videoUrl()));
        video.setCaption(trimOrNull(request.caption()));
        video.setNotes(trimOrNull(request.notes()));
        video.setHashtags(normalizeHashtags(request.hashtags()));
    }

    /**
     * Hashtags are stored lowercase without the leading '#' so grouping in analytics is exact.
     */
    private LinkedHashSet<String> normalizeHashtags(List<String> hashtags) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        if (hashtags != null) {
            for (String hashtag : hashtags) {
                if (hashtag != null && !hashtag.isBlank()) {
                    String cleaned = hashtag.trim().toLowerCase();
                    if (cleaned.startsWith("#")) {
                        cleaned = cleaned.substring(1);
                    }
                    if (!cleaned.isBlank()) {
                        normalized.add(cleaned);
                    }
                }
            }
        }
        return normalized;
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
