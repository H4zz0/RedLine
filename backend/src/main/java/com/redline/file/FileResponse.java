package com.redline.file;

import java.time.Instant;

import com.redline.model.entity.FileRecord;

// Nomes les metadades del contracte: mai la ruta interna, el nom UUID ni el hash.
public record FileResponse(
		Long id,
		String kind,
		String originalName,
		String mimeType,
		long sizeBytes,
		Instant createdAt) {

	public static FileResponse from(FileRecord f) {
		return new FileResponse(
				f.getId(),
				f.getKind().name(),
				f.getOriginalName(),
				f.getMimeType(),
				f.getSizeBytes(),
				f.getCreatedAt());
	}
}
