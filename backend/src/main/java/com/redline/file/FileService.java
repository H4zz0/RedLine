package com.redline.file;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.redline.access.EngagementAccess;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.FileKind;
import com.redline.model.entity.FileRecord;
import com.redline.model.entity.User;
import com.redline.model.repository.FileRecordRepository;
import com.redline.model.repository.UserRepository;
import com.redline.model.storage.FileRejectedException;
import com.redline.model.storage.FileStorageService;
import com.redline.user.UserAccount;

/**
 * Pujar, llistar i baixar fitxers d'un encarrec (E9).
 * Els permisos es comproven aqui amb la sessio i la base de dades, mai amb el que envia el navegador.
 */
@Service
public class FileService {

	private final FileStorageService storage;
	private final FileRecordRepository files;
	private final UserRepository users;
	private final EngagementAccess access;
	private final AuditService audit;

	public FileService(FileStorageService storage, FileRecordRepository files, UserRepository users,
			EngagementAccess access, AuditService audit) {
		this.storage = storage;
		this.files = files;
		this.users = users;
		this.access = access;
		this.audit = audit;
	}

	// AUTORITZACIO: el client de l'encarrec. EVIDENCIA i INFORME: l'auditor assignat. Ningu mes.
	@Transactional
	public FileResponse upload(Long engagementId, FileKind kind, String originalName, byte[] content,
			UserAccount user) {
		Engagement engagement = access.loadIfAllowed(engagementId, user);
		if (!canUpload(engagement, kind, user)) {
			throw new AccessDeniedException("No pot pujar aquest tipus de fitxer");
		}
		User uploader = users.findById(user.id())
				.orElseThrow(() -> new AccessDeniedException("Usuari desconegut"));

		FileRecord saved;
		try {
			saved = storage.store(engagement, kind, originalName, content, uploader);
		}
		catch (FileRejectedException e) {
			// Nomes el motiu: mai el nom ni el contingut del fitxer.
			audit.log("FILE_UPLOAD", AuditResult.FAIL, user.id(), engagementId, null, e.getReason().name());
			throw e;
		}
		audit.log("FILE_UPLOAD", AuditResult.OK, user.id(), engagementId, saved.getId(), kind.name());
		return FileResponse.from(saved);
	}

	// Qui pot veure l'encarrec pot veure'n la llista de fitxers.
	@Transactional(readOnly = true)
	public List<FileResponse> listFor(Long engagementId, UserAccount user) {
		access.loadIfAllowed(engagementId, user);
		return files.findByEngagementIdOrderByCreatedAtDesc(engagementId).stream()
				.map(FileResponse::from)
				.toList();
	}

	// E04: el fitxer nomes es baixa si l'usuari pot veure el seu encarrec. Si no, 403 i ACCESS_DENIED al registre.
	@Transactional(readOnly = true)
	public DownloadedFile download(Long fileId, UserAccount user) {
		FileRecord fileRecord = files.findById(fileId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
		Long engagementId = fileRecord.getEngagement().getId();
		access.loadIfAllowed(engagementId, user);

		byte[] content = storage.read(fileRecord);
		audit.log("FILE_DOWNLOAD", AuditResult.OK, user.id(), engagementId, fileId, null);
		return new DownloadedFile(headerFileName(fileRecord.getOriginalName()), fileRecord.getMimeType(), content);
	}

	private boolean canUpload(Engagement engagement, FileKind kind, UserAccount user) {
		return switch (kind) {
			// loadIfAllowed ja garanteix que un client nomes arriba aqui amb encarrecs de la seva organitzacio.
			case AUTORITZACIO -> "CLIENT".equals(user.role());
			case EVIDENCIA, INFORME -> access.isAssignedAuditor(engagement, user);
		};
	}

	// El nom va a la capcalera Content-Disposition: nomes lletres, xifres, punt, guio i guio baix.
	// Aixi no hi poden entrar cometes, salts de linia ni res que trenqui la capcalera.
	static String headerFileName(String originalName) {
		String clean = originalName == null ? "" : originalName.replaceAll("[^A-Za-z0-9._-]", "_");
		if (clean.isBlank() || clean.chars().allMatch(c -> c == '.' || c == '_')) {
			return "fitxer";
		}
		return clean.length() > 100 ? clean.substring(clean.length() - 100) : clean;
	}
}
