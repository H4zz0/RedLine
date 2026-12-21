package com.redline.file;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.redline.model.entity.FileKind;
import com.redline.security.AppUserDetails;

@RestController
@RequestMapping("/api")
public class FileController {

	private final FileService service;

	public FileController(FileService service) {
		this.service = service;
	}

	@PostMapping(path = "/engagements/{engagementId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public FileResponse upload(@PathVariable Long engagementId, @RequestParam("file") MultipartFile file,
			@RequestParam("kind") FileKind kind, @AuthenticationPrincipal AppUserDetails user) throws IOException {
		return service.upload(engagementId, kind, file.getOriginalFilename(), file.getBytes(), user.account());
	}

	@GetMapping("/engagements/{engagementId}/files")
	public List<FileResponse> list(@PathVariable Long engagementId, @AuthenticationPrincipal AppUserDetails user) {
		return service.listFor(engagementId, user.account());
	}

	// Sempre com a descarrega i amb nosniff: el navegador no l'obre ni endevina el tipus pel contingut.
	@GetMapping("/files/{fileId}")
	public ResponseEntity<byte[]> download(@PathVariable Long fileId, @AuthenticationPrincipal AppUserDetails user) {
		DownloadedFile file = service.download(fileId, user.account());
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(file.mimeType()))
				.contentLength(file.content().length)
				.header(HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.attachment().filename(file.fileName()).build().toString())
				.header("X-Content-Type-Options", "nosniff")
				.body(file.content());
	}
}
