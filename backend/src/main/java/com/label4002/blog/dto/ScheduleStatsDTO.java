package com.label4002.blog.dto;

import java.util.List;

public record ScheduleStatsDTO(
        long totalTasks,
        long successCount,
        long failedCount,
        double successRate,
        List<FailureReasonDTO> failureReasons
) {
    public record FailureReasonDTO(String reason, long count) {
    }
}
