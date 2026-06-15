package com.label4002.blog.controller;

import com.label4002.blog.dto.PostDetailDTO;
import com.label4002.blog.service.PostService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/preview")
public class PreviewController {

    private final PostService postService;

    public PreviewController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping("/{token}")
    public PostDetailDTO getPreview(@PathVariable String token) {
        return postService.getPreviewByToken(token);
    }
}
