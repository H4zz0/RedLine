package com.redline.error;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.redline.access.EngagementAccessDeniedException;
import com.redline.model.audit.AuditResult;
import com.redline.model.audit.AuditService;
import com.redline.security.AuditActor;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Tots els errors surten amb el mateix format i missatges genèrics.
 * El detall real (pila, SQL...) nomes va al log del servidor, mai al client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final AuditService audit;

    public GlobalExceptionHandler(AuditService audit) {
        this.audit = audit;
    }

    // Mateix missatge si el correu no existeix i si la contrasenya es erronia (evita enumerar comptes).
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> credencials(AuthenticationException ex) {
        return resposta(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Credencials incorrectes");
    }

    // Els 403 que surten dels controladors (per exemple un @PreAuthorize) tambe queden al registre.
    // Si el 403 es d'un encarrec concret, en guardem l'id (E7) per poder veure quins encarrecs s'intenten obrir.
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> sensepermis(AccessDeniedException ex, HttpServletRequest request) {
        Long engagementId = ex instanceof EngagementAccessDeniedException denied ? denied.getEngagementId() : null;
        audit.log("ACCESS_DENIED", AuditResult.DENIED, AuditActor.currentUserId(), engagementId, null,
                request.getMethod() + " " + request.getRequestURI());
        return resposta(HttpStatus.FORBIDDEN, "FORBIDDEN", "No tens permís");
    }

    // Tambe un id de l'URL que no es un numero (/api/engagements/abc): es culpa de la peticio, no un error intern.
    @ExceptionHandler({ MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class })
    public ResponseEntity<ApiError> dadesNoValides(Exception ex) {
        return resposta(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Dades no vàlides");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> altres(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            int status = errorResponse.getStatusCode().value();
            if (status == 404) {
                return resposta(HttpStatus.NOT_FOUND, "NOT_FOUND", "No existeix");
            }
            if (status >= 400 && status < 500) {
                return resposta(HttpStatus.valueOf(status), "BAD_REQUEST", "Petició no vàlida");
            }
        }
        log.error("Error intern no controlat", ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Error intern");
    }

    private ResponseEntity<ApiError> resposta(HttpStatus status, String error, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), error, message));
    }
}
