package com.Backend.Assignment.dto.Request;


import com.Backend.Assignment.entity.Post.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateCommentRequest {

    @NotNull(message = "Author ID is required")
    private Long authorId;
    @NotNull(message = "Author type is required")
    private AuthorType authorType;

    @NotBlank(message = "Content cannot be empty")
    private String content;

    private Integer depthLevel = 0;
}