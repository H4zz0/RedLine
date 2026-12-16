package com.redline.user;

import java.util.Optional;

/**
 * Qui sap buscar comptes. Ho fa DbUserAccountService, que llegeix els usuaris de la base
 * amb el repositori de l'Oscar.
 */
public interface UserAccountService {

    Optional<UserAccount> findByEmail(String email);
}
