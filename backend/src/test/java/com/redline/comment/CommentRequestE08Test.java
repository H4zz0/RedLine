package com.redline.comment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

// Prova T4 de l'amenaca E08: un comentari amb HTML no es pot guardar mai.
// Si la validacio falla, el controlador respon 400 i no es desa res.
class CommentRequestE08Test {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void t4RebutjaUnComentariAmbScript() {
        var errors = validator.validate(new CommentRequest("<script>alert(1)</script>"));
        assertFalse(errors.isEmpty(), "Un comentari amb <script> s'ha de rebutjar");
    }

    @Test
    void rebutjaAltresEtiquetesHtml() {
        var errors = validator.validate(new CommentRequest("<img src=x onerror=alert(1)>"));
        assertFalse(errors.isEmpty(), "Qualsevol etiqueta HTML s'ha de rebutjar");
    }

    @Test
    void acceptaUnComentariNormal() {
        var errors = validator.validate(new CommentRequest("Podeu comencar dilluns a les 9h?"));
        assertTrue(errors.isEmpty(), "Un text normal s'ha d'acceptar");
    }

    @Test
    void rebutjaUnComentariBuit() {
        var errors = validator.validate(new CommentRequest("   "));
        assertFalse(errors.isEmpty(), "Un comentari buit s'ha de rebutjar");
    }
}