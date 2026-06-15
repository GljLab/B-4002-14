package com.label4002.blog.repository;

import com.label4002.blog.entity.BatchScheduleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchScheduleRepository extends JpaRepository<BatchScheduleEntity, Long> {

    List<BatchScheduleEntity> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    List<BatchScheduleEntity> findByStatus(String status);
}
