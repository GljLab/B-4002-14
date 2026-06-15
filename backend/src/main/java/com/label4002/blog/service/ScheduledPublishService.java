package com.label4002.blog.service;

import com.label4002.blog.entity.PostEntity;
import com.label4002.blog.entity.PostStatus;
import com.label4002.blog.entity.ScheduledTaskLogEntity;
import com.label4002.blog.repository.PostRepository;
import com.label4002.blog.repository.ScheduledTaskLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

@Service
@EnableScheduling
public class ScheduledPublishService {

    private static final Logger log = LoggerFactory.getLogger(ScheduledPublishService.class);
    private static final int MAX_RETRY_COUNT = 3;

    private final PostService postService;
    private final ReviewService reviewService;
    private final PostRepository postRepository;
    private final ScheduledTaskLogRepository taskLogRepository;
    private final NotificationService notificationService;

    public ScheduledPublishService(PostService postService,
                                   ReviewService reviewService,
                                   PostRepository postRepository,
                                   ScheduledTaskLogRepository taskLogRepository,
                                   NotificationService notificationService) {
        this.postService = postService;
        this.reviewService = reviewService;
        this.postRepository = postRepository;
        this.taskLogRepository = taskLogRepository;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedRate = 60000)
    public void checkAndPublishScheduledPosts() {
        try {
            publishScheduledPosts();
        } catch (Exception e) {
            log.error("预约上线任务执行失败", e);
        }
    }

    @Scheduled(fixedRate = 3600000)
    public void checkOverdueReviews() {
        try {
            List<Long> overduePostIds = reviewService.findOverduePostIds();
            if (!overduePostIds.isEmpty()) {
                log.warn("以下文章提交审核已超过48小时未处理，请尽快审核: {}", overduePostIds);
            }
        } catch (Exception e) {
            log.error("审查超时检查任务执行失败", e);
        }
    }

    @Scheduled(cron = "0 0 * * * ?")
    @Transactional
    public void cleanupExpiredPreviews() {
        try {
            long deleted = postService.cleanupExpiredPreviews();
            if (deleted > 0) {
                log.info("清理过期预览链接: {} 条", deleted);
            }
        } catch (Exception e) {
            log.error("清理过期预览链接失败", e);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        try {
            publishScheduledPosts();
            log.info("启动时恢复预约上线任务完成");
        } catch (Exception e) {
            log.error("启动时恢复预约上线任务失败", e);
        }
    }

    @Transactional
    public void publishScheduledPosts() {
        LocalDateTime now = LocalDateTime.now();
        List<PostEntity> duePosts = postRepository.findScheduledPostsDue(PostStatus.SCHEDULED, now);
        for (PostEntity post : duePosts) {
            executePublishWithRetry(post, now);
        }
    }

    private void executePublishWithRetry(PostEntity post, LocalDateTime plannedTime) {
        long startTime = System.currentTimeMillis();
        ScheduledTaskLogEntity taskLog = new ScheduledTaskLogEntity();
        taskLog.setPost(post);
        taskLog.setPlannedTime(plannedTime);
        taskLog.setRetryAttempt(post.getRetryCount());

        try {
            postService.forcePublishScheduledInternal(post.getId());
            long duration = System.currentTimeMillis() - startTime;
            taskLog.setActualTime(LocalDateTime.now());
            taskLog.setResult("SUCCESS");
            taskLog.setDurationMs(duration);
            taskLogRepository.save(taskLog);

            post.setRetryCount(0);
            post.setLastRetryAt(null);
            log.info("预约上线成功: postId={}, durationMs={}", post.getId(), duration);
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            taskLog.setActualTime(LocalDateTime.now());
            taskLog.setDurationMs(duration);
            taskLog.setErrorMessage(truncate(e.getMessage(), 500));

            int newRetryCount = post.getRetryCount() + 1;
            post.setRetryCount(newRetryCount);
            post.setLastRetryAt(LocalDateTime.now());

            if (newRetryCount >= MAX_RETRY_COUNT) {
                taskLog.setResult("FAILED");
                taskLogRepository.save(taskLog);
                post.setStatus(PostStatus.DRAFT);
                post.setScheduledAt(null);
                post.setRetryCount(0);
                post.setLastRetryAt(null);
                postRepository.save(post);
                notifyScheduleFailure(post, e.getMessage());
                log.error("预约上线最终失败(重试{}次): postId={}, error={}", MAX_RETRY_COUNT, post.getId(), e.getMessage());
            } else {
                taskLog.setResult("RETRY");
                taskLogRepository.save(taskLog);
                postRepository.save(post);
                log.warn("预约上线失败，将重试({}/{}): postId={}, error={}", newRetryCount, MAX_RETRY_COUNT, post.getId(), e.getMessage());
            }
        }
    }

    private void notifyScheduleFailure(PostEntity post, String errorMessage) {
        if (post.getAuthor() != null) {
            notificationService.createScheduleFailureNotification(
                    post.getAuthor().getId(),
                    post.getId(),
                    post.getTitle(),
                    errorMessage
            );
        }
        List<com.label4002.blog.entity.UserEntity> admins = postService.findAdminUsers();
        for (com.label4002.blog.entity.UserEntity admin : admins) {
            notificationService.createScheduleFailureNotification(
                    admin.getId(),
                    post.getId(),
                    post.getTitle(),
                    errorMessage
            );
        }
    }

    public static LocalDateTime convertToServerTime(LocalDateTime dateTime, String sourceTimezone) {
        if (sourceTimezone == null || sourceTimezone.isBlank()) {
            return dateTime;
        }
        ZoneId sourceZone = ZoneId.of(sourceTimezone);
        ZoneId serverZone = ZoneId.systemDefault();
        ZonedDateTime sourceZdt = dateTime.atZone(sourceZone);
        ZonedDateTime serverZdt = sourceZdt.withZoneSameInstant(serverZone);
        return serverZdt.toLocalDateTime();
    }

    public static LocalDateTime convertFromServerTime(LocalDateTime serverDateTime, String targetTimezone) {
        if (targetTimezone == null || targetTimezone.isBlank()) {
            return serverDateTime;
        }
        ZoneId serverZone = ZoneId.systemDefault();
        ZoneId targetZone = ZoneId.of(targetTimezone);
        ZonedDateTime serverZdt = serverDateTime.atZone(serverZone);
        ZonedDateTime targetZdt = serverZdt.withZoneSameInstant(targetZone);
        return targetZdt.toLocalDateTime();
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() > maxLen ? text.substring(0, maxLen) : text;
    }
}
