package com.redline.auth;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.security.AppUserDetails;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final AuditService audit;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy contextStrategy = SecurityContextHolder.getContextHolderStrategy();

    public AuthController(AuthenticationManager authenticationManager, AuditService audit) {
        this.authenticationManager = authenticationManager;
        this.audit = audit;
    }

    @PostMapping("/login")
    public UserResponse login(@Valid @RequestBody LoginRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(body.email(), body.password()));
        }
        catch (AuthenticationException ex) {
            // Ni correu ni contrasenya al registre: nomes l'adreca d'origen, per poder veure intents repetits.
            audit.log("LOGIN", AuditResult.FAIL, null, null, null, "ip " + request.getRemoteAddr());
            // El GlobalExceptionHandler respon 401 amb el missatge generic.
            throw ex;
        }

        // Contra fixacio de sessio: si ja hi havia una sessio, se'n canvia l'identificador.
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }

        SecurityContext context = contextStrategy.createEmptyContext();
        context.setAuthentication(authentication);
        contextStrategy.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        AppUserDetails user = (AppUserDetails) authentication.getPrincipal();
        audit.log("LOGIN", AuditResult.OK, user.account().id(), null, null, null);
        return UserResponse.from(user.account());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AppUserDetails user) {
        return UserResponse.from(user.account());
    }
}
