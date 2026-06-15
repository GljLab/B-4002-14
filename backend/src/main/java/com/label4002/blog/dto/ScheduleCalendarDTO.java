package com.label4002.blog.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ScheduleCalendarDTO(
        List<CalendarItem> items
) {
    public record CalendarItem(
            Long postId,
            String title,
            LocalDateTime scheduledAt,
            String timezone,
            String status,
            boolean isRevision,
            Long parentPostId
    ) {
    }
}
