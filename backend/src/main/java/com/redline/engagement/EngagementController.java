package com.redline.engagement;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.redline.security.AppUserDetails;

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
}
