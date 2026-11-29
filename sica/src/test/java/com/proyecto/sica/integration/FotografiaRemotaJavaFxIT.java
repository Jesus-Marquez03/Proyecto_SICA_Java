package com.proyecto.sica.integration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.TipoPersona;
import com.proyecto.sica.infrastructure.ui.PersonaView;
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

/** Verifica que JavaFX pueda decodificar las fotos remotas demo. */
class FotografiaRemotaJavaFxIT {
    private static final List<String> URLS_DEMO = List.of(
            "https://randomuser.me/api/portraits/women/2.jpg",
            "https://randomuser.me/api/portraits/men/2.jpg",
            "https://randomuser.me/api/portraits/women/3.jpg",
            "https://randomuser.me/api/portraits/women/4.jpg",
            "https://randomuser.me/api/portraits/men/3.jpg",
            "https://randomuser.me/api/portraits/women/5.jpg",
            "https://randomuser.me/api/portraits/men/4.jpg",
            "https://randomuser.me/api/portraits/women/6.jpg",
            "https://randomuser.me/api/portraits/men/5.jpg",
            "https://randomuser.me/api/portraits/women/7.jpg",
            "https://randomuser.me/api/portraits/men/6.jpg",
            "https://randomuser.me/api/portraits/women/10.jpg");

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
    void cargaYDecodificaLasDoceFotosDemo() throws Exception {
        for (String url : URLS_DEMO) {
            Image imagen = new Image(url, 320, 190, true, true, true);
            CountDownLatch finalizada = new CountDownLatch(1);
            imagen.progressProperty().addListener((observable, anterior, progreso) -> {
                if (progreso.doubleValue() >= 1) finalizada.countDown();
            });
            imagen.errorProperty().addListener((observable, anterior, error) -> {
                if (error) finalizada.countDown();
            });
            if (imagen.getProgress() >= 1 || imagen.isError()) finalizada.countDown();

            assertTrue(finalizada.await(15, TimeUnit.SECONDS),
                    "JavaFX no termino la carga de " + url);
            assertFalse(imagen.isError(), "JavaFX no pudo decodificar " + url);
            assertTrue(imagen.getWidth() > 0 && imagen.getHeight() > 0,
                    "La imagen cargada no tiene dimensiones validas");
        }
    }

    @Test
    void verFotoCargaLasDocePersonasDentroDePersonaView() throws Exception {
        for (int indice = 0; indice < URLS_DEMO.size(); indice++) {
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
                        TipoPersona.VISITANTE, true, URLS_DEMO.get(posicion));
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
            assertTrue(mostrada.await(15, TimeUnit.SECONDS), URLS_DEMO.get(indice));
            assertTrue(vistaPrevia.getImage().getWidth() > 0, URLS_DEMO.get(indice));
        }
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
