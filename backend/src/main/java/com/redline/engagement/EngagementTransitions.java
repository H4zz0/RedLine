package com.redline.engagement;

import com.redline.model.entity.EngagementStatus;

/** Regles de quins canvis d'estat es poden fer i qui els pot fer (amenaces E02 i E06). */
public final class EngagementTransitions {

    private EngagementTransitions() {
    }

    // TDD, pas vermell: encara no hi ha cap regla, aixi que de moment ho rebutja tot.
    public static boolean isAllowed(EngagementStatus from, EngagementStatus to, Actor actor) {
        return false;
    }
}
