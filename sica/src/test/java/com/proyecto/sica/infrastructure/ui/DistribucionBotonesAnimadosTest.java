package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Comprueba el espacio reservado para las confirmaciones en los anchos objetivo. */
class DistribucionBotonesAnimadosTest {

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
    void personasConservaSeisColumnasYConfirmacionesCompletas() throws Exception {
        for (double ancho : List.of(1100.0, 1334.0, 1654.0)) {
            ejecutarEnFx(() -> {
                PersonaView vista = new PersonaView();
                montar(vista.getRoot(), ancho, 760);
                Region tarjeta = (Region) vista.getRoot()
                        .lookup("#personas-tarjeta-formulario");
                TableView<?> tabla = (TableView<?>) vista.getRoot().lookup(".table-view");
                assertTrue(tarjeta.getWidth() >= 410);
                assertEquals(6, tabla.getColumns().size());
                verificarAcciones(vista.getRoot(), "#personas-acciones",
                        List.of("Registrado", "Cambios guardados", "Limpiado"));
                return null;
            });
        }
    }

    @Test
    void usuariosEIncidentesReservanMensajesSinCambiarSuDistribucion() throws Exception {
        for (double ancho : List.of(1100.0, 1334.0, 1654.0)) {
            ejecutarEnFx(() -> {
                UsuariosView usuarios = new UsuariosView();
                montar(usuarios.getRoot(), ancho, 760);
                verificarAcciones(usuarios.getRoot(), "#usuarios-botones-accion",
                        List.of("Usuario creado", "Cambios guardados", "Limpiado",
                                "Estado cambiado"));

                IncidentesView incidentes = new IncidentesView();
                montar(incidentes.getRoot(), ancho, 760);
                verificarAcciones(incidentes.getRoot(), "#incidentes-acciones",
                        List.of("Incidente registrado", "Seguimiento guardado",
                                "Prohibición aplicada", "Limpiado"));
                return null;
            });
        }
    }

    private void verificarAcciones(Parent root, String selector, List<String> mensajes) {
        HBox acciones = (HBox) root.lookup(selector);
        assertEquals(mensajes.size(), acciones.getChildren().size());
        for (int i = 0; i < mensajes.size(); i++) {
            String mensaje = mensajes.get(i);
            StackPane contenedor = (StackPane) acciones.getChildren().get(i);
            Button boton = (Button) contenedor.lookup(".button");
            Text medicion = new Text(mensaje);
            medicion.setFont(boton.getFont());
            double requerido = medicion.getLayoutBounds().getWidth() + 12 + 5 + 24;
            assertTrue(contenedor.getWidth() >= requerido - 1,
                    () -> mensaje + " no tiene ancho reservado suficiente");
            assertEquals(mensaje,
                    boton.getProperties().get("sica.animacion.mensaje"));
            if (i > 0) {
                Region anterior = (Region) acciones.getChildren().get(i - 1);
                assertTrue(contenedor.getLayoutX()
                        >= anterior.getLayoutX() + anterior.getWidth());
            }
        }
    }

    private void montar(Parent root, double ancho, double alto) {
        Scene escena = new Scene(root, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        root.applyCss();
        ((Region) root).resize(ancho, alto);
        root.layout();
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
