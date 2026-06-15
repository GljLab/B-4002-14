package com.label4002.blog.dto;

import java.time.LocalDateTime;

public record PostPreviewDTO(
        Long id,
        Long postId,
        String postTitle,
        String token,
        String previewUrl,
        LocalDateTime expiresAt,
        LocalDateTime createdAt
) {
}
