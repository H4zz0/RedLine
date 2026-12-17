package com.redline.engagement;

import com.redline.model.entity.EngagementStatus;

/** Regles de quins canvis d'estat es poden fer i qui els pot fer (amenaces E02 i E06). */
public final class EngagementTransitions {

    private EngagementTransitions() {
    }

    public static boolean isAllowed(EngagementStatus from, EngagementStatus to, Actor actor) {
        if (from == null || to == null || actor == null || actor.role() == null) {
            return false;
        }
        if (from == EngagementStatus.SOLICITAT && to == EngagementStatus.ABAST_ACORDAT) {
            return actor.role().equals("ADMIN");
        }
        if (from == EngagementStatus.ABAST_ACORDAT && to == EngagementStatus.EN_EXECUCIO) {
            return actor.role().equals("AUDITOR") && actor.assignedAuditor();
        }
        if (from == EngagementStatus.EN_EXECUCIO && to == EngagementStatus.INFORME_LLIURAT) {
            return actor.role().equals("AUDITOR") && actor.assignedAuditor();
        }
        if (from == EngagementStatus.INFORME_LLIURAT && to == EngagementStatus.TANCAT) {
            return actor.role().equals("ADMIN") || (actor.role().equals("CLIENT") && actor.clientOwner());
        }
        return false;
    }
}
