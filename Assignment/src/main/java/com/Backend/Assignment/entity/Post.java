package com.Backend.Assignment.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "posts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Post {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
     @Column(name = "author_id", nullable = false)
    private Long authorId;
     @Column(name = "author_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private AuthorType authorType;

     @Column(columnDefinition = "TEXT", nullable = false)
    private String content;
     @Column(name = "created_at")
    private LocalDateTime createdAt;
     @PrePersist
    protected void prePersist() {
         this.createdAt = LocalDateTime.now();
     }
     public enum  AuthorType {USER, BOT}
}
