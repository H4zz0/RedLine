package com.redline.user;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Usuaris falsos nomes per al perfil "dev", fins que hi hagi els repositoris reals.
 * La contrasenya de prova ve de la variable d'entorn DEV_PASSWORD i es guarda en memoria
 * ja encriptada amb BCrypt: no hi ha cap contrasenya escrita al codi.
 */
@Service
@Profile("dev")
public class InMemoryUserAccountService implements UserAccountService {

    private final Map<String, UserAccount> perCorreu = new HashMap<>();

    public InMemoryUserAccountService(PasswordEncoder encoder, @Value("${DEV_PASSWORD}") String devPassword) {
        String hash = encoder.encode(devPassword);
        afegeix(new UserAccount(1L, "client@redline.test", hash, "CLIENT", 2L, "Empresa A"));
        afegeix(new UserAccount(2L, "client2@redline.test", hash, "CLIENT", 3L, "Empresa B"));
        afegeix(new UserAccount(3L, "auditor@redline.test", hash, "AUDITOR", 1L, "Consultora"));
        afegeix(new UserAccount(4L, "admin@redline.test", hash, "ADMIN", 1L, "Consultora"));
    }

    private void afegeix(UserAccount compte) {
        perCorreu.put(compte.email(), compte);
    }

    @Override
    public Optional<UserAccount> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(perCorreu.get(email.strip().toLowerCase(Locale.ROOT)));
    }
}
