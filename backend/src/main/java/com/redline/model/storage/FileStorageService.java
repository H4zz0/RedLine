package com.redline.model.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.redline.model.crypto.FileCipher;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.FileKind;
import com.redline.model.entity.FileRecord;
import com.redline.model.entity.User;
import com.redline.model.repository.FileRecordRepository;
import com.redline.model.storage.FileRejectedException.Reason;

/**
 * Desa i llegeix els fitxers dels encarrecs (R04).
 *
 * - El directori es configura amb redline.storage.dir (variable d'entorn REDLINE_STORAGE_DIR) i ha de ser fora del repositori.
 * - Al disc, cada fitxer es diu nomes amb un UUID generat pel servidor. El nom original es nomes una metadada
 *   i mai forma part de la ruta, aixi no hi ha path traversal ni sobreescriptures.
 * - Abans d'escriure es valida: mida, tipus (extensio + primers bytes) i quota de l'organitzacio.
 * - Els fitxers EVIDENCIA i INFORME es desen xifrats (C01). La mida i el sha256 de la taula son els del fitxer original.
 * - Aquest servei no comprova permisos: qui el crida ja ha de saber que l'usuari pot tocar l'encarrec.
 */
@Service
public class FileStorageService {

	public static final long MAX_FILE_BYTES = 10L * 1024 * 1024;
	static final int MAX_ORIGINAL_NAME_LENGTH = 255;

	private final FileRecordRepository fileRecords;
	private final FileCipher cipher;
	private final Path baseDir;
	private final long organizationQuotaBytes;

	public FileStorageService(FileRecordRepository fileRecords, FileCipher cipher,
			@Value("${redline.storage.dir}") String storageDir,
			@Value("${redline.storage.org-quota-bytes:104857600}") long organizationQuotaBytes) {
		this.fileRecords = fileRecords;
		this.cipher = cipher;
		this.baseDir = Path.of(storageDir).toAbsolutePath().normalize();
		this.organizationQuotaBytes = organizationQuotaBytes;
		try {
			Files.createDirectories(baseDir);
		}
		catch (IOException e) {
			throw new IllegalStateException("No es pot crear el directori de fitxers configurat a redline.storage.dir", e);
		}
	}

	/**
	 * Valida el fitxer, en guarda les metadades a la taula files i el desa al disc amb un nom UUID.
	 * Les metadades van primer perque el xifratge necessita l'id. Si despres no es pot escriure, la transaccio es desfa.
	 *
	 * @throws FileRejectedException si el fitxer no passa la validacio (no s'escriu res)
	 */
	@Transactional
	public FileRecord store(Engagement engagement, FileKind kind, String originalName, byte[] content, User uploadedBy) {
		String cleanName = cleanOriginalName(originalName);
		AllowedFileType type = validate(engagement, kind, cleanName, content);

		FileRecord saved = fileRecords.save(new FileRecord(engagement, kind, UUID.randomUUID(), cleanName,
				type.mimeType(), content.length, sha256(content), uploadedBy));
		write(pathFor(saved.getInternalName()), isEncrypted(kind) ? encrypt(content, saved) : content);
		return saved;
	}

	/** Llegeix el contingut original d'un fitxer ja desat. Qui crida ja ha comprovat el permis (E04). */
	public byte[] read(FileRecord fileRecord) {
		byte[] onDisk;
		try {
			onDisk = Files.readAllBytes(pathFor(fileRecord.getInternalName()));
		}
		catch (IOException e) {
			throw new UncheckedIOException("No s'ha pogut llegir el fitxer", e);
		}
		return isEncrypted(fileRecord.getKind()) ? decrypt(onDisk, fileRecord) : onDisk;
	}

