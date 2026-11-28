package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.Region;
import javafx.util.Pair;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Comprueba que las tablas y tarjetas aprovechen el ancho disponible. */
class DistribucionReportesUsuariosTest {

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
    void reportesDistribuyeColumnasSegunSuContenido() throws Exception {
        ejecutarEnFx(() -> {
            ReportesView vista = new ReportesView();
            montar(vista.getRoot(), 1100, 900);
            TabPane pestanas = (TabPane) vista.getRoot().lookup(".tab-pane");

            TableView<?> personas = (TableView<?>) pestanas.getTabs().get(0).getContent();
            assertEquals(List.of("Solicitud", "Persona", "Documento", "Empresa", "Ingreso"),
                    personas.getColumns().stream().map(TableColumn::getText).toList());
            verificarEnlaces(personas, 5);
            assertTrue(personas.getColumns().get(0).getPrefWidth()
                    > personas.getColumns().get(4).getPrefWidth());
            assertTrue(personas.getColumns().get(3).getPrefWidth()
                    > personas.getColumns().get(2).getPrefWidth());

            TableView<?> estados = (TableView<?>) pestanas.getTabs().get(1).getContent();
            verificarCategorias(estados);
            TableView<?> gravedad = (TableView<?>) pestanas.getTabs().get(2).getContent();
            verificarCategorias(gravedad);
            assertFalse(pestanas.getTabs().get(3).getContent() instanceof TableView<?>);
            return null;
        });
    }

    @Test
    void usuariosMantieneProporcionColumnasYSubtitulosEnTresAnchos() throws Exception {
        for (Pair<Double, Double> tamano : List.of(
                new Pair<>(1100.0, 700.0),
                new Pair<>(1334.0, 832.0),
                new Pair<>(1654.0, 1012.0))) {
            ejecutarEnFx(() -> {
                UsuariosView vista = new UsuariosView();
                montar(vista.getRoot(), tamano.getKey(), tamano.getValue());
                Region listado = (Region) vista.getRoot().lookup("#usuarios-tarjeta-listado");
                Region formulario = (Region) vista.getRoot().lookup("#usuarios-tarjeta-formulario");
                double proporcion = listado.getWidth() / (listado.getWidth() + formulario.getWidth());
                assertEquals(0.44, proporcion, 0.025);

                TableView<?> tabla = (TableView<?>) vista.getRoot().lookup("#usuarios-tabla");
                assertEquals(List.of("ID", "Usuario", "Nombre", "Correo", "Rol", "Estado"),
                        tabla.getColumns().stream().map(TableColumn::getText).toList());
                verificarEnlaces(tabla, 6);
                double anchoColumnas = tabla.getColumns().stream()
                        .mapToDouble(TableColumn::getWidth).sum();
                assertTrue(anchoColumnas <= tabla.getWidth() + 1);

                List<String> subtitulos = vista.getRoot().lookupAll(".subtitulo-formulario").stream()
                        .filter(Label.class::isInstance).map(Label.class::cast)
                        .map(Label::getText).toList();
                assertEquals(List.of("IDENTIFICACI\u00D3N DEL USUARIO", "INFORMACI\u00D3N PERSONAL",
                        "DATOS DE ACCESO", "ROL Y EMPRESA", "PERMISOS CONSULTABLES"), subtitulos);
                for (javafx.scene.Node nodo : vista.getRoot().lookupAll(".subtitulo-formulario")) {
                    Label subtitulo = (Label) nodo;
                    assertFalse(subtitulo.getBorder().getStrokes().isEmpty());
                }
                return null;
            });
        }
    }

    private void verificarCategorias(TableView<?> tabla) {
        assertEquals(List.of("Categoria", "Cantidad"),
                tabla.getColumns().stream().map(TableColumn::getText).toList());
        verificarEnlaces(tabla, 2);
        assertTrue(tabla.getColumns().get(0).getPrefWidth()
                > tabla.getColumns().get(1).getPrefWidth() * 4);
    }

    private void verificarEnlaces(TableView<?> tabla, int cantidad) {
        assertEquals(cantidad, tabla.getColumns().size());
        assertTrue(tabla.getColumns().stream()
                .allMatch(columna -> columna.prefWidthProperty().isBound()));
    }

    private void montar(Parent root, double ancho, double alto) {
        Scene escena = new Scene(root, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        root.applyCss();
        root.layout();
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
