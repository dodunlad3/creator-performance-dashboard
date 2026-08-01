package com.creatordash.livestream;

import com.creatordash.common.Metrics;
import com.creatordash.livestream.dto.LivestreamRequest;
import com.creatordash.livestream.dto.LivestreamResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class LivestreamMapper {

    public LivestreamResponse toResponse(Livestream livestream) {
        return new LivestreamResponse(
                livestream.getId(),
                livestream.getTitle(),
                livestream.getStreamDate(),
                livestream.getStartTime(),
                livestream.getEndTime(),
                livestream.getDurationMinutes(),
                livestream.getPlatform(),
                livestream.getCategory(),
                livestream.getAverageViewers(),
                livestream.getPeakViewers(),
                livestream.getNewFollowers(),
                livestream.getLikes(),
                livestream.getGiftsRevenue(),
                livestream.getNotes(),
                new ArrayList<>(livestream.getTags()),
                livestream.isDemo(),
                livestream.getCreatedAt());
    }

    public void applyRequest(Livestream livestream, LivestreamRequest request) {
        livestream.setTitle(request.title().trim());
        livestream.setStreamDate(request.streamDate());
        livestream.setStartTime(request.startTime());
        livestream.setEndTime(request.endTime());
        livestream.setDurationMinutes(resolveDuration(request));
        livestream.setPlatform(request.platform());
        livestream.setCategory(trimOrNull(request.category()));
        livestream.setAverageViewers(request.averageViewers());
        livestream.setPeakViewers(request.peakViewers());
        livestream.setNewFollowers(request.newFollowers());
        livestream.setLikes(request.likes());
        livestream.setGiftsRevenue(request.giftsRevenue());
        livestream.setNotes(trimOrNull(request.notes()));
        livestream.setTags(normalizeTags(request.tags()));
    }

    /**
     * Duration is derived from start/end times whenever both are present;
     * a manually supplied duration is only used as a fallback.
     */
    private Integer resolveDuration(LivestreamRequest request) {
        Integer calculated = Metrics.durationMinutes(request.startTime(), request.endTime());
        return calculated != null ? calculated : request.durationMinutes();
    }

    private LinkedHashSet<String> normalizeTags(List<String> tags) {
        LinkedHashSet<String> normalized = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag != null && !tag.isBlank()) {
                    normalized.add(tag.trim().toLowerCase());
                }
            }
        }
        return normalized;
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
