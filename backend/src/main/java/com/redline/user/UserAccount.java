package com.redline.user;

/** Dades d'un compte tal com les necessita la seguretat. passwordHash es sempre un hash BCrypt. */
public record UserAccount(
        Long id,
        String email,
        String passwordHash,
        String role,
        Long organizationId,
        String organizationName) {
}
