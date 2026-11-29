package com.proyecto.sica.infrastructure.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RecursoFotografiaPersonaTest {

    @Test
    void conservaUnaUrlHttpsExterna() {
        String url = "https://ejemplo.com/fotografias/persona.jpg";
        assertEquals(url, RecursoFotografiaPersona.resolver(url));
    }

    @Test
    void resuelveUnRecursoAcademicoEmpaquetado() {
        String resuelta = RecursoFotografiaPersona.resolver(
                "classpath:/images/personas-demo/andrea-trabajadora.jpg");
        assertTrue(resuelta.startsWith("file:") || resuelta.startsWith("jar:"));
    }

    @Test
    void rechazaRutasInternasArbitrarias() {
        assertThrows(IllegalArgumentException.class, () ->
                RecursoFotografiaPersona.resolver("classpath:/images/personas-demo/../login.png"));
        assertThrows(IllegalArgumentException.class, () ->
                RecursoFotografiaPersona.resolver("classpath:/application.properties"));
    }

    @Test
    void informaCuandoElRecursoControladoNoExiste() {
        assertThrows(IllegalArgumentException.class, () ->
                RecursoFotografiaPersona.resolver(
                        "classpath:/images/personas-demo/persona-inexistente.jpg"));
    }
}
