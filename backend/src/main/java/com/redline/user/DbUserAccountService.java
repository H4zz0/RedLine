package com.redline.user;

import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.redline.model.repository.UserRepository;

@Service
public class DbUserAccountService implements UserAccountService {

    private final UserRepository users;

    public DbUserAccountService(UserRepository users) {
        this.users = users;
    }

    // Nomes lectura: l'organitzacio es carrega "mandrosa" i, sense transaccio, fallaria en llegir-ne el nom.
    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccount> findByEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
                .map(u -> new UserAccount(
                        u.getId(),
                        u.getEmail(),
                        u.getPasswordHash(),
                        u.getRole().name(),
                        u.getOrganization().getId(),
                        u.getOrganization().getName()));
    }
}
