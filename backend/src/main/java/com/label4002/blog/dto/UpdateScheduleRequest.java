package com.label4002.blog.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record UpdateScheduleRequest(
        @NotNull LocalDateTime scheduledAt,
        String timezone
) {
}
