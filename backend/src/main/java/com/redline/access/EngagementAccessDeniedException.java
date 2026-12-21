package com.redline.access;

import org.springframework.security.access.AccessDeniedException;

// E7: porta l'id de l'encarrec perque el registre sapiga a quin encarrec s'ha intentat entrar.
// L'id nomes va al registre intern; la resposta al client continua sent el 403 generic.
public class EngagementAccessDeniedException extends AccessDeniedException {

    private final Long engagementId;

    public EngagementAccessDeniedException(Long engagementId) {
        super("Sense acces a l'encarrec");
        this.engagementId = engagementId;
    }

    public Long getEngagementId() {
        return engagementId;
    }
}
