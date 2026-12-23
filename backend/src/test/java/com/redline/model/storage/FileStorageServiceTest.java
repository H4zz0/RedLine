package com.redline.model.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.util.ReflectionTestUtils;

import com.google.crypto.tink.InsecureSecretKeyAccess;
import com.google.crypto.tink.KeysetHandle;
import com.google.crypto.tink.TinkJsonProtoKeysetFormat;
import com.google.crypto.tink.aead.AeadConfig;
import com.google.crypto.tink.aead.PredefinedAeadParameters;
import com.redline.model.crypto.FileCipher;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.FileKind;
import com.redline.model.entity.FileRecord;
import com.redline.model.entity.Organization;
import com.redline.model.entity.OrganizationType;
import com.redline.model.entity.User;
import com.redline.model.entity.UserRole;
import com.redline.model.repository.FileRecordRepository;
import com.redline.model.storage.FileRejectedException.Reason;

/**
 * Proves del FileStorageService amb un directori temporal i sense base de dades.
 */
class FileStorageServiceTest {

	private static final long QUOTA = 1024 * 1024;
	private static final byte[] PDF = "%PDF-1.7\nprova".getBytes(StandardCharsets.US_ASCII);

	@TempDir
	Path storageDir;

	private FileRecordRepository fileRecords;
	private FileStorageService storage;
	private Engagement engagement;
	private User user;

	@BeforeEach
	void setUp() throws GeneralSecurityException {
		fileRecords = mock(FileRecordRepository.class);
		AtomicLong nextId = new AtomicLong(1);
		when(fileRecords.save(any(FileRecord.class)))
				.thenAnswer(invocation -> withId(invocation.getArgument(0), nextId.getAndIncrement()));
		storage = new FileStorageService(fileRecords, new FileCipher(newKeyset()), storageDir.toString(), QUOTA);

		Organization empresaA = new Organization("Empresa A", OrganizationType.CLIENT);
		user = new User(empresaA, "client@redline.test", "hash", UserRole.CLIENT);
		engagement = withId(new Engagement(empresaA, user, "Aplicacio web", "Portal", null, null), 1L);
	}

