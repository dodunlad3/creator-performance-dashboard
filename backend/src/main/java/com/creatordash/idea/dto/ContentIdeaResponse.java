package com.creatordash.idea.dto;

import com.creatordash.common.Platform;
import com.creatordash.idea.ContentIdea;
import com.creatordash.idea.IdeaPriority;
import com.creatordash.idea.IdeaStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ContentIdeaResponse(
        UUID id,
        String title,
        IdeaStatus status,
        String category,
        Platform targetPlatform,
        IdeaPriority priority,
        LocalDate plannedPublishDate,
        String notes,
        boolean demo,
        Instant createdAt,
        Instant updatedAt
) {

    public static ContentIdeaResponse from(ContentIdea idea) {
        return new ContentIdeaResponse(
                idea.getId(),
                idea.getTitle(),
                idea.getStatus(),
                idea.getCategory(),
                idea.getTargetPlatform(),
                idea.getPriority(),
                idea.getPlannedPublishDate(),
                idea.getNotes(),
                idea.isDemo(),
                idea.getCreatedAt(),
                idea.getUpdatedAt());
    }
}
