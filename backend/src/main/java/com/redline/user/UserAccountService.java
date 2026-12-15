package com.redline.user;

import java.util.Optional;

/**
 * Qui sap buscar comptes. Avui ho fa InMemoryUserAccountService amb usuaris de prova;
 * dimecres es canvia per una implementacio que fa servir els repositoris de l'Oscar.
 */
public interface UserAccountService {

    Optional<UserAccount> findByEmail(String email);
}
