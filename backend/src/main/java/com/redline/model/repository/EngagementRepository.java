package com.redline.model.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.redline.model.entity.Engagement;

public interface EngagementRepository extends JpaRepository<Engagement, Long> {

	// Encarrecs d'una organitzacio client (perfil CLIENT).
	List<Engagement> findByClientOrgId(Long clientOrgId);

	// Encarrecs on l'auditor esta assignat (perfil AUDITOR). Consulta parametritzada, sense concatenar text.
	@Query("select e from Engagement e join e.auditors a where a.id = :auditorId")
	List<Engagement> findAssignedTo(@Param("auditorId") Long auditorId);
}
