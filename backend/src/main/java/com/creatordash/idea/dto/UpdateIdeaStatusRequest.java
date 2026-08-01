package com.creatordash.idea.dto;

import com.creatordash.idea.IdeaStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateIdeaStatusRequest(
        @NotNull(message = "Status is required")
        IdeaStatus status
) {
}
