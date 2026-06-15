package com.label4002.blog.repository;

import com.label4002.blog.entity.ScheduledTaskLogEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ScheduledTaskLogRepository extends JpaRepository<ScheduledTaskLogEntity, Long> {

    Page<ScheduledTaskLogEntity> findByPostIdOrderByCreatedAtDesc(Long postId, Pageable pageable);

    List<ScheduledTaskLogEntity> findByPostIdOrderByCreatedAtDesc(Long postId);

    @Query("SELECT l FROM ScheduledTaskLogEntity l WHERE l.createdAt BETWEEN :start AND :end ORDER BY l.createdAt DESC")
    Page<ScheduledTaskLogEntity> findByCreatedAtBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end, Pageable pageable);

    @Query("SELECT l.result, COUNT(l) FROM ScheduledTaskLogEntity l WHERE l.createdAt BETWEEN :start AND :end GROUP BY l.result")
    List<Object[]> countByResultInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(l) FROM ScheduledTaskLogEntity l WHERE l.result = 'SUCCESS' AND l.createdAt BETWEEN :start AND :end")
    long countSuccessInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(l) FROM ScheduledTaskLogEntity l WHERE l.result = 'FAILED' AND l.createdAt BETWEEN :start AND :end")
    long countFailedInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT COUNT(l) FROM ScheduledTaskLogEntity l WHERE l.createdAt BETWEEN :start AND :end")
    long countInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    @Query("SELECT l.errorMessage, COUNT(l) FROM ScheduledTaskLogEntity l WHERE l.result = 'FAILED' AND l.createdAt BETWEEN :start AND :end GROUP BY l.errorMessage ORDER BY COUNT(l) DESC")
    List<Object[]> findFailureReasonsInRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    long countByPostId(Long postId);
}
