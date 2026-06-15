package com.label4002.blog.repository;

import com.label4002.blog.entity.PostPreviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Optional;

public interface PostPreviewRepository extends JpaRepository<PostPreviewEntity, Long> {

    Optional<PostPreviewEntity> findByToken(String token);

    long deleteByExpiresAtBefore(LocalDateTime now);
}
