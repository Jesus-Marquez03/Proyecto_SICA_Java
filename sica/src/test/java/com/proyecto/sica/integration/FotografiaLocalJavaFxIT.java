package com.proyecto.sica.integration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.TipoPersona;
import com.proyecto.sica.infrastructure.ui.PersonaView;
import com.proyecto.sica.infrastructure.ui.components.RecursoFotografiaPersona;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica sin red la decodificacion y visualizacion de las fotos demo locales. */
class FotografiaLocalJavaFxIT {
    private static final String PREFIJO = "classpath:/images/personas-demo/";
    private static final List<String> REFERENCIAS = List.of(
            PREFIJO + "andrea-trabajadora.jpg",
            PREFIJO + "bruno-restringido.jpg",
            PREFIJO + "carla-invitada.jpg",
            PREFIJO + "valentina-rojas.jpg",
            PREFIJO + "mateo-cardenas.jpg",
            PREFIJO + "laura-mendoza.jpg",
            PREFIJO + "nicolas-torres.jpg",
            PREFIJO + "camila-herrera.jpg",
            PREFIJO + "diego-ramirez.jpg",
            PREFIJO + "mariana-lopez.jpg",
            PREFIJO + "andres-vargas.jpg",
            PREFIJO + "sofia-castillo.jpg");

    @BeforeAll
    static void iniciarJavaFx() throws InterruptedException {
        CountDownLatch inicio = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                inicio.countDown();
            });
            inicio.await();
        } catch (IllegalStateException yaIniciado) {
            Platform.setImplicitExit(false);
        }
    }

    @Test
    void cargaYDecodificaLasDoceFotosSinInternet() {
        for (String referencia : REFERENCIAS) {
            Image imagen = new Image(RecursoFotografiaPersona.resolver(referencia),
                    320, 320, true, true, false);
            assertFalse(imagen.isError(), referencia);
            assertTrue(imagen.getWidth() > 0 && imagen.getHeight() > 0, referencia);
        }
    }

    @Test
    void verFotoCargaLasDocePersonasDentroDePersonaView() throws Exception {
        for (int indice = 0; indice < REFERENCIAS.size(); indice++) {
            int posicion = indice;
            ImageView vistaPrevia = ejecutarEnFx(() -> {
                PersonaView vista = new PersonaView();
                Parent root = vista.getRoot();
                Scene escena = new Scene(root, 1600, 900);
                escena.getStylesheets().add(getClass().getResource(
                        "/styles/sica.css").toExternalForm());
                Persona persona = new Persona((long) posicion + 1, null,
                        new EstadoAcceso(5, "ACTIVO", "Activo", null),
                        "CC", "DEMO-" + posicion, "Persona", "Demo", null, null,
                        TipoPersona.VISITANTE, true, REFERENCIAS.get(posicion));
                vista.mostrarPersonas(List.of(persona));
                vista.seleccionar(persona);
                root.applyCss();
                root.layout();
                ((Button) root.lookup("#persona-ver-foto")).fire();
                return (ImageView) root.lookup("#persona-foto-preview .image-view");
            });

            assertNotNull(vistaPrevia);
            CountDownLatch mostrada = new CountDownLatch(1);
            vistaPrevia.imageProperty().addListener((observable, anterior, imagen) -> {
                if (imagen != null) mostrada.countDown();
            });
            if (vistaPrevia.getImage() != null) mostrada.countDown();
            assertTrue(mostrada.await(5, TimeUnit.SECONDS), REFERENCIAS.get(indice));
            assertTrue(vistaPrevia.getImage().getWidth() > 0, REFERENCIAS.get(indice));
        }
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
