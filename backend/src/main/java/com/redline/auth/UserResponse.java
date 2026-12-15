package com.redline.auth;

import com.redline.user.UserAccount;

/** Cos de resposta de login i /me. Mai porta el hash de la contrasenya. */
public record UserResponse(
        Long id,
        String email,
        String role,
        Long organizationId,
        String organizationName) {

    public static UserResponse from(UserAccount account) {
        return new UserResponse(account.id(), account.email(), account.role(),
                account.organizationId(), account.organizationName());
    }
}
