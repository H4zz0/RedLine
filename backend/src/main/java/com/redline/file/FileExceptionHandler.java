package com.redline.file;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import com.redline.error.ApiError;
import com.redline.model.storage.FileRejectedException;
import com.redline.model.storage.FileRejectedException.Reason;

/**
 * Errors propis de la pujada de fitxers, amb el format del contracte i un 400.
 * Va abans del GlobalExceptionHandler perque aquest tractaria aquests errors com a error intern.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FileExceptionHandler {

	// El missatge de FileRejectedException ja es segur: no porta rutes ni noms interns.
	@ExceptionHandler(FileRejectedException.class)
	public ResponseEntity<ApiError> rejected(FileRejectedException ex) {
		return badRequest(ex.getReason().message());
	}

	// El limit de Spring (spring.servlet.multipart.*) talla abans d'arribar al servei.
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiError> tooLarge(MaxUploadSizeExceededException ex) {
		return badRequest(Reason.TOO_LARGE.message());
	}

	private static ResponseEntity<ApiError> badRequest(String message) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(new ApiError(HttpStatus.BAD_REQUEST.value(), "BAD_REQUEST", message));
	}
}
