package com.redline.model.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "engagements")
public class Engagement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id")
	private Long id;

	// Organitzacio client propietaria de l'encarrec (base de la comprovacio E04).
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "client_org_id", nullable = false)
	private Organization clientOrg;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "created_by", nullable = false)
	private User createdBy;

	@Column(name = "audit_type", nullable = false, length = 60)
	private String auditType;

	@Column(name = "systems", nullable = false, length = 500)
	private String systems;

	@Column(name = "start_date")
	private LocalDate startDate;

	@Column(name = "end_date")
	private LocalDate endDate;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 20)
	private EngagementStatus status = EngagementStatus.SOLICITAT;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	// Auditors assignats (taula engagement_auditors). Nomes l'ADMIN els assigna (E06).
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(
			name = "engagement_auditors",
			joinColumns = @JoinColumn(name = "engagement_id"),
			inverseJoinColumns = @JoinColumn(name = "auditor_id"))
	private Set<User> auditors = new HashSet<>();

	protected Engagement() {
	}

	public Engagement(Organization clientOrg, User createdBy, String auditType, String systems,
			LocalDate startDate, LocalDate endDate) {
		this.clientOrg = clientOrg;
		this.createdBy = createdBy;
		this.auditType = auditType;
		this.systems = systems;
		this.startDate = startDate;
		this.endDate = endDate;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		if (createdAt == null) {
			createdAt = now;
		}
		updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		updatedAt = Instant.now();
	}

	public Long getId() {
		return id;
	}

	public Organization getClientOrg() {
		return clientOrg;
	}

	public void setClientOrg(Organization clientOrg) {
		this.clientOrg = clientOrg;
	}

	public User getCreatedBy() {
		return createdBy;
	}

	public void setCreatedBy(User createdBy) {
		this.createdBy = createdBy;
	}

	public String getAuditType() {
		return auditType;
	}

	public void setAuditType(String auditType) {
		this.auditType = auditType;
	}

	public String getSystems() {
		return systems;
	}

	public void setSystems(String systems) {
		this.systems = systems;
	}

	public LocalDate getStartDate() {
		return startDate;
	}

	public void setStartDate(LocalDate startDate) {
		this.startDate = startDate;
	}

	public LocalDate getEndDate() {
		return endDate;
	}

	public void setEndDate(LocalDate endDate) {
		this.endDate = endDate;
	}

	public EngagementStatus getStatus() {
		return status;
	}

	public void setStatus(EngagementStatus status) {
		this.status = status;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public Set<User> getAuditors() {
		return auditors;
	}

	public void addAuditor(User auditor) {
		auditors.add(auditor);
	}

	public void removeAuditor(User auditor) {
		auditors.remove(auditor);
	}
}
