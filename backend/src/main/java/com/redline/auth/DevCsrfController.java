package com.redline.auth;

import java.util.Map;

import org.springframework.context.annotation.Profile;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * NOMES per al perfil "dev": deixa agafar el token CSRF des del fitxer de proves
 * (docs/proves-api.http). En produccio aquest controlador no existeix.
 */
@RestController
@Profile("dev")
public class DevCsrfController {

    @GetMapping("/api/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }
}
