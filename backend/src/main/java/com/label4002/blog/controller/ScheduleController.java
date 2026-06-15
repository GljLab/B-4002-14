package com.label4002.blog.controller;

import com.label4002.blog.dto.BatchScheduleDTO;
import com.label4002.blog.dto.BatchScheduleRequest;
import com.label4002.blog.dto.MessageResponse;
import com.label4002.blog.dto.PageResponse;
import com.label4002.blog.dto.PostDetailDTO;
import com.label4002.blog.dto.PostPreviewDTO;
import com.label4002.blog.dto.ScheduleCalendarDTO;
import com.label4002.blog.dto.ScheduleStatsDTO;
import com.label4002.blog.dto.ScheduledTaskLogDTO;
import com.label4002.blog.dto.UpdateScheduleRequest;
import com.label4002.blog.security.AppUserPrincipal;
import com.label4002.blog.service.PostService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/author/schedule")
public class ScheduleController {

    private final PostService postService;

    public ScheduleController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping("/preview/{postId}")
    public PostPreviewDTO createPreview(@AuthenticationPrincipal AppUserPrincipal principal,
                                        @PathVariable Long postId) {
        return postService.createPreview(principal.getId(), postId);
    }

    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.CREATED)
    public BatchScheduleDTO createBatchSchedule(@AuthenticationPrincipal AppUserPrincipal principal,
                                                @Valid @RequestBody BatchScheduleRequest request) {
        return postService.createBatchSchedule(principal.getId(), request);
    }

    @GetMapping("/batch")
    public List<BatchScheduleDTO> listBatchSchedules(@AuthenticationPrincipal AppUserPrincipal principal) {
        return postService.listBatchSchedules(principal.getId());
    }

    @DeleteMapping("/batch/{batchId}")
    public MessageResponse cancelBatchSchedule(@AuthenticationPrincipal AppUserPrincipal principal,
                                               @PathVariable Long batchId) {
        postService.cancelBatchSchedule(principal.getId(), batchId);
        return new MessageResponse("批量计划已取消");
    }

    @PutMapping("/posts/{id}")
    public MessageResponse updateScheduleWithTimezone(@AuthenticationPrincipal AppUserPrincipal principal,
                                                      @PathVariable Long id,
                                                      @Valid @RequestBody UpdateScheduleRequest request) {
        postService.updateSchedule(principal.getId(), id, request.scheduledAt(), request.timezone());
        return new MessageResponse("预约上线时间已更新");
    }

    @GetMapping("/calendar")
    public ScheduleCalendarDTO getCalendar(@RequestParam int year, @RequestParam int month) {
        return postService.getScheduleCalendar(year, month);
    }

    @GetMapping("/stats")
    public ScheduleStatsDTO getStats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        return postService.getScheduleStats(start, end);
    }

    @GetMapping("/logs/{postId}")
    public PageResponse<ScheduledTaskLogDTO> getTaskLogs(@PathVariable Long postId,
                                                         @RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return postService.listTaskLogs(postId, page, size);
    }
}
