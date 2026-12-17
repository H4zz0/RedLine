package com.redline.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Amenaca E08: el text no pot contenir < ni >, aixi mai es pot guardar HTML.
// Si no es compleix alguna regla, el GlobalExceptionHandler respon 400 "Dades no valides".
public record CommentRequest(
        @NotBlank @Size(max = 2000) @Pattern(regexp = "[^<>]*") String body) {
}