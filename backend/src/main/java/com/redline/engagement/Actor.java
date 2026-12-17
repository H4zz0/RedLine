package com.redline.engagement;

/**
 * Qui vol fer un canvi sobre un encarrec, vist des del servidor.
 * assignedAuditor i clientOwner es calculen amb les dades de la sessio i de la base, mai amb el que envia el navegador.
 */
public record Actor(String role, boolean assignedAuditor, boolean clientOwner) {
}
