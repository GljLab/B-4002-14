package com.label4002.blog.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record BatchScheduleDTO(
        Long id,
        Long authorId,
        String name,
        String cronExpression,
        Integer repeatIntervalDays,
        LocalDate startDate,
        LocalDate endDate,
        String timezone,
        LocalTime publishTime,
        String status,
        List<Long> postIds,
        int assignedCount,
        int publishedCount,
        int failedCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
