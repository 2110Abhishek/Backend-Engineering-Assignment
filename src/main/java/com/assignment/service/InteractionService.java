package com.assignment.service;

import com.assignment.domain.*;
import com.assignment.repository.CommentRepository;
import com.assignment.repository.PostRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

@Service
public class InteractionService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisGuardrailService guardrailService;
    private final NotificationEngineService notificationService;

    public InteractionService(PostRepository postRepository,
                              CommentRepository commentRepository,
                              RedisGuardrailService guardrailService,
                              NotificationEngineService notificationService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.guardrailService = guardrailService;
        this.notificationService = notificationService;
    }

    @Transactional
    public Post createPost(Long authorId, AuthorType authorType, String content) {
        Post post = Post.builder()
                .authorId(authorId)
                .authorType(authorType)
                .content(content)
                .build();
        return postRepository.save(post);
    }

    @Transactional
    public Comment addComment(Long postId, Long authorId, AuthorType authorType, String content, Long parentCommentId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        int depth = 1;
        if (parentCommentId != null) {
            Comment parentComment = commentRepository.findById(parentCommentId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Parent comment not found"));
            depth = parentComment.getDepthLevel() + 1;
            
            // Vertical Cap
            if (depth > 20) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment thread cannot exceed depth of 20");
            }
        }

        // Determine if target/parent author is a User for the Cooldown Cap
        boolean targetIsHuman = post.getAuthorType() == AuthorType.USER;
        Long targetHumanId = post.getAuthorId(); // Assuming post author initially
        if (parentCommentId != null) {
            Comment parentComment = commentRepository.findById(parentCommentId).get();
            if (parentComment.getAuthorType() == AuthorType.USER) {
                targetIsHuman = true;
                targetHumanId = parentComment.getAuthorId();
            } else {
                targetIsHuman = false;
            }
        }

        if (authorType == AuthorType.BOT) {
            // Horizontal Cap
            if (!guardrailService.allowBotReplyOnPost(postId)) {
                throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Post has reached maximum bot replies");
            }

            // Cooldown Cap
            if (targetIsHuman) {
                if (!guardrailService.allowBotToHumanInteraction(authorId, targetHumanId)) {
                    throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Bot is in cooldown for interacting with this user");
                }
            }
        }

        // Store comment
        Comment comment = Comment.builder()
                .postId(postId)
                .authorId(authorId)
                .authorType(authorType)
                .content(content)
                .depthLevel(depth)
                .build();
        
        Comment savedComment = commentRepository.save(comment);

        // Update Virality Score
        int points = authorType == AuthorType.BOT ? 1 : 50;
        guardrailService.updateViralityScore(postId, points);

        // Trigger notification
        if (authorType == AuthorType.BOT && targetIsHuman) {
            notificationService.processNotification(targetHumanId, "Bot " + authorId + " replied to your post");
        }

        return savedComment;
    }

    @Transactional
    public void likePost(Long postId, Long authorId, AuthorType authorType) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Post not found"));

        if (authorType == AuthorType.USER) {
            guardrailService.updateViralityScore(postId, 20);
        }
        // If bots like, it's not strictly documented if it adds points, we can ignore or add zero.
    }
}
