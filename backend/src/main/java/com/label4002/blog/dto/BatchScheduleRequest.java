package com.label4002.blog.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record BatchScheduleRequest(
        String name,
        String cronExpression,
        Integer repeatIntervalDays,
        @NotNull LocalDate startDate,
        LocalDate endDate,
        String timezone,
        LocalTime publishTime,
        @NotEmpty List<Long> postIds
) {
}
