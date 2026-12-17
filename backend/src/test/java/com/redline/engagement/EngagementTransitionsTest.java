package com.redline.engagement;

import static com.redline.model.entity.EngagementStatus.ABAST_ACORDAT;
import static com.redline.model.entity.EngagementStatus.EN_EXECUCIO;
import static com.redline.model.entity.EngagementStatus.INFORME_LLIURAT;
import static com.redline.model.entity.EngagementStatus.SOLICITAT;
import static com.redline.model.entity.EngagementStatus.TANCAT;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Cicle 1 de TDD: les regles de canvi d'estat d'un encarrec.
 * Cobreix l'amenaca E02 (canvis d'estat no valids) i l'E06 (un auditor que s'assigna sol).
 */
class EngagementTransitionsTest {

    private static final Actor ADMIN = new Actor("ADMIN", false, false);
    private static final Actor AUDITOR_ASSIGNAT = new Actor("AUDITOR", true, false);
    private static final Actor AUDITOR_ALIE = new Actor("AUDITOR", false, false);
    private static final Actor CLIENT_PROPI = new Actor("CLIENT", false, true);
    private static final Actor CLIENT_ALIE = new Actor("CLIENT", false, false);

    @Test
    void nomesLAdminAcordaLAbast() {
        assertTrue(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, ADMIN));
    }

    // E06: l'auditor no pot fer el pas que l'assigna a un encarrec.
    @Test
    void niLAuditorNiElClientPodenAcordarLAbast() {
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, AUDITOR_ASSIGNAT));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, AUDITOR_ALIE));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, CLIENT_PROPI));
    }

    @Test
    void lAuditorAssignatComencaLExecucio() {
        assertTrue(EngagementTransitions.isAllowed(ABAST_ACORDAT, EN_EXECUCIO, AUDITOR_ASSIGNAT));
    }

    @Test
    void unAuditorNoAssignatNoPotComencar() {
        assertFalse(EngagementTransitions.isAllowed(ABAST_ACORDAT, EN_EXECUCIO, AUDITOR_ALIE));
    }

    @Test
    void lAuditorAssignatLliuraLInforme() {
        assertTrue(EngagementTransitions.isAllowed(EN_EXECUCIO, INFORME_LLIURAT, AUDITOR_ASSIGNAT));
        assertFalse(EngagementTransitions.isAllowed(EN_EXECUCIO, INFORME_LLIURAT, AUDITOR_ALIE));
        assertFalse(EngagementTransitions.isAllowed(EN_EXECUCIO, INFORME_LLIURAT, CLIENT_PROPI));
    }

    @Test
    void elClientPropiILAdminTanquen() {
        assertTrue(EngagementTransitions.isAllowed(INFORME_LLIURAT, TANCAT, CLIENT_PROPI));
        assertTrue(EngagementTransitions.isAllowed(INFORME_LLIURAT, TANCAT, ADMIN));
    }

    @Test
    void niUnAltreClientNiLAuditorTanquen() {
        assertFalse(EngagementTransitions.isAllowed(INFORME_LLIURAT, TANCAT, CLIENT_ALIE));
        assertFalse(EngagementTransitions.isAllowed(INFORME_LLIURAT, TANCAT, AUDITOR_ASSIGNAT));
    }

    // E02: ni tan sols l'admin es pot saltar passos.
    @Test
    void noEsPodenSaltarEstats() {
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, EN_EXECUCIO, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, TANCAT, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(ABAST_ACORDAT, INFORME_LLIURAT, AUDITOR_ASSIGNAT));
    }

    @Test
    void noEsPotTornarEnrere() {
        assertFalse(EngagementTransitions.isAllowed(EN_EXECUCIO, ABAST_ACORDAT, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(INFORME_LLIURAT, EN_EXECUCIO, AUDITOR_ASSIGNAT));
    }

    @Test
    void unEncarrecTancatJaNoCanvia() {
        assertFalse(EngagementTransitions.isAllowed(TANCAT, EN_EXECUCIO, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(TANCAT, SOLICITAT, ADMIN));
    }

    @Test
    void quedarseAlMateixEstatNoEsUnCanvi() {
        assertFalse(EngagementTransitions.isAllowed(EN_EXECUCIO, EN_EXECUCIO, AUDITOR_ASSIGNAT));
    }

    // Per defecte, denegar: dades que falten o un rol que no coneixem no passen mai.
    @Test
    void dadesBuidesORolDesconegutEsRebutgen() {
        assertFalse(EngagementTransitions.isAllowed(null, ABAST_ACORDAT, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, null, ADMIN));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, null));
        assertFalse(EngagementTransitions.isAllowed(SOLICITAT, ABAST_ACORDAT, new Actor("ROOT", true, true)));
    }
}
