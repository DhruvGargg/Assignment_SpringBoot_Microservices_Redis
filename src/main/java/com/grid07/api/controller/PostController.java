package com.grid07.api.controller;

import com.grid07.api.dto.CommentRequest;
import com.grid07.api.dto.LikeRequest;
import com.grid07.api.dto.PostRequest;
import com.grid07.api.entity.AuthorType;
import com.grid07.api.entity.Comment;
import com.grid07.api.entity.Post;
import com.grid07.api.repository.CommentRepository;
import com.grid07.api.repository.PostRepository;
import com.grid07.api.service.NotificationService;
import com.grid07.api.service.RedisGuardrailService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisGuardrailService guardrailService;
    private final NotificationService notificationService;

    public PostController(PostRepository postRepository,
                          CommentRepository commentRepository,
                          RedisGuardrailService guardrailService,
                          NotificationService notificationService) {
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.guardrailService = guardrailService;
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<Post> createPost(@RequestBody PostRequest request) {
        Post post = new Post();
        post.setAuthorId(request.getAuthorId());
        post.setAuthorType(request.getAuthorType());
        post.setContent(request.getContent());
        
        Post savedPost = postRepository.save(post);
        return ResponseEntity.status(HttpStatus.CREATED).body(savedPost);
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<Comment> createComment(@PathVariable Long postId, @RequestBody CommentRequest request) {
        // Retrieve Post to get postOwnerId later, if needed (or verify post exists)
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        if (AuthorType.BOT.equals(request.getAuthorType())) {
            // a. Vertical Cap check
            guardrailService.checkVerticalCap(request.getDepthLevel());
            
            // b. Cooldown Cap check
            guardrailService.checkAndSetCooldownCap(request.getAuthorId(), post.getAuthorId());
            
            // c. Horizontal Cap check (atomic increment + check)
            guardrailService.checkAndIncrementHorizontalCap(postId);
        }

        // d. Save Comment
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setAuthorId(request.getAuthorId());
        comment.setAuthorType(request.getAuthorType());
        comment.setContent(request.getContent());
        comment.setDepthLevel(request.getDepthLevel() != null ? request.getDepthLevel() : 0);
        
        Comment savedComment = commentRepository.save(comment);

        if (AuthorType.BOT.equals(request.getAuthorType())) {
            // e. Increment Virality
            guardrailService.incrementVirality(postId, "BOT_REPLY");
            
            // Trigger Notification
            notificationService.handleBotNotification(post.getAuthorId(), request.getAuthorId(), postId);
        } else if (AuthorType.USER.equals(request.getAuthorType())) {
            guardrailService.incrementVirality(postId, "HUMAN_COMMENT");
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(savedComment);
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<String> likePost(@PathVariable Long postId, @RequestBody LikeRequest request) {
        guardrailService.incrementVirality(postId, "HUMAN_LIKE");
        return ResponseEntity.ok("Virality score updated");
    }
}
