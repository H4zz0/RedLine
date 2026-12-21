package com.redline.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import com.redline.access.EngagementAccess;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.FileKind;
import com.redline.model.entity.FileRecord;
import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.EngagementRepository;
import com.redline.model.repository.FileRecordRepository;
import com.redline.model.repository.UserRepository;
import com.redline.model.storage.FileRejectedException;
import com.redline.model.storage.FileRejectedException.Reason;
import com.redline.model.storage.FileStorageService;
import com.redline.user.UserAccount;

/**
 * Permisos de pujada i baixada (E9 i E04) amb el control d'acces real (EngagementAccess)
 * i sense base de dades ni disc.
 */
class FileServiceTest {

	private static final Long ENGAGEMENT_ID = 1L;
	private static final Long FILE_ID = 7L;
	private static final byte[] PDF = "%PDF-1.7 prova".getBytes(StandardCharsets.US_ASCII);

	private FileStorageService storage;
	private FileRecordRepository files;
	private UserRepository users;
	private AuditService audit;
	private FileService service;

	private Engagement engagement;
	private User clientUser;
	private User auditorUser;
	private FileRecord informe;

	@BeforeEach
	void setUp() {
		storage = mock(FileStorageService.class);
		files = mock(FileRecordRepository.class);
		users = mock(UserRepository.class);
		audit = mock(AuditService.class);
		EngagementRepository engagements = mock(EngagementRepository.class);
		service = new FileService(storage, files, users, new EngagementAccess(engagements), audit);

		Organization empresaA = withId(new Organization("Empresa A", OrganizationType.CLIENT), 2L);
		Organization consultora = withId(new Organization("Consultora", OrganizationType.CONSULTORA), 1L);
		clientUser = withId(new User(empresaA, "client@redline.test", "x", UserRole.CLIENT), 1L);
		auditorUser = withId(new User(consultora, "auditor@redline.test", "x", UserRole.AUDITOR), 3L);

		engagement = withId(new Engagement(empresaA, clientUser, "Pentest web", "app.empresa-a.test", null, null),
				ENGAGEMENT_ID);
		engagement.addAuditor(auditorUser);
		when(engagements.findById(ENGAGEMENT_ID)).thenReturn(Optional.of(engagement));

		informe = withId(new FileRecord(engagement, FileKind.INFORME, UUID.randomUUID(), "informe.pdf",
				"application/pdf", PDF.length, "0".repeat(64), auditorUser), FILE_ID);
		when(files.findById(FILE_ID)).thenReturn(Optional.of(informe));
	}

	@Test
	void unClientDUnaAltraEmpresaNoPotBaixarElFitxer() {
		UserAccount client2 = new UserAccount(2L, "client2@redline.test", "x", "CLIENT", 3L, "Empresa B");

		assertThatThrownBy(() -> service.download(FILE_ID, client2)).isInstanceOf(AccessDeniedException.class);

		verify(storage, never()).read(any());
		verify(audit, never()).log(anyString(), any(), any(), any(), any(), any());
	}

	@Test
	void elClientDeLEncarrecBaixaElFitxerIQuedaAlRegistre() {
		when(storage.read(informe)).thenReturn(PDF);

		DownloadedFile file = service.download(FILE_ID, account(clientUser, "CLIENT", 2L));

		assertThat(file.content()).isEqualTo(PDF);
		assertThat(file.mimeType()).isEqualTo("application/pdf");
		assertThat(file.fileName()).isEqualTo("informe.pdf");
		verify(audit).log("FILE_DOWNLOAD", AuditResult.OK, 1L, ENGAGEMENT_ID, FILE_ID, null);
	}

	@Test
	void unAuditorNoAssignatNoPotPujar() {
		UserAccount altreAuditor = new UserAccount(9L, "altre@redline.test", "x", "AUDITOR", 1L, "Consultora");

		assertThatThrownBy(() -> service.upload(ENGAGEMENT_ID, FileKind.EVIDENCIA, "captura.png", PDF, altreAuditor))
				.isInstanceOf(AccessDeniedException.class);

		verifyNoInteractions(storage);
	}

	@Test
	void unClientNoPotPujarUnInforme() {
		assertThatThrownBy(() -> service.upload(ENGAGEMENT_ID, FileKind.INFORME, "informe.pdf", PDF,
				account(clientUser, "CLIENT", 2L))).isInstanceOf(AccessDeniedException.class);

		verifyNoInteractions(storage);
	}

	@Test
	void elClientPujaLAutoritzacioIQuedaAlRegistre() {
		FileRecord saved = withId(new FileRecord(engagement, FileKind.AUTORITZACIO, UUID.randomUUID(),
				"autoritzacio.pdf", "application/pdf", PDF.length, "0".repeat(64), clientUser), 8L);
		when(users.findById(1L)).thenReturn(Optional.of(clientUser));
		when(storage.store(engagement, FileKind.AUTORITZACIO, "autoritzacio.pdf", PDF, clientUser)).thenReturn(saved);

		FileResponse response = service.upload(ENGAGEMENT_ID, FileKind.AUTORITZACIO, "autoritzacio.pdf", PDF,
				account(clientUser, "CLIENT", 2L));

		assertThat(response.id()).isEqualTo(8L);
		assertThat(response.kind()).isEqualTo("AUTORITZACIO");
		verify(audit).log("FILE_UPLOAD", AuditResult.OK, 1L, ENGAGEMENT_ID, 8L, "AUTORITZACIO");
	}

	@Test
	void unPdfFalsEsRebutjaIQuedaAlRegistreSenseElNom() {
		when(users.findById(3L)).thenReturn(Optional.of(auditorUser));
		when(storage.store(any(), any(), any(), any(), any()))
				.thenThrow(new FileRejectedException(Reason.CONTENT_MISMATCH));

		assertThatThrownBy(() -> service.upload(ENGAGEMENT_ID, FileKind.INFORME, "programa.pdf",
				"MZ executable".getBytes(StandardCharsets.US_ASCII), account(auditorUser, "AUDITOR", 1L)))
				.isInstanceOf(FileRejectedException.class);

		verify(audit).log("FILE_UPLOAD", AuditResult.FAIL, 3L, ENGAGEMENT_ID, null, "CONTENT_MISMATCH");
	}

	@Test
	void laLlistaNoDonaLaRutaNiElNomIntern() {
		when(files.findByEngagementIdOrderByCreatedAtDesc(ENGAGEMENT_ID)).thenReturn(List.of(informe));

		List<FileResponse> list = service.listFor(ENGAGEMENT_ID, account(auditorUser, "AUDITOR", 1L));

		assertThat(list).hasSize(1);
		assertThat(list.getFirst().toString()).doesNotContain(informe.getInternalName().toString());
	}

	@Test
	void elNomDeLaCapcaleraNoPortaCometesNiSaltsDeLinia() {
		assertThat(FileService.headerFileName("in\"forme\r\nX-Header: 1.pdf")).isEqualTo("in_forme__X-Header__1.pdf");
		assertThat(FileService.headerFileName("..")).isEqualTo("fitxer");
		assertThat(FileService.headerFileName(null)).isEqualTo("fitxer");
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
