package com.redline.engagement;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import com.redline.access.EngagementAccess;
import com.redline.access.EngagementAccessDeniedException;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.EngagementStatus;
import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.EngagementRepository;
import com.redline.model.repository.UserRepository;
import com.redline.user.UserAccount;

/**
 * Comprova que cada creacio, assignacio i canvi d'estat d'un encarrec queda al registre d'auditoria,
 * tant si surt be com si es rebutja.
 */
class EngagementServiceAuditTest {

	private static final Long ENGAGEMENT_ID = 1L;

	private EngagementRepository engagements;
	private UserRepository users;
	private AuditService audit;
	private EngagementService service;

	private Organization client;
	private User clientUser;
	private User auditorUser;
	private Engagement engagement;

	@BeforeEach
	void setUp() {
		engagements = mock(EngagementRepository.class);
		users = mock(UserRepository.class);
		audit = mock(AuditService.class);
		service = new EngagementService(engagements, users, audit, new EngagementAccess(engagements));

		client = withId(new Organization("Empresa A", OrganizationType.CLIENT), 2L);
		Organization consultora = withId(new Organization("Consultora", OrganizationType.CONSULTORA), 1L);
		clientUser = withId(new User(client, "client@redline.test", "x", UserRole.CLIENT), 1L);
		auditorUser = withId(new User(consultora, "auditor@redline.test", "x", UserRole.AUDITOR), 3L);

		engagement = withId(new Engagement(client, clientUser, "Pentest web", "app.empresa-a.test",
				LocalDate.of(2027, 1, 11), LocalDate.of(2027, 1, 22)), ENGAGEMENT_ID);
		when(engagements.findById(ENGAGEMENT_ID)).thenReturn(Optional.of(engagement));
	}

	@Test
	void createRegistraOkAmbUsuariIEncarrec() {
		when(users.findById(1L)).thenReturn(Optional.of(clientUser));
		when(engagements.save(any(Engagement.class))).thenAnswer(inv -> withId(inv.getArgument(0), 10L));

		service.create(account(clientUser, "CLIENT", 2L), new CreateEngagementRequest("Pentest web",
				"app.empresa-a.test", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 5)));

		verify(audit).log("ENGAGEMENT_CREATE", AuditResult.OK, 1L, 10L, null, null);
	}

	@Test
	void assignacioCorrectaRegistraOkAmbElsAuditors() {
		when(users.findAllById(any())).thenReturn(List.of(auditorUser));

		service.assignAuditors(ENGAGEMENT_ID, admin(), new AssignAuditorsRequest(List.of(3L)));

		verify(audit).log("ENGAGEMENT_ASSIGN", AuditResult.OK, 99L, ENGAGEMENT_ID, null, "auditors [3]");
	}

	@Test
	void assignacioAmbUnNoAuditorRegistraFail() {
		when(users.findAllById(any())).thenReturn(List.of(clientUser));

		assertThatThrownBy(() -> service.assignAuditors(ENGAGEMENT_ID, admin(),
				new AssignAuditorsRequest(List.of(1L)))).isInstanceOf(ResponseStatusException.class);

		verify(audit).log("ENGAGEMENT_ASSIGN", AuditResult.FAIL, 99L, ENGAGEMENT_ID, null,
				"auditors no valids [1]");
		assertThat(engagement.getStatus()).isEqualTo(EngagementStatus.SOLICITAT);
	}

	@Test
	void canviDEstatPermesRegistraOkAmbElCanvi() {
		engagement.addAuditor(auditorUser);
		engagement.setStatus(EngagementStatus.ABAST_ACORDAT);

		service.changeStatus(ENGAGEMENT_ID, account(auditorUser, "AUDITOR", 1L),
				new ChangeStatusRequest(EngagementStatus.EN_EXECUCIO));

		verify(audit).log("ENGAGEMENT_STATUS", AuditResult.OK, 3L, ENGAGEMENT_ID, null,
				"ABAST_ACORDAT -> EN_EXECUCIO");
	}

	@Test
	void saltarPassosRegistraFailIEstatNoCanvia() {
		assertThatThrownBy(() -> service.changeStatus(ENGAGEMENT_ID, admin(),
				new ChangeStatusRequest(EngagementStatus.TANCAT))).isInstanceOf(ResponseStatusException.class);

		verify(audit).log("ENGAGEMENT_STATUS", AuditResult.FAIL, 99L, ENGAGEMENT_ID, null, "SOLICITAT -> TANCAT");
		assertThat(engagement.getStatus()).isEqualTo(EngagementStatus.SOLICITAT);
	}

	// E4: si l'encarrec ja no es SOLICITAT, el rebuig queda com a assignacio i no com a canvi d'estat.
	@Test
	void assignarUnEncarrecJaAcordatRegistraAssignFail() {
		engagement.setStatus(EngagementStatus.ABAST_ACORDAT);

		assertThatThrownBy(() -> service.assignAuditors(ENGAGEMENT_ID, admin(),
				new AssignAuditorsRequest(List.of(3L)))).isInstanceOf(ResponseStatusException.class);

		verify(audit).log("ENGAGEMENT_ASSIGN", AuditResult.FAIL, 99L, ENGAGEMENT_ID, null, "estat ABAST_ACORDAT");
		verify(audit, never()).log(eq("ENGAGEMENT_STATUS"), any(), any(), any(), any(), any());
	}

	// E7 i R02 amb EngagementAccess: un client d'una altra empresa rep el 403 amb l'id de l'encarrec.
	@Test
	void clientDUnaAltraEmpresaNoPotCanviarLEstat() {
		UserAccount altreClient = new UserAccount(5L, "client2@redline.test", "x", "CLIENT", 7L, "Empresa B");

		assertThatThrownBy(() -> service.changeStatus(ENGAGEMENT_ID, altreClient,
				new ChangeStatusRequest(EngagementStatus.TANCAT)))
				.isInstanceOfSatisfying(EngagementAccessDeniedException.class,
						ex -> assertThat(ex.getEngagementId()).isEqualTo(ENGAGEMENT_ID));
		assertThat(engagement.getStatus()).isEqualTo(EngagementStatus.SOLICITAT);
	}

	private static UserAccount admin() {
		return new UserAccount(99L, "admin@redline.test", "x", "ADMIN", 1L, "Consultora");
	}

	private static UserAccount account(User user, String role, Long organizationId) {
		return new UserAccount(user.getId(), user.getEmail(), "x", role, organizationId, "org");
	}

	// Les entitats no tenen setId perque l'id el posa la base; a la prova el posem a ma.
	private static <T> T withId(T entity, Long id) {
		ReflectionTestUtils.setField(entity, "id", id);
		return entity;
	}
}
