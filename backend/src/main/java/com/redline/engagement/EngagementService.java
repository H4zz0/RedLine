package com.redline.engagement;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.redline.model.entity.Engagement;
import com.redline.model.repository.EngagementRepository;
import com.redline.user.UserAccount;

@Service
public class EngagementService {

    private final EngagementRepository engagements;

    public EngagementService(EngagementRepository engagements) {
        this.engagements = engagements;
    }

    // El filtre es decideix aqui amb les dades de la sessio, mai amb res que envii el navegador.
    // Lectura dins la transaccio perque l'organitzacio es carrega mandrosa.
    @Transactional(readOnly = true)
    public List<EngagementResponse> listFor(UserAccount user) {
        List<Engagement> found = switch (user.role()) {
            case "CLIENT" -> engagements.findByClientOrgId(user.organizationId());
            case "AUDITOR" -> engagements.findAssignedTo(user.id());
            case "ADMIN" -> engagements.findAll();
            // Un rol que no coneixem no veu res: per defecte, denegar.
            default -> List.of();
        };
        return found.stream().map(EngagementResponse::from).toList();
    }
}
