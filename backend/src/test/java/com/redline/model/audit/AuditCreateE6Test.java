package com.redline.model.audit;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.redline.access.EngagementAccess;
import com.redline.comment.CommentRequest;
import com.redline.comment.CommentService;
import com.redline.model.entity.Comment;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.EngagementStatus;
import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.Severity;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.entity.Vulnerability;
import com.redline.model.repository.CommentRepository;
import com.redline.model.repository.EngagementRepository;
import com.redline.model.repository.UserRepository;
import com.redline.model.repository.VulnerabilityRepository;
import com.redline.user.UserAccount;
import com.redline.vulnerability.VulnerabilityRequest;
import com.redline.vulnerability.VulnerabilityService;

/**
 * Error E6: crear vulnerabilitats i comentaris queda al registre, nomes amb ids i gravetat.
 * La crida es comprova amb tots els arguments: si s'hi afegis el text, la prova fallaria.
 */
class AuditCreateE6Test {

	private static final Long ENGAGEMENT_ID = 1L;

	private AuditService audit;
	private VulnerabilityService vulnerabilityService;
	private CommentService commentService;
	private Engagement engagement;
	private final UserAccount auditor = new UserAccount(3L, "auditor@redline.test", "x", "AUDITOR", 1L, "Consultora");

	@BeforeEach
	void setUp() {
		audit = mock(AuditService.class);
		EngagementRepository engagements = mock(EngagementRepository.class);
		UserRepository users = mock(UserRepository.class);
		VulnerabilityRepository vulnerabilities = mock(VulnerabilityRepository.class);
		CommentRepository comments = mock(CommentRepository.class);
		EngagementAccess access = new EngagementAccess(engagements);
		vulnerabilityService = new VulnerabilityService(vulnerabilities, users, access, audit);
		commentService = new CommentService(comments, users, access, audit);

		Organization empresaA = withId(new Organization("Empresa A", OrganizationType.CLIENT), 2L);
		Organization consultora = withId(new Organization("Consultora", OrganizationType.CONSULTORA), 1L);
		User clientUser = withId(new User(empresaA, "client@redline.test", "x", UserRole.CLIENT), 1L);
		User auditorUser = withId(new User(consultora, "auditor@redline.test", "x", UserRole.AUDITOR), 3L);
		engagement = withId(new Engagement(empresaA, clientUser, "Pentest web", "app.empresa-a.test", null, null),
				ENGAGEMENT_ID);
		engagement.addAuditor(auditorUser);
		engagement.setStatus(EngagementStatus.EN_EXECUCIO);

		when(engagements.findById(ENGAGEMENT_ID)).thenReturn(Optional.of(engagement));
		when(users.findById(3L)).thenReturn(Optional.of(auditorUser));
		when(vulnerabilities.save(any(Vulnerability.class))).thenAnswer(inv -> withId(inv.getArgument(0), 20L));
		when(comments.save(any(Comment.class))).thenAnswer(inv -> withId(inv.getArgument(0), 30L));
	}

	@Test
	void crearUnaVulnerabilitatQuedaAlRegistreSenseLaDescripcio() {
		vulnerabilityService.create(ENGAGEMENT_ID, vulnerability(), auditor);

		verify(audit).log("VULN_CREATE", AuditResult.OK, 3L, ENGAGEMENT_ID, 20L, "ALTA");
	}

	@Test
	void unaVulnerabilitatRebutjadaNoQuedaComACreada() {
		engagement.setStatus(EngagementStatus.TANCAT);

		assertThatThrownBy(() -> vulnerabilityService.create(ENGAGEMENT_ID, vulnerability(), auditor))
				.isInstanceOf(ResponseStatusException.class);

		verifyNoInteractions(audit);
	}

	@Test
	void crearUnComentariQuedaAlRegistreSenseElText() {
		commentService.create(ENGAGEMENT_ID, new CommentRequest("Text privat del comentari"), auditor);

		verify(audit).log("COMMENT_CREATE", AuditResult.OK, 3L, ENGAGEMENT_ID, 30L, null);
	}

	private static VulnerabilityRequest vulnerability() {
		return new VulnerabilityRequest("Injeccio SQL al login", Severity.ALTA, "app.empresa-a.test",
				"Consultes parametritzades");
	}

	// Les entitats no tenen setId perque l'id el posa la base; a la prova el posem a ma.
	private static <T> T withId(T entity, Long id) {
		ReflectionTestUtils.setField(entity, "id", id);
		return entity;
	}
}
