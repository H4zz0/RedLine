package com.redline.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Qui hi ha darrere la peticio actual, per poder-ho apuntar al registre. */
public final class AuditActor {

    private AuditActor() {
    }

    // Retorna null si no hi ha sessio: un intent anonim tambe s'apunta, pero sense usuari.
    public static Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUserDetails user) {
            return user.account().id();
        }
        return null;
    }
}
