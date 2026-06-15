package com.label4002.blog.dto;

import java.time.LocalDateTime;

public record ScheduledTaskLogDTO(
        Long id,
        Long postId,
        String postTitle,
        LocalDateTime plannedTime,
        LocalDateTime actualTime,
        String result,
        int retryAttempt,
        String errorMessage,
        Long durationMs,
        LocalDateTime createdAt
) {
}
