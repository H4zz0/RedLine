package com.redline.comment;

import java.time.Instant;

import com.redline.model.entity.Comment;

public record CommentResponse(
        Long id,
        String authorEmail,
        String body,
        Instant createdAt) {

    public static CommentResponse from(Comment c) {
        return new CommentResponse(
                c.getId(),
                c.getAuthor().getEmail(),
                c.getBody(),
                c.getCreatedAt());
    }
}