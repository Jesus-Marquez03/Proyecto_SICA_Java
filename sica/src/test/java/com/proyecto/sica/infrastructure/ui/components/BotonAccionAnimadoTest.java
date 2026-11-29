package com.proyecto.sica.infrastructure.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica el ciclo visual sin sustituir el resultado real de la operacion. */
class BotonAccionAnimadoTest {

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
    void conservaEspacioEsperaResultadoYRestauraTexto() throws Exception {
        Contexto contexto = ejecutarEnFx(() -> crearContexto("Registrar", "Registrado"));
        double posicionVecino = ejecutarEnFx(() -> contexto.vecino().getLayoutX());

        assertTrue(ejecutarEnFx(contexto.animacion()::iniciar));
        assertFalse(ejecutarEnFx(contexto.animacion()::iniciar));
        Thread.sleep(300);

        ejecutarEnFx(() -> {
            contexto.fila().layout();
            assertEquals(posicionVecino, contexto.vecino().getLayoutX(), 0.01);
            assertTrue(contexto.boton().getGraphic().getStyleClass()
                    .contains("boton-accion-carga"));
            return null;
        });

        ejecutarEnFx(() -> { contexto.animacion().confirmarExito(); return null; });
        Thread.sleep(760);
        ejecutarEnFx(() -> {
            assertTrue(contieneTexto(contexto.boton().getGraphic(), "Registrado"));
            return null;
        });

        Thread.sleep(1550);
        ejecutarEnFx(() -> {
            assertFalse(contexto.animacion().isActivo());
            assertEquals("Registrar", contexto.boton().getText());
            assertFalse(contexto.boton().isDisabled());
            return null;
        });
    }

    @Test
    void errorRestauraSinMostrarMensajeExitoso() throws Exception {
        Contexto contexto = ejecutarEnFx(() -> crearContexto("Guardar cambios", "Cambios guardados"));
        ejecutarEnFx(() -> {
            assertTrue(contexto.animacion().iniciar());
            contexto.animacion().cancelar();
            assertFalse(contexto.animacion().isActivo());
            assertEquals("Guardar cambios", contexto.boton().getText());
            assertFalse(contieneTexto(contexto.boton().getGraphic(), "Cambios guardados"));
            return null;
        });
    }

    @Test
    void respetaBotonDeshabilitadoPorPermisos() throws Exception {
        Contexto contexto = ejecutarEnFx(() -> crearContexto("Registrar", "Registrado"));
        ejecutarEnFx(() -> {
            contexto.boton().setDisable(true);
            assertFalse(contexto.animacion().iniciar());
            assertEquals("Registrar", contexto.boton().getText());
            assertTrue(contexto.boton().isDisabled());
            return null;
        });
    }

    private Contexto crearContexto(String texto, String mensaje) {
        Button boton = new Button(texto);
        boton.getStyleClass().add("boton-principal");
        BotonAccionAnimado animacion = new BotonAccionAnimado(boton, mensaje);
        Button vecino = new Button("Vecino");
        HBox fila = new HBox(10, animacion.getContenedor(), vecino);
        Scene escena = new Scene(fila, 420, 100);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        fila.applyCss();
        fila.layout();
        return new Contexto(animacion, boton, vecino, fila);
    }

    private boolean contieneTexto(Node nodo, String texto) {
        if (nodo == null) return false;
        if (nodo instanceof Label etiqueta && texto.equals(etiqueta.getText())) return true;
        return nodo.lookupAll(".label").stream()
                .filter(Label.class::isInstance).map(Label.class::cast)
                .anyMatch(etiqueta -> texto.equals(etiqueta.getText()));
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }

    private record Contexto(BotonAccionAnimado animacion, Button boton,
            Button vecino, HBox fila) { }
}
