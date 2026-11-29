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
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica que el formulario de empresas mantenga legibles sus tres acciones. */
class DistribucionEmpresaViewTest {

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
    void conservaTablaYBotonesLegiblesEnResolucionesObjetivo() throws Exception {
        ejecutarEnFx(() -> {
            // Anchos utiles aproximados tras descontar el menu lateral de cada ventana.
            for (double ancho : List.of(1660.0, 1340.0, 1106.0)) {
                EmpresaView vista = new EmpresaView();
                Parent root = vista.getRoot();
                Scene escena = new Scene(root, ancho, 760);
                escena.getStylesheets().add(getClass()
                        .getResource("/styles/sica.css").toExternalForm());
                root.applyCss();
                ((Region) root).resize(ancho, 760);
                root.layout();

                VBox tarjeta = (VBox) root.lookup("#empresas-tarjeta-formulario");
                TableView<?> tabla = (TableView<?>) root.lookup("#empresas-tabla");
                HBox acciones = (HBox) root.lookup("#empresas-acciones");
                List<Button> botones = botones(acciones);

                assertTrue(tarjeta.getWidth() >= 390);
                assertTrue(tabla.getWidth() >= 620);
                assertEquals(5, tabla.getColumns().size());
                assertEquals(List.of("Registrar", "Guardar cambios", "Limpiar"),
                        botones.stream().map(Button::getText).toList());
                assertTrue(botones.stream().allMatch(
                        boton -> boton.getWidth() >= boton.prefWidth(-1)));
                assertTrue(acciones.getChildren().stream().mapToDouble(javafx.scene.Node::getLayoutY)
                        .distinct().count() == 1);
                assertTrue(acciones.getWidth() >= acciones.prefWidth(-1));
            }
            return null;
        });
    }

    private List<Button> botones(HBox acciones) {
        return acciones.getChildren().stream().map(nodo -> {
            if (nodo instanceof Button boton) return boton;
            return nodo instanceof Parent padre ? (Button) padre.lookup(".button") : null;
        }).filter(java.util.Objects::nonNull).toList();
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
