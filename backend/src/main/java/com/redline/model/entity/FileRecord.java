package com.redline.model.entity;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "files")
public class FileRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "engagement_id", nullable = false)
	private Engagement engagement;

	@Enumerated(EnumType.STRING)
	@Column(name = "kind", nullable = false, length = 12)
	private FileKind kind;

	// Nom amb que es desa al disc. El genera el servidor, mai l'usuari.
	@Column(name = "internal_name", nullable = false, unique = true, updatable = false)
	private UUID internalName;

	// Nom que tenia el fitxer a l'ordinador de l'usuari. Nomes es metadada, no forma part de cap ruta.
	@Column(name = "original_name", nullable = false, length = 255)
	private String originalName;

	@Column(name = "mime_type", nullable = false, length = 100)
	private String mimeType;

	@Column(name = "size_bytes", nullable = false)
	private long sizeBytes;

	@JdbcTypeCode(SqlTypes.CHAR)
	@Column(name = "sha256", nullable = false, length = 64)
	private String sha256;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "uploaded_by", nullable = false)
	private User uploadedBy;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	protected FileRecord() {
	}

	public FileRecord(Engagement engagement, FileKind kind, UUID internalName, String originalName,
			String mimeType, long sizeBytes, String sha256, User uploadedBy) {
		this.engagement = engagement;
		this.kind = kind;
		this.internalName = internalName;
		this.originalName = originalName;
		this.mimeType = mimeType;
		this.sizeBytes = sizeBytes;
		this.sha256 = sha256;
		this.uploadedBy = uploadedBy;
	}

	@PrePersist
	void onCreate() {
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public Long getId() {
		return id;
	}

	public Engagement getEngagement() {
		return engagement;
	}

	public FileKind getKind() {
		return kind;
	}

	public UUID getInternalName() {
		return internalName;
	}

	public String getOriginalName() {
		return originalName;
	}

	public String getMimeType() {
		return mimeType;
	}

	public long getSizeBytes() {
		return sizeBytes;
	}

	public String getSha256() {
		return sha256;
	}

	public User getUploadedBy() {
		return uploadedBy;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
