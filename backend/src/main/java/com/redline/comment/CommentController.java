package com.redline.comment;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.redline.security.AppUserDetails;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/engagements/{engagementId}/comments")
public class CommentController {

    private final CommentService service;

    public CommentController(CommentService service) {
        this.service = service;
    }

    @GetMapping
    public List<CommentResponse> list(@PathVariable Long engagementId,
            @AuthenticationPrincipal AppUserDetails user) {
        return service.listFor(engagementId, user.account());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse create(@PathVariable Long engagementId,
            @Valid @RequestBody CommentRequest request,
            @AuthenticationPrincipal AppUserDetails user) {
        return service.create(engagementId, request, user.account());
    }
}