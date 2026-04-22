package com.assignment.controller;

import com.assignment.domain.AuthorType;
import com.assignment.domain.Comment;
import com.assignment.domain.Post;
import com.assignment.service.InteractionService;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final InteractionService interactionService;

    public PostController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Post createPost(@RequestBody CreatePostRequest request) {
        return interactionService.createPost(request.getAuthorId(), request.getAuthorType(), request.getContent());
    }

    @PostMapping("/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public Comment addComment(@PathVariable Long postId, @RequestBody AddCommentRequest request) {
        return interactionService.addComment(postId, request.getAuthorId(), request.getAuthorType(), request.getContent(), request.getParentCommentId());
    }

    @PostMapping("/{postId}/like")
    @ResponseStatus(HttpStatus.OK)
    public void likePost(@PathVariable Long postId, @RequestBody LikePostRequest request) {
        interactionService.likePost(postId, request.getAuthorId(), request.getAuthorType());
    }

    @Data
    public static class CreatePostRequest {
        private Long authorId;
        private AuthorType authorType;
        private String content;
    }

    @Data
    public static class AddCommentRequest {
        private Long authorId;
        private AuthorType authorType;
        private String content;
        private Long parentCommentId; // optional
    }

    @Data
    public static class LikePostRequest {
        private Long authorId;
        private AuthorType authorType;
    }
}
