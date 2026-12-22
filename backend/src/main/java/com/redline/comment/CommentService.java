package com.redline.comment;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.redline.access.EngagementAccess;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.model.entity.Comment;
import com.redline.model.entity.Engagement;
import com.redline.model.entity.User;
import com.redline.model.repository.CommentRepository;
import com.redline.model.repository.UserRepository;
import com.redline.user.UserAccount;

@Service
public class CommentService {

    private final CommentRepository comments;
    private final UserRepository users;
    private final EngagementAccess access;
    private final AuditService audit;

    public CommentService(CommentRepository comments, UserRepository users, EngagementAccess access,
            AuditService audit) {
        this.comments = comments;
        this.users = users;
        this.access = access;
        this.audit = audit;
    }

    // Client de l'encarrec, auditor assignat o admin. Si no: 403.
    @Transactional(readOnly = true)
    public List<CommentResponse> listFor(Long engagementId, UserAccount user) {
        access.loadIfAllowed(engagementId, user);
        return comments.findByEngagementIdOrderByCreatedAtAsc(engagementId).stream()
                .map(CommentResponse::from)
                .toList();
    }

    // Qualsevol que pugui veure l'encarrec hi pot comentar.
    @Transactional
    public CommentResponse create(Long engagementId, CommentRequest request, UserAccount user) {
        Engagement engagement = access.loadIfAllowed(engagementId, user);
        User author = users.findById(user.id())
                .orElseThrow(() -> new AccessDeniedException("Usuari desconegut"));
        Comment saved = comments.save(new Comment(engagement, author, request.body().trim()));
        // E6: nomes els ids, mai el text del comentari.
        audit.log("COMMENT_CREATE", AuditResult.OK, user.id(), engagementId, saved.getId(), null);
        return CommentResponse.from(saved);
    }
}