	// La clau es genera a cada execucio: al repositori no n'hi ha cap.
	private static String newKeyset() throws GeneralSecurityException {
		AeadConfig.register();
		KeysetHandle handle = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM);
		return TinkJsonProtoKeysetFormat.serializeKeyset(handle, InsecureSecretKeyAccess.get());
	}

	// Les entitats no tenen setId perque l'id el posa la base; a la prova el posem a ma.
	private static <T> T withId(T entity, Long id) {
		ReflectionTestUtils.setField(entity, "id", id);
		return entity;
	}

	private Path onDisk(FileRecord fileRecord) {
		return storageDir.resolve(fileRecord.getInternalName().toString());
	}

	private void assertRejected(Reason reason, FileKind kind, String name, byte[] content) throws IOException {
		assertThatThrownBy(() -> storage.store(engagement, kind, name, content, user))
				.isInstanceOf(FileRejectedException.class)
				.extracting(e -> ((FileRejectedException) e).getReason())
				.isEqualTo(reason);
		verify(fileRecords, never()).save(any());
		try (var files = Files.list(storageDir)) {
			assertThat(files).as("no s'ha d'escriure cap fitxer").isEmpty();
		}
	}

	@Test
	void desaElFitxerAmbNomUuidIMetadades() throws IOException {
		FileRecord saved = storage.store(engagement, FileKind.INFORME, "informe final.pdf", PDF, user);

		assertThat(onDisk(saved)).exists();
		assertThat(saved.getOriginalName()).isEqualTo("informe final.pdf");
		assertThat(saved.getMimeType()).isEqualTo("application/pdf");
		assertThat(saved.getSizeBytes()).isEqualTo(PDF.length);
		assertThat(saved.getSha256()).hasSize(64).isEqualTo(FileStorageService.sha256(PDF));
		assertThat(storage.read(saved)).isEqualTo(PDF);
	}

	@Test
	void lInformeILEvidenciaEsDesenXifrats() throws IOException {
		byte[] text = "contrasenya trobada al servidor".getBytes(StandardCharsets.UTF_8);
		FileRecord informe = storage.store(engagement, FileKind.INFORME, "informe.pdf", PDF, user);
		FileRecord evidencia = storage.store(engagement, FileKind.EVIDENCIA, "notes.txt", text, user);

		assertThat(Files.readString(onDisk(informe), StandardCharsets.ISO_8859_1)).doesNotContain("%PDF", "prova");
		assertThat(Files.readString(onDisk(evidencia), StandardCharsets.ISO_8859_1)).doesNotContain("contrasenya");
		assertThat(storage.read(informe)).isEqualTo(PDF);
		assertThat(storage.read(evidencia)).isEqualTo(text);
	}

	@Test
	void lAutoritzacioEsDesaSenseXifrar() throws IOException {
		FileRecord saved = storage.store(engagement, FileKind.AUTORITZACIO, "autoritzacio.pdf", PDF, user);

		assertThat(Files.readAllBytes(onDisk(saved))).isEqualTo(PDF);
		assertThat(storage.read(saved)).isEqualTo(PDF);
	}

	@Test
	void unFitxerAlteratAlDiscNoEsPotLlegir() throws IOException {
		FileRecord saved = storage.store(engagement, FileKind.INFORME, "informe.pdf", PDF, user);
		byte[] altered = Files.readAllBytes(onDisk(saved));
		altered[altered.length - 1] ^= 1;
		Files.write(onDisk(saved), altered);

		assertThatThrownBy(() -> storage.read(saved)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void unFitxerSubstituitPerUnSenseXifrarNoEsPotLlegir() throws IOException {
		FileRecord saved = storage.store(engagement, FileKind.INFORME, "informe.pdf", PDF, user);
		Files.write(onDisk(saved), PDF);

		assertThatThrownBy(() -> storage.read(saved)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void unFitxerMogutAUnAltreEncarrecNoEsPotLlegir() throws IOException {
		Engagement other = withId(new Engagement(engagement.getClientOrg(), user, "Xarxa", "Oficina", null, null), 2L);
		FileRecord first = storage.store(engagement, FileKind.INFORME, "informe.pdf", PDF, user);
		FileRecord second = storage.store(other, FileKind.INFORME, "informe.pdf", PDF, user);
		Files.write(onDisk(second), Files.readAllBytes(onDisk(first)));

		assertThatThrownBy(() -> storage.read(second)).isInstanceOf(IllegalStateException.class);
	}

	@Test
	void elNomOriginalMaiFormaPartDeLaRuta() throws IOException {
		FileRecord saved = storage.store(engagement, FileKind.EVIDENCIA, "..\\..\\windows/../../etc/passwd.txt",
				"text normal".getBytes(StandardCharsets.UTF_8), user);

		assertThat(saved.getOriginalName()).isEqualTo("passwd.txt");
		try (var files = Files.list(storageDir)) {
			assertThat(files.map(p -> p.getFileName().toString()))
					.containsExactly(saved.getInternalName().toString());
		}
	}

	@Test
	void rebutjaUnFitxerBuit() throws IOException {
		assertRejected(Reason.EMPTY, FileKind.EVIDENCIA, "buit.txt", new byte[0]);
	}

	@Test
	void rebutjaUnFitxerDeMesDe10Mb() throws IOException {
		byte[] big = new byte[(int) FileStorageService.MAX_FILE_BYTES + 1];
		System.arraycopy(PDF, 0, big, 0, PDF.length);
		assertRejected(Reason.TOO_LARGE, FileKind.INFORME, "gran.pdf", big);
	}

	@Test
	void rebutjaUnaExtensioNoPermesa() throws IOException {
		assertRejected(Reason.TYPE_NOT_ALLOWED, FileKind.EVIDENCIA, "script.exe", new byte[] { 'M', 'Z', 1, 2 });
	}

	@Test
	void lInformeNomesPotSerPdf() throws IOException {
		assertRejected(Reason.TYPE_NOT_ALLOWED, FileKind.INFORME, "informe.txt",
				"text".getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void rebutjaUnExecutableCanviatDeNomAPdf() throws IOException {
		assertRejected(Reason.CONTENT_MISMATCH, FileKind.AUTORITZACIO, "autoritzacio.pdf",
				new byte[] { 'M', 'Z', (byte) 0x90, 0, 3, 0 });
	}

	@Test
	void rebutjaUnBinariAmbExtensioTxt() throws IOException {
		assertRejected(Reason.CONTENT_MISMATCH, FileKind.EVIDENCIA, "notes.txt", new byte[] { 'a', 0, 'b' });
	}

	@Test
	void rebutjaSiSuperaLaQuotaDeLOrganitzacio() throws IOException {
		when(fileRecords.sumSizeByOrganizationId(any())).thenReturn(QUOTA - 5);
		assertRejected(Reason.QUOTA_EXCEEDED, FileKind.INFORME, "informe.pdf", PDF);
	}

	@Test
	void dosFitxersAmbElMateixNomNoEsSobreescriuen() {
		FileRecord first = storage.store(engagement, FileKind.INFORME, "informe.pdf", PDF, user);
		byte[] other = Arrays.copyOf(PDF, PDF.length + 1);
		FileRecord second = storage.store(engagement, FileKind.INFORME, "informe.pdf", other, user);

		assertThat(first.getInternalName()).isNotEqualTo(second.getInternalName());
		assertThat(storage.read(first)).isEqualTo(PDF);
		assertThat(storage.read(second)).isEqualTo(other);
	}

	@Test
	void laRutaInternaSempreEsDinsDelDirectori() {
		UUID id = UUID.randomUUID();
		assertThat(storage.pathFor(id).getParent()).isEqualTo(storageDir.toAbsolutePath().normalize());
	}
}
