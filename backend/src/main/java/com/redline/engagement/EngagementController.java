package com.redline.engagement;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.redline.security.AppUserDetails;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/engagements")
public class EngagementController {

    private final EngagementService service;

    public EngagementController(EngagementService service) {
        this.service = service;
    }

    // Sense sessio no s'hi arriba: SecurityConfig ja retorna 401 abans.
    @GetMapping
    public List<EngagementResponse> list(@AuthenticationPrincipal AppUserDetails user) {
        return service.listFor(user.account());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EngagementResponse create(@AuthenticationPrincipal AppUserDetails user,
            @Valid @RequestBody CreateEngagementRequest request) {
        return service.create(user.account(), request);
    }

    @PutMapping("/{id}/auditors")
    public EngagementResponse assignAuditors(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user,
            @Valid @RequestBody AssignAuditorsRequest request) {
        return service.assignAuditors(id, user.account(), request);
    }

    @PutMapping("/{id}/status")
    public EngagementResponse changeStatus(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails user,
            @Valid @RequestBody ChangeStatusRequest request) {
        return service.changeStatus(id, user.account(), request);
    }
}
