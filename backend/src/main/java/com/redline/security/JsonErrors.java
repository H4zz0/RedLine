package com.redline.security;

import java.io.IOException;

import jakarta.servlet.http.HttpServletResponse;

/** Escriu errors amb el format del contracte des dels filtres de seguretat (abans d'arribar a cap controlador). */
final class JsonErrors {

    private JsonErrors() {
    }

    // Els missatges son constants nostres, sense cometes ni dades de l'usuari: es poden escriure tal qual.
    static void write(HttpServletResponse response, int status, String error, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"status\":" + status + ",\"error\":\"" + error + "\",\"message\":\"" + message + "\"}");
    }
}
