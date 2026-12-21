package com.redline.user;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.redline.security.AppUserDetails;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserDirectoryService service;

    public UserController(UserDirectoryService service) {
        this.service = service;
    }

    // GET /api/users?role=AUDITOR. El permis es comprova al servei amb les dades de la sessio.
    @GetMapping
    public List<UserSummary> list(@AuthenticationPrincipal AppUserDetails user, @RequestParam String role) {
        return service.listByRole(user.account(), role);
    }
}
