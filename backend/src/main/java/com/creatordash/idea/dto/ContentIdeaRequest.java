package com.creatordash.idea.dto;

import com.creatordash.common.Platform;
import com.creatordash.idea.IdeaPriority;
import com.creatordash.idea.IdeaStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ContentIdeaRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must be at most 200 characters")
        String title,

        @NotNull(message = "Status is required")
        IdeaStatus status,

        @Size(max = 60, message = "Category must be at most 60 characters")
        String category,

        Platform targetPlatform,

        @NotNull(message = "Priority is required")
        IdeaPriority priority,

        LocalDate plannedPublishDate,

        @Size(max = 5000, message = "Notes must be at most 5000 characters")
        String notes
) {
}
