package com.redline.error;

/** Format d'error del contracte: { "status": 403, "error": "FORBIDDEN", "message": "..." } */
public record ApiError(int status, String error, String message) {
}
