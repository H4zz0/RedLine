package com.redline.engagement;

import static com.redline.model.entity.EngagementStatus.ABAST_ACORDAT;
import static com.redline.model.entity.EngagementStatus.EN_EXECUCIO;
import static com.redline.model.entity.EngagementStatus.INFORME_LLIURAT;
import static com.redline.model.entity.EngagementStatus.SOLICITAT;
import static com.redline.model.entity.EngagementStatus.TANCAT;

import java.util.Map;
import java.util.function.Predicate;

import com.redline.model.entity.EngagementStatus;

/** Regles de quins canvis d'estat es poden fer i qui els pot fer (amenaces E02 i E06). */
public final class EngagementTransitions {

    // Cada estat nomes pot avancar al seguent, i cada pas te la seva regla de qui el pot fer.
    // Tot el que no surt aqui (saltar passos, tornar enrere, tocar un encarrec tancat) es rebutja.
    private static final Map<EngagementStatus, Step> STEPS = Map.of(
            SOLICITAT, new Step(ABAST_ACORDAT, Actor::isAdmin),
            ABAST_ACORDAT, new Step(EN_EXECUCIO, Actor::isAssignedAuditor),
            EN_EXECUCIO, new Step(INFORME_LLIURAT, Actor::isAssignedAuditor),
            INFORME_LLIURAT, new Step(TANCAT, actor -> actor.isAdmin() || actor.isOwnerClient()));

    private EngagementTransitions() {
    }

    public static boolean isAllowed(EngagementStatus from, EngagementStatus to, Actor actor) {
        if (from == null || to == null || actor == null) {
            return false;
        }
        Step step = STEPS.get(from);
        return step != null && step.next() == to && step.whoCanDoIt().test(actor);
    }

    private record Step(EngagementStatus next, Predicate<Actor> whoCanDoIt) {
    }
}
