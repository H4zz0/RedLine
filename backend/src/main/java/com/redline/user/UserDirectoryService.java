package com.redline.user;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.redline.model.entity.UserRole;
import com.redline.model.repository.UserRepository;

// E5: l'admin ha de poder triar auditors d'una llista en lloc d'escriure l'id a ma.
// Nomes l'admin ho veu: un client no ha de saber quins comptes te la consultora.
@Service
public class UserDirectoryService {

    private final UserRepository users;

    public UserDirectoryService(UserRepository users) {
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<UserSummary> listByRole(UserAccount user, String role) {
        if (!"ADMIN".equals(user.role())) {
            throw new AccessDeniedException("Nomes l'admin pot llistar usuaris");
        }
        return users.findByRoleOrderByEmail(parseRole(role)).stream().map(UserSummary::from).toList();
    }

    // Un rol que no existeix es error de la peticio, no un 500.
    private static UserRole parseRole(String role) {
        try {
            return UserRole.valueOf(role);
        }
        catch (IllegalArgumentException | NullPointerException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }
}
