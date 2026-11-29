package com.proyecto.sica.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Verifica que las fotos demo sean reproducibles, seguras e idempotentes. */
class FotografiasDemoSqlTest {
    private static final List<String> URLS = List.of(
            "https://randomuser.me/api/portraits/women/2.jpg",
            "https://randomuser.me/api/portraits/men/2.jpg",
            "https://randomuser.me/api/portraits/women/3.jpg");
    private static final List<String> RESERVADAS = List.of(
            "women/8.jpg", "women/12.jpg", "women/21.jpg", "women/24.jpg",
            "women/35.jpg", "women/38.jpg", "women/44.jpg", "women/52.jpg",
            "women/65.jpg", "women/75.jpg", "men/1.jpg", "men/9.jpg",
            "men/17.jpg", "men/22.jpg", "men/30.jpg", "men/40.jpg",
            "men/53.jpg", "men/61.jpg", "men/69.jpg", "men/75.jpg");

    @Test
    void datosInicialesYMigracionContienenLasTresAsignaciones() throws Exception {
        String datos = leer("data.sql");
        String migracion = leer("migrations/007_fotografias_personas_demo.sql");
        for (String url : URLS) {
            assertTrue(datos.contains(url));
            assertTrue(migracion.contains(url));
        }
        assertTrue(migracion.contains("foto_url IS NULL OR TRIM(foto_url) = ''"));
        assertTrue(migracion.contains("10000001"));
        assertTrue(migracion.contains("10000002"));
        assertTrue(migracion.contains("20000001"));
    }

    @Test
    void noUsaNingunaDireccionReservada() throws Exception {
        String contenido = leer("data.sql") + leer(
                "migrations/007_fotografias_personas_demo.sql");
        for (String reservada : RESERVADAS) {
            assertFalse(contenido.contains("/portraits/" + reservada), reservada);
        }
    }

    private String leer(String archivo) throws Exception {
        return Files.readString(Path.of("..", "database", archivo));
    }
}
