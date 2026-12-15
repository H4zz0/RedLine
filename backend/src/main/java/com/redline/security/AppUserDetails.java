package com.redline.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.redline.user.UserAccount;

/** L'usuari que Spring Security guarda a la sessio. El perfil es converteix en ROLE_CLIENT, ROLE_AUDITOR o ROLE_ADMIN. */
public class AppUserDetails implements UserDetails {

    private final UserAccount account;

    public AppUserDetails(UserAccount account) {
        this.account = account;
    }

    public UserAccount account() {
        return account;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + account.role()));
    }

    @Override
    public String getPassword() {
        return account.passwordHash();
    }

    @Override
    public String getUsername() {
        return account.email();
    }
}
