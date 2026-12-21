package com.redline.user;

import com.redline.model.entity.User;

/** El minim per triar un usuari en un desplegable. Mai el hash ni dades de l'organitzacio. */
public record UserSummary(Long id, String email) {

    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getEmail());
    }
}
