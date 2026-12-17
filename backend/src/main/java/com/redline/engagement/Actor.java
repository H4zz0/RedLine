package com.redline.engagement;

/**
 * Qui vol fer un canvi sobre un encarrec, vist des del servidor.
 * assignedAuditor i clientOwner es calculen amb les dades de la sessio i de la base, mai amb el que envia el navegador.
 */
public record Actor(String role, boolean assignedAuditor, boolean clientOwner) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    // Cal ser auditor i estar assignat: un auditor qualsevol no pot tocar encarrecs d'altres.
    public boolean isAssignedAuditor() {
        return "AUDITOR".equals(role) && assignedAuditor;
    }

    public boolean isOwnerClient() {
        return "CLIENT".equals(role) && clientOwner;
    }
}
