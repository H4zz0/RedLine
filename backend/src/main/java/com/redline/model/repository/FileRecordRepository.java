package com.redline.model.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.redline.model.entity.FileRecord;

public interface FileRecordRepository extends JpaRepository<FileRecord, Long> {

	// Fitxers d'un encarrec, del mes nou al mes antic.
	// Qui crida aixo ja ha comprovat que l'usuari pot veure l'encarrec.
	List<FileRecord> findByEngagementIdOrderByCreatedAtDesc(Long engagementId);

	// Bytes que ocupen tots els fitxers dels encarrecs d'una organitzacio (per a la quota).
	@Query("select coalesce(sum(f.sizeBytes), 0L) from FileRecord f where f.engagement.clientOrg.id = :orgId")
	long sumSizeByOrganizationId(@Param("orgId") Long orgId);
}
