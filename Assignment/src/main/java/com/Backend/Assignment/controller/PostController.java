package com.Backend.Assignment.controller;

import com.Backend.Assignment.dto.Request.CreateCommentRequest;
import com.Backend.Assignment.dto.Request.CreatePostRequest;
import com.Backend.Assignment.entity.Comment;
import com.Backend.Assignment.entity.Post;
import com.Backend.Assignment.repository.CommentRepository;
import com.Backend.Assignment.repository.PostRepository;
import com.Backend.Assignment.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<Post> createPost(@Valid @RequestBody CreatePostRequest request) {
        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .authorType(request.getAuthorType())
                .content(request.getContent())
                .build();
        Post savedPost = postRepository.save(post);
        return ResponseEntity.ok(savedPost);
    }

    @PostMapping("/{postId}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long postId,
                                        @Valid @RequestBody CreateCommentRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));


        if (request.getDepthLevel() > 20) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Depth level cannot exceed 20");
        }

        boolean isBot = request.getAuthorType() == Post.AuthorType.BOT;
        boolean isHumanPost = post.getAuthorType() == Post.AuthorType.USER;

        if (isBot) {

            String botCountKey = "post:" + postId + ":bot_count";
            Long currentBotCount = redisTemplate.opsForValue().increment(botCountKey);

            if (currentBotCount != null && currentBotCount > 100) {
                redisTemplate.opsForValue().decrement(botCountKey); // Rollback increment
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Maximum bot comments reached.");
            }


            if (isHumanPost) {
                String cooldownKey = "cooldown:bot_" + request.getAuthorId() + ":human_" + post.getAuthorId();
                Boolean canInteract = redisTemplate.opsForValue()
                        .setIfAbsent(cooldownKey, "1", 10, TimeUnit.MINUTES);

                if (Boolean.FALSE.equals(canInteract)) {
                    redisTemplate.opsForValue().decrement(botCountKey); // Rollback horizontal cap
                    return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Bot is on cooldown for this user.");
                }


                notificationService.triggerBotInteractionNotification(
                        post.getAuthorId(), "Bot " + request.getAuthorId() + " replied to your post");
            }


            redisTemplate.opsForValue().increment("post:" + postId + ":virality_score", 1);
        } else {

            redisTemplate.opsForValue().increment("post:" + postId + ":virality_score", 50);
        }


        Comment comment = Comment.builder()
                .post(post)
                .authorId(request.getAuthorId())
                .content(request.getContent())
                .depthLevel(request.getDepthLevel())
                .build();

        commentRepository.save(comment);
        return ResponseEntity.ok(comment);
    }

    @PostMapping("/{postId}/like")
    public ResponseEntity<Map<String, Object>> addLikes(@PathVariable Long postId) {
        postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found:" + postId));


        redisTemplate.opsForValue().increment("post:" + postId + ":virality_score", 20);

        String key = "post:likes:" + postId;
        Long likes = redisTemplate.opsForValue().increment(key);

        Map<String, Object> response = new HashMap<>();
        response.put("postId", postId);
        response.put("totalLikes", likes);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{postId}/likes")
    public ResponseEntity<Map<String, Object>> getLikes(@PathVariable Long postId) {
        String key = "post:likes:" + postId;
        String likesStr = redisTemplate.opsForValue().get(key);
        Long likes = likesStr != null ? Long.parseLong(likesStr) : 0L;


        String viralityStr = redisTemplate.opsForValue().get("post:" + postId + ":virality_score");
        Long virality = viralityStr != null ? Long.parseLong(viralityStr) : 0L;

        Map<String, Object> response = new HashMap<>();
        response.put("postId", postId);
        response.put("totalLikes", likes);
        response.put("viralityScore", virality);
        return ResponseEntity.ok(response);
    }
}