	/** Mida, tipus (extensio + primers bytes) i quota. Torna el tipus detectat. */
	private AllowedFileType validate(Engagement engagement, FileKind kind, String cleanName, byte[] content) {
		if (content == null || content.length == 0) {
			throw new FileRejectedException(Reason.EMPTY);
		}
		if (content.length > MAX_FILE_BYTES) {
			throw new FileRejectedException(Reason.TOO_LARGE);
		}

		AllowedFileType type = AllowedFileType.fromFileName(cleanName)
				.filter(t -> AllowedFileType.allowedFor(kind).contains(t))
				.orElseThrow(() -> new FileRejectedException(Reason.TYPE_NOT_ALLOWED));
		if (!type.matches(content)) {
			throw new FileRejectedException(Reason.CONTENT_MISMATCH);
		}

		long used = fileRecords.sumSizeByOrganizationId(engagement.getClientOrg().getId());
		if (used + content.length > organizationQuotaBytes) {
			throw new FileRejectedException(Reason.QUOTA_EXCEEDED);
		}
		return type;
	}

	private static void write(Path target, byte[] bytes) {
		try {
			// CREATE_NEW: si per algun motiu ja existis, falla en lloc de sobreescriure.
			Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
		}
		catch (FileAlreadyExistsException e) {
			// Aquest fitxer ja hi era: no s'ha d'esborrar.
			throw new UncheckedIOException("No s'ha pogut desar el fitxer", e);
		}
		catch (IOException e) {
			// Si l'escriptura queda a mitges, no deixem un fitxer orfe al disc.
			deleteQuietly(target);
			throw new UncheckedIOException("No s'ha pogut desar el fitxer", e);
		}
	}

	/** L'autoritzacio no es xifra: C01 protegeix els resultats de l'auditoria. */
	private static boolean isEncrypted(FileKind kind) {
		return switch (kind) {
			case EVIDENCIA, INFORME -> true;
			case AUTORITZACIO -> false;
		};
	}

	private byte[] encrypt(byte[] content, FileRecord fileRecord) {
		try {
			return cipher.encrypt(content, associatedData(fileRecord));
		}
		catch (GeneralSecurityException e) {
			throw new IllegalStateException("No s'ha pogut xifrar el fitxer", e);
		}
	}

	private byte[] decrypt(byte[] encrypted, FileRecord fileRecord) {
		try {
			return cipher.decrypt(encrypted, associatedData(fileRecord));
		}
		catch (GeneralSecurityException e) {
			throw new IllegalStateException("No s'ha pogut desxifrar el fitxer " + fileRecord.getId(), e);
		}
	}

	/** Lliga el contingut xifrat al seu encarrec i al seu registre: si es mou a un altre, no es pot desxifrar. */
	private static String associatedData(FileRecord fileRecord) {
		return "engagement:" + fileRecord.getEngagement().getId() + ":file:" + fileRecord.getId();
	}

	/** Ruta al disc a partir del nom intern. Sempre dins del directori base. */
	Path pathFor(UUID internalName) {
		Path path = baseDir.resolve(internalName.toString()).normalize();
		if (!baseDir.equals(path.getParent())) {
			throw new IllegalStateException("Ruta de fitxer fora del directori de fitxers");
		}
		return path;
	}

	/** Nomes el nom final (sense carpetes), sense caracters de control i com a maxim 255 caracters. */
	static String cleanOriginalName(String originalName) {
		if (originalName == null) {
			return "fitxer";
		}
		String name = originalName;
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		if (slash >= 0) {
			name = name.substring(slash + 1);
		}
		name = name.replaceAll("\\p{Cntrl}", "").strip();
		if (name.isEmpty()) {
			return "fitxer";
		}
		return name.length() > MAX_ORIGINAL_NAME_LENGTH ? name.substring(name.length() - MAX_ORIGINAL_NAME_LENGTH) : name;
	}

	static String sha256(byte[] content) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 no disponible", e);
		}
	}

	private static void deleteQuietly(Path path) {
		try {
			Files.deleteIfExists(path);
		}
		catch (IOException ignored) {
			// No es pot fer res mes; l'error original es el que importa.
		}
	}
}
