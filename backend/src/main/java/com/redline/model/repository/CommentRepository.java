package com.redline.model.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.redline.model.entity.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

	// Comentaris d'un encarrec en ordre cronologic (conversa).
	// Qui crida aixo ja ha comprovat que l'usuari pot veure l'encarrec.
	List<Comment> findByEngagementIdOrderByCreatedAtAsc(Long engagementId);
}
