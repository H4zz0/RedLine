package com.redline.engagement;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.EngagementStatus;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.EngagementRepository;
import com.redline.model.repository.UserRepository;
import com.redline.user.UserAccount;

@Service
public class EngagementService {

    private final EngagementRepository engagements;
    private final UserRepository users;
    // L'auditoria va per la seva propia connexio: un FAIL queda registrat encara que la transaccio es desfaci.
    private final AuditService audit;

    public EngagementService(EngagementRepository engagements, UserRepository users, AuditService audit) {
        this.engagements = engagements;
        this.users = users;
        this.audit = audit;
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

    // Nomes un client crea encarrecs, i sempre per a la seva propia organitzacio.
    @Transactional
    public EngagementResponse create(UserAccount user, CreateEngagementRequest request) {
        if (!"CLIENT".equals(user.role())) {
            throw new AccessDeniedException("Nomes un client pot crear encarrecs");
        }
        User creator = users.findById(user.id())
                .orElseThrow(() -> new AccessDeniedException("L'usuari de la sessio ja no existeix"));
        Engagement engagement = engagements.save(new Engagement(creator.getOrganization(), creator,
                request.auditType().strip(), request.systems().strip(), request.startDate(), request.endDate()));
        audit.log("ENGAGEMENT_CREATE", AuditResult.OK, user.id(), engagement.getId(), null, null);
        return EngagementResponse.from(engagement);
    }

    // E06: assignar auditors es nomes de l'admin. Un auditor no es pot afegir a ell mateix.
    @Transactional
    public EngagementResponse assignAuditors(Long engagementId, UserAccount user, AssignAuditorsRequest request) {
        if (!"ADMIN".equals(user.role())) {
            throw new AccessDeniedException("Nomes l'admin assigna auditors");
        }
        Engagement engagement = load(engagementId);
        Actor actor = actorFor(engagement, user);
        if (!EngagementTransitions.isAllowed(engagement.getStatus(), EngagementStatus.ABAST_ACORDAT, actor)) {
            rejectTransition(user, engagement, EngagementStatus.ABAST_ACORDAT);
        }

        Set<Long> ids = new LinkedHashSet<>(request.auditorIds());
        List<User> auditors = users.findAllById(ids);
        // Si algun id no existeix o no es d'un auditor, no s'assigna res.
        if (auditors.size() != ids.size() || auditors.stream().anyMatch(a -> a.getRole() != UserRole.AUDITOR)) {
            audit.log("ENGAGEMENT_ASSIGN", AuditResult.FAIL, user.id(), engagementId, null,
                    "auditors no valids " + ids);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }

        auditors.forEach(engagement::addAuditor);
        engagement.setStatus(EngagementStatus.ABAST_ACORDAT);
        audit.log("ENGAGEMENT_ASSIGN", AuditResult.OK, user.id(), engagementId, null, "auditors " + ids);
        return EngagementResponse.from(engagement);
    }

    // E02: l'estat nomes avanca pas a pas i nomes qui toca. Qualsevol altra cosa es 400 i la base no canvia.
    @Transactional
    public EngagementResponse changeStatus(Long engagementId, UserAccount user, ChangeStatusRequest request) {
        Engagement engagement = load(engagementId);
        if (!canSee(engagement, user)) {
            throw new AccessDeniedException("Sense acces a l'encarrec");
        }
        EngagementStatus to = request.status();
        // Acordar l'abast nomes es fa assignant auditors, aixi l'encarrec mai queda acordat sense ningu.
        if (to == EngagementStatus.ABAST_ACORDAT
                || !EngagementTransitions.isAllowed(engagement.getStatus(), to, actorFor(engagement, user))) {
            rejectTransition(user, engagement, to);
        }

        EngagementStatus from = engagement.getStatus();
        engagement.setStatus(to);
        audit.log("ENGAGEMENT_STATUS", AuditResult.OK, user.id(), engagementId, null, from + " -> " + to);
        return EngagementResponse.from(engagement);
    }

    private Engagement load(Long engagementId) {
        return engagements.findById(engagementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    // Les dades de l'Actor surten de la base i de la sessio, mai de la peticio.
    private Actor actorFor(Engagement engagement, UserAccount user) {
        boolean assigned = engagement.getAuditors().stream().anyMatch(a -> a.getId().equals(user.id()));
        boolean owner = engagement.getClientOrg().getId().equals(user.organizationId());
        return new Actor(user.role(), assigned, owner);
    }

    private boolean canSee(Engagement engagement, UserAccount user) {
        Actor actor = actorFor(engagement, user);
        return actor.isAdmin() || actor.isAssignedAuditor() || actor.isOwnerClient();
    }

    private void rejectTransition(UserAccount user, Engagement engagement, EngagementStatus to) {
        audit.log("ENGAGEMENT_STATUS", AuditResult.FAIL, user.id(), engagement.getId(), null,
                engagement.getStatus() + " -> " + to);
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
