package com.redline.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.UserRepository;

/** E5: la llista d'auditors nomes la veu l'admin i no porta mai el hash de la contrasenya. */
class UserDirectoryServiceTest {

	private UserRepository users;
	private UserDirectoryService service;

	@BeforeEach
	void setUp() {
		users = mock(UserRepository.class);
		service = new UserDirectoryService(users);
	}

	@Test
	void ladminRepLaLlistaDAuditorsNomesAmbIdICorreu() {
		Organization consultora = new Organization("Consultora", OrganizationType.CONSULTORA);
		User auditor = new User(consultora, "auditor@redline.test", "$2a$10$hashdeprova", UserRole.AUDITOR);
		ReflectionTestUtils.setField(auditor, "id", 3L);
		when(users.findByRoleOrderByEmail(UserRole.AUDITOR)).thenReturn(List.of(auditor));

		List<UserSummary> result = service.listByRole(admin(), "AUDITOR");

		assertThat(result).containsExactly(new UserSummary(3L, "auditor@redline.test"));
		assertThat(result.toString()).doesNotContain("$2a$");
	}

	@Test
	void unClientNoPotLlistarUsuaris() {
		UserAccount client = new UserAccount(1L, "client@redline.test", "x", "CLIENT", 2L, "Empresa A");

		assertThatThrownBy(() -> service.listByRole(client, "AUDITOR")).isInstanceOf(AccessDeniedException.class);
		verifyNoInteractions(users);
	}

	@Test
	void unRolQueNoExisteixEs400() {
		assertThatThrownBy(() -> service.listByRole(admin(), "HACKER")).isInstanceOf(ResponseStatusException.class);
	}

	private static UserAccount admin() {
		return new UserAccount(4L, "admin@redline.test", "x", "ADMIN", 1L, "Consultora");
	}
}
