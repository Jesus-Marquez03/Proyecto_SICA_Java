package com.proyecto.sica.infrastructure.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica geometria, secuencia y limpieza de la transicion de acceso. */
class TransicionAccesoSicaTest {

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
    void puntosSeCruzanYCulminanEnSuPosicionInicial() throws Exception {
        ejecutarEnFx(() -> {
            TransicionAccesoSica transicion = new TransicionAccesoSica();
            Timeline movimiento = transicion.crearMovimientoPuntos();
            movimiento.play();
            movimiento.pause();
            movimiento.jumpTo(Duration.millis(760));
            assertTrue(transicion.getPuntos().get(0).getTranslateX() > 0);
            assertTrue(transicion.getPuntos().get(3).getTranslateX() < 0);
            movimiento.jumpTo(Duration.millis(TransicionAccesoSica.DURACION_PUNTOS_MS));
            assertEquals(List.of(-90.0, -30.0, 30.0, 90.0),
                    transicion.getPuntos().stream().map(punto ->
                            punto.getTranslateX()).toList());
            movimiento.stop();
            return null;
        });
    }

    @Test
    void circuloCubreLasTresResolucionesObjetivo() throws Exception {
        ejecutarEnFx(() -> {
            TransicionAccesoSica transicion = new TransicionAccesoSica();
            for (double[] dimension : List.of(new double[] {1920, 1080},
                    new double[] {1600, 900}, new double[] {1366, 768})) {
                double radio = transicion.calcularRadioCobertura(dimension[0], dimension[1]);
                assertTrue(radio > Math.hypot(dimension[0] / 2, dimension[1] / 2));
            }
            return null;
        });
    }

    @Test
    void ejecutaCoberturaAntesDelReveladoYLimpiaLaCapa() throws Exception {
        CountDownLatch finalizada = new CountDownLatch(1);
        List<String> orden = new ArrayList<>();
        ejecutarEnFx(() -> {
            TransicionAccesoSica transicion = new TransicionAccesoSica(0.02);
            StackPane root = new StackPane(transicion);
            new Scene(root, 1366, 768);
            root.applyCss();
            root.resize(1366, 768);
            root.layout();
            transicion.reproducir(() -> orden.add("cubierto"), () -> {
                orden.add("revelado");
                finalizada.countDown();
            }, error -> finalizada.countDown());
            return null;
        });
        assertTrue(finalizada.await(2, TimeUnit.SECONDS));
        assertEquals(List.of("cubierto", "revelado"), orden);
        ejecutarEnFx(() -> {
            TransicionAccesoSica transicion = new TransicionAccesoSica(0.02);
            transicion.detener();
            assertFalse(transicion.isVisible());
            assertFalse(transicion.estaActiva());
            return null;
        });
    }

    @Test
    void unaNuevaEjecucionSustituyeLaAnteriorSinDuplicarCallbacks() throws Exception {
        CountDownLatch finalizada = new CountDownLatch(1);
        List<String> eventos = new ArrayList<>();
        ejecutarEnFx(() -> {
            TransicionAccesoSica transicion = new TransicionAccesoSica(0.02);
            StackPane root = new StackPane(transicion);
            new Scene(root, 1366, 768);
            root.applyCss();
            root.resize(1366, 768);
            root.layout();
            transicion.reproducir(() -> eventos.add("primera-cubierta"),
                    () -> eventos.add("primera-finalizada"), error -> { });
            transicion.reproducir(() -> eventos.add("segunda-cubierta"), () -> {
                eventos.add("segunda-finalizada");
                finalizada.countDown();
            }, error -> finalizada.countDown());
            return null;
        });

        assertTrue(finalizada.await(2, TimeUnit.SECONDS));
        assertEquals(List.of("segunda-cubierta", "segunda-finalizada"), eventos);
    }

    @Test
    void generaEvidenciaVisualOpcional() throws Exception {
        if (!Boolean.getBoolean("sica.capturarTransicion")) return;
        CountDownLatch capturas = new CountDownLatch(8);
        Path destino = Path.of("target", "transicion-acceso-evidencia");
        Files.createDirectories(destino);
        Platform.runLater(() -> {
            StackPane dashboard = new StackPane(new Label("Dashboard SICA"));
            dashboard.setStyle("-fx-background-color: #E7E7E7; -fx-font-size: 30px;");
            TransicionAccesoSica transicion = new TransicionAccesoSica();
            StackPane root = new StackPane(dashboard, transicion);
            new Scene(root, 1366, 768);
            root.applyCss();
            root.resize(1366, 768);
            root.layout();
            transicion.reproducir(() -> { }, () -> { }, error -> { });
            Timeline evidencia = new Timeline(
                    fotograma(80, "01-puntos-iniciales.png", root, destino, capturas),
                    fotograma(760, "02-puntos-cruzando.png", root, destino, capturas),
                    fotograma(2300, "03-puntos-regresando.png", root, destino, capturas),
                    fotograma(3200, "04-circulo-pequeno.png", root, destino, capturas),
                    fotograma(3600, "05-circulo-expandiendo.png", root, destino, capturas),
                    fotograma(4000, "06-pantalla-cubierta.png", root, destino, capturas),
                    fotograma(4250, "07-dashboard-apareciendo.png", root, destino, capturas),
                    fotograma(4620, "08-dashboard-final.png", root, destino, capturas));
            evidencia.play();
        });
        assertTrue(capturas.await(6, TimeUnit.SECONDS));
    }

    private KeyFrame fotograma(double ms, String nombre, StackPane root, Path destino,
            CountDownLatch capturas) {
        return new KeyFrame(Duration.millis(ms), evento -> capturar(nombre, root, destino,
                capturas));
    }

    private void capturar(String nombre, StackPane root, Path destino,
            CountDownLatch capturas) {
        try {
            root.applyCss();
            root.layout();
            WritableImage imagen = root.snapshot(null, null);
            ImageIO.write(convertir(imagen), "png", destino.resolve(nombre).toFile());
        } catch (Exception error) {
            throw new IllegalStateException("No fue posible guardar " + nombre, error);
        } finally {
            capturas.countDown();
        }
    }

    private BufferedImage convertir(WritableImage imagen) {
        BufferedImage resultado = new BufferedImage((int) imagen.getWidth(),
                (int) imagen.getHeight(), BufferedImage.TYPE_INT_ARGB);
        PixelReader pixeles = imagen.getPixelReader();
        for (int y = 0; y < resultado.getHeight(); y++) {
            for (int x = 0; x < resultado.getWidth(); x++) {
                resultado.setRGB(x, y, pixeles.getArgb(x, y));
            }
        }
        return resultado;
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
