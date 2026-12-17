package com.redline.access;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.redline.model.entity.Engagement;
import com.redline.model.repository.EngagementRepository;
import com.redline.user.UserAccount;

// Comprova al servidor si un usuari pot veure un encarrec.
// Mai es fia de l'identificador de l'URL: sempre es mira la base de dades i la sessio.
@Component
public class EngagementAccess {

    private final EngagementRepository engagements;

    public EngagementAccess(EngagementRepository engagements) {
        this.engagements = engagements;
    }

    // Cal cridar-lo dins d'una transaccio (l'organitzacio i els auditors es carreguen mandrosos).
    public Engagement loadIfAllowed(Long engagementId, UserAccount user) {
        Engagement engagement = engagements.findById(engagementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!canSee(engagement, user)) {
            throw new AccessDeniedException("Sense acces a l'encarrec");
        }
        return engagement;
    }

    public boolean isAssignedAuditor(Engagement engagement, UserAccount user) {
        return "AUDITOR".equals(user.role())
                && engagement.getAuditors().stream().anyMatch(a -> a.getId().equals(user.id()));
    }

    private boolean canSee(Engagement engagement, UserAccount user) {
        return switch (user.role()) {
            case "ADMIN" -> true;
            case "CLIENT" -> engagement.getClientOrg().getId().equals(user.organizationId());
            case "AUDITOR" -> isAssignedAuditor(engagement, user);
            // Un rol que no coneixem no veu res: per defecte, denegar.
            default -> false;
        };
    }
}