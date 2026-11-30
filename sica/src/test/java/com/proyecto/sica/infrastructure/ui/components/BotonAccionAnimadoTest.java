package com.proyecto.sica.infrastructure.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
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
        Font fuenteOriginal = ejecutarEnFx(() -> contexto.boton().getFont());

        assertTrue(ejecutarEnFx(contexto.animacion()::iniciar));
        assertFalse(ejecutarEnFx(contexto.animacion()::iniciar));
        Thread.sleep(380);

        ejecutarEnFx(() -> {
            contexto.fila().layout();
            assertEquals(posicionVecino, contexto.vecino().getLayoutX(), 0.01);
            assertTrue(contexto.boton().getGraphic().getStyleClass()
                    .contains("boton-accion-carga"));
            return null;
        });

        ejecutarEnFx(() -> { contexto.animacion().confirmarExito(); return null; });
        Thread.sleep(1050);
        ejecutarEnFx(() -> {
            contexto.fila().applyCss();
            contexto.fila().layout();
            Label etiqueta = buscarMensaje(contexto.boton().getGraphic(), "Registrado");
            assertEquals(fuenteOriginal.getFamily(), etiqueta.getFont().getFamily());
            assertEquals(fuenteOriginal.getSize(), etiqueta.getFont().getSize(), 0.01);
            assertEquals(fuenteOriginal.getStyle(), etiqueta.getFont().getStyle());
            assertTrue(etiqueta.getWidth() >= etiqueta.prefWidth(-1) - 0.5);

            HBox confirmacion = (HBox) contexto.boton().getGraphic();
            assertEquals(5, confirmacion.getSpacing(), 0.01);
            assertEquals(javafx.geometry.Pos.CENTER, confirmacion.getAlignment());
            StackPane cajaCheck = (StackPane) confirmacion.getChildren().get(0);
            SVGPath check = (SVGPath) cajaCheck.getChildren().get(0);
            assertEquals(12, cajaCheck.getPrefWidth(), 0.01);
            assertTrue(check.getBoundsInParent().getWidth() <= 13);
            assertEquals(posicionVecino, contexto.vecino().getLayoutX(), 0.01);
            return null;
        });

        Thread.sleep(2250);
        ejecutarEnFx(() -> {
            assertFalse(contexto.animacion().isActivo());
            assertEquals("Registrar", contexto.boton().getText());
            assertFalse(contexto.boton().isDisabled());
            return null;
        });
    }

    @Test
    void mensajeLargoConservaFuenteCompletaSinInvadirAlVecino() throws Exception {
        Contexto contexto = ejecutarEnFx(() -> crearContexto(
                "Aplicar prohibicion", "Prohibición aplicada"));
        Font fuenteOriginal = ejecutarEnFx(() -> contexto.boton().getFont());
        double posicionVecino = ejecutarEnFx(() -> contexto.vecino().getLayoutX());

        ejecutarEnFx(() -> {
            assertTrue(contexto.animacion().iniciar());
            contexto.animacion().confirmarExito();
            return null;
        });
        Thread.sleep(1350);

        ejecutarEnFx(() -> {
            contexto.fila().applyCss();
            contexto.fila().layout();
            Label etiqueta = buscarMensaje(contexto.boton().getGraphic(), "Prohibición aplicada");
            assertEquals(fuenteOriginal.getSize(), etiqueta.getFont().getSize(), 0.01);
            assertEquals(fuenteOriginal.getFamily(), etiqueta.getFont().getFamily());
            assertEquals(fuenteOriginal.getStyle(), etiqueta.getFont().getStyle());
            assertEquals("Prohibición aplicada", etiqueta.getText());
            assertFalse(etiqueta.getText().contains("..."));
            assertTrue(etiqueta.getWidth() >= etiqueta.prefWidth(-1) - 0.5);
            assertTrue(contexto.boton().getGraphic() instanceof HBox);
            assertEquals(posicionVecino, contexto.vecino().getLayoutX(), 0.01);
            contexto.animacion().detener();
            return null;
        });
    }

    @Test
    void muestraCompletosLosCatorceMensajesSinReducirLaFuente() throws Exception {
        List<String> mensajes = List.of(
                "Registrado", "Cambios guardados", "Limpiado",
                "Registrado", "Cambios guardados", "Limpiado",
                "Usuario creado", "Cambios guardados", "Limpiado", "Estado cambiado",
                "Incidente registrado", "Seguimiento guardado",
                "Prohibición aplicada", "Limpiado");
        List<Contexto> contextos = new ArrayList<>();
        for (String mensaje : mensajes) {
            contextos.add(ejecutarEnFx(() -> crearContexto("Acción", mensaje)));
        }
        ejecutarEnFx(() -> {
            contextos.forEach(contexto -> {
                assertTrue(contexto.animacion().iniciar());
                contexto.animacion().confirmarExito();
            });
            return null;
        });
        Thread.sleep(1350);

        ejecutarEnFx(() -> {
            for (int i = 0; i < contextos.size(); i++) {
                Contexto contexto = contextos.get(i);
                String esperado = mensajes.get(i);
                contexto.fila().applyCss();
                contexto.fila().layout();
                Label etiqueta = buscarMensaje(contexto.boton().getGraphic(), esperado);
                assertEquals(esperado, etiqueta.getText());
                assertFalse(etiqueta.getText().contains("..."));
                assertEquals(contexto.boton().getFont().getFamily(),
                        etiqueta.getFont().getFamily());
                assertEquals(contexto.boton().getFont().getSize(),
                        etiqueta.getFont().getSize(), 0.01);
                assertEquals(contexto.boton().getFont().getStyle(),
                        etiqueta.getFont().getStyle());
                assertTrue(etiqueta.getWidth() >= etiqueta.prefWidth(-1) - 0.5);
                contexto.animacion().detener();
            }
            return null;
        });
    }

    @Test
    void mensajeEntraYSaleConFundidoAntesDeRestaurar() throws Exception {
        Contexto contexto = ejecutarEnFx(() -> crearContexto(
                "Guardar cambios", "Cambios guardados"));
        ejecutarEnFx(() -> {
            contexto.animacion().iniciar();
            contexto.animacion().confirmarExito();
            return null;
        });

        Thread.sleep(1250);
        double opacidadEntrada = ejecutarEnFx(() -> {
            Label etiqueta = buscarMensaje(contexto.boton().getGraphic(), "Cambios guardados");
            return etiqueta == null ? 0 : etiqueta.getOpacity();
        });
        assertTrue(opacidadEntrada > 0 && opacidadEntrada < 1);

        Thread.sleep(450);
        assertEquals(1, ejecutarEnFx(() -> buscarMensaje(
                contexto.boton().getGraphic(), "Cambios guardados").getOpacity()), 0.02);

        Thread.sleep(1350);
        boolean observoFundidoSalida = false;
        for (int intento = 0; intento < 20 && !observoFundidoSalida; intento++) {
            double opacidadSalida = ejecutarEnFx(() -> contexto.boton().getGraphic() instanceof HBox
                    ? contexto.boton().getGraphic().getOpacity() : 0);
            observoFundidoSalida = opacidadSalida > 0 && opacidadSalida < 1;
            if (!observoFundidoSalida) Thread.sleep(25);
        }
        assertTrue(observoFundidoSalida);

        Thread.sleep(500);
        ejecutarEnFx(() -> {
            assertFalse(contexto.animacion().isActivo());
            assertEquals("Guardar cambios", contexto.boton().getText());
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
        return buscarMensaje(nodo, texto) != null;
    }

    private Label buscarMensaje(Node nodo, String texto) {
        if (nodo == null) return null;
        if (nodo instanceof Label etiqueta && texto.equals(etiqueta.getText())) return etiqueta;
        return nodo.lookupAll(".label").stream()
                .filter(Label.class::isInstance).map(Label.class::cast)
                .filter(etiqueta -> texto.equals(etiqueta.getText()))
                .findFirst().orElse(null);
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }

    private record Contexto(BotonAccionAnimado animacion, Button boton,
            Button vecino, HBox fila) { }
}
