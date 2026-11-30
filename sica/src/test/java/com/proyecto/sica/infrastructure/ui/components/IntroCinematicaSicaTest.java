package com.proyecto.sica.infrastructure.ui.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica fases, adaptabilidad, omision y limpieza de la introduccion. */
class IntroCinematicaSicaTest {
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
    void adaptaElCanvasALasTresResolucionesObjetivo() throws Exception {
        ejecutarEnFx(() -> {
            for (double[] dimension : List.of(new double[] {1920, 1080},
                    new double[] {1600, 900}, new double[] {1366, 768})) {
                IntroCinematicaSica intro = montar(dimension[0], dimension[1]);
                intro.mostrarFotograma(3.2);
                Canvas lienzo = (Canvas) intro.lookup("#intro-lienzo");
                assertEquals(dimension[0], lienzo.getWidth(), 0.1);
                assertEquals(dimension[1], lienzo.getHeight(), 0.1);
                assertNotNull(intro.lookup("#intro-omitir"));
            }
            return null;
        });
    }

    @Test
    void proyectilesSeDetienenYDespuesCaenHastaElSuelo() throws Exception {
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1366, 768);
            IntroCinematicaSica.Proyectil proyectil = intro.getProyectiles().get(0);
            double xSuspendida = intro.posicionX(proyectil, 2.85, 1366);
            assertEquals(xSuspendida, intro.posicionX(proyectil, 4.7, 1366), 0.01);
            double ySuspendida = intro.posicionY(proyectil, 4.8, 768);
            double yFinal = intro.posicionY(proyectil, 6.3, 768);
            assertTrue(yFinal > ySuspendida + 180);
            assertEquals(768 * 0.88, yFinal, 1.0);
            return null;
        });
    }

    @Test
    void proyectilesDesaceleranAntesDeDetenerseConLaMano() throws Exception {
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1366, 768);
            IntroCinematicaSica.Proyectil proyectil = intro.getProyectiles().get(0);
            double rapido = Math.abs(intro.posicionX(proyectil, 1.35, 1366)
                    - intro.posicionX(proyectil, 1.10, 1366));
            double medio = Math.abs(intro.posicionX(proyectil, 2.10, 1366)
                    - intro.posicionX(proyectil, 1.85, 1366));
            double lento = Math.abs(intro.posicionX(proyectil, 2.80, 1366)
                    - intro.posicionX(proyectil, 2.55, 1366));
            assertTrue(rapido > medio);
            assertTrue(medio > lento);
            assertEquals(0, intro.progresoBrazo(1.8), 0.001);
            assertTrue(intro.progresoBrazo(2.38) > 0.3);
            assertTrue(intro.progresoBrazo(2.38) < 0.7);
            assertEquals(1, intro.progresoBrazo(2.85), 0.001);
            return null;
        });
    }

    @Test
    void cargaLosTresRecursosCinematograficosLocales() throws Exception {
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1366, 768);
            assertFalse(intro.getEscenario().isError());
            assertFalse(intro.getGuardian().isError());
            assertFalse(intro.getGuardianReposo().isError());
            assertTrue(intro.getEscenario().getWidth() > 1300);
            assertTrue(intro.getGuardian().getHeight() > 1200);
            assertTrue(intro.getGuardianReposo().getHeight() > 1200);
            return null;
        });
    }

    @Test
    void recorreFasesYMuestraLaIdentidadSica() throws Exception {
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1600, 900);
            intro.mostrarFotograma(0.5);
            assertEquals(IntroCinematicaSica.Fase.APARICION, intro.getFase());
            intro.mostrarFotograma(1.8);
            assertEquals(IntroCinematicaSica.Fase.DISPARO, intro.getFase());
            intro.mostrarFotograma(3.4);
            assertEquals(IntroCinematicaSica.Fase.SUSPENSION, intro.getFase());
            intro.mostrarFotograma(5.4);
            assertEquals(IntroCinematicaSica.Fase.CAIDA, intro.getFase());
            intro.mostrarFotograma(7.45);
            assertEquals(IntroCinematicaSica.Fase.IDENTIDAD, intro.getFase());
            assertTrue(intro.lookup("#intro-identidad").getOpacity() > 0.9);
            assertEquals("SICA", ((Label) intro.lookup("#intro-titulo-sica")).getText());
            return null;
        });
    }

    @Test
    void omitirFinalizaUnaVezYRevelaElLoginPreparado() throws Exception {
        CountDownLatch finalizada = new CountDownLatch(1);
        AtomicInteger veces = new AtomicInteger();
        ejecutarEnFx(() -> {
            StackPane contenedor = new StackPane();
            Label login = new Label("Cuatro carnets");
            login.setId("login-preparado");
            IntroCinematicaSica intro = new IntroCinematicaSica();
            contenedor.getChildren().addAll(login, intro);
            Scene scene = new Scene(contenedor, 1366, 768);
            scene.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
            contenedor.applyCss();
            contenedor.layout();
            intro.reproducir(() -> {
                veces.incrementAndGet();
                contenedor.getChildren().remove(intro);
                finalizada.countDown();
            }, error -> finalizada.countDown());
            ((Button) intro.lookup("#intro-omitir")).fire();
            ((Button) intro.lookup("#intro-omitir")).fire();
            return null;
        });
        assertTrue(finalizada.await(2, TimeUnit.SECONDS));
        assertEquals(1, veces.get());
    }

    @Test
    void noSeReproduceDosVecesYLimpiaElReloj() throws Exception {
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1366, 768);
            intro.reproducir(() -> { }, error -> { });
            intro.reproducir(() -> { }, error -> { });
            assertTrue(intro.fueReproducida());
            assertTrue(intro.estaActiva());
            intro.detener();
            assertFalse(intro.estaActiva());
            return null;
        });
    }

    @Test
    void generaCapturasOpcionalesDeLasFasesPrincipales() throws Exception {
        if (!Boolean.getBoolean("sica.capturarIntro")) return;
        ejecutarEnFx(() -> {
            IntroCinematicaSica intro = montar(1366, 768);
            Path destino = Path.of("target", "intro-evidencia");
            Files.createDirectories(destino);
            double[] tiempos = {0.95, 2.38, 2.85, 5.7};
            String[] nombres = {"01-brazos-abajo.png", "02-brazo-mitad.png",
                    "03-mano-y-balas-detenidas.png", "04-balas-cayendo.png"};
            for (int i = 0; i < tiempos.length; i++) {
                intro.mostrarFotograma(tiempos[i]);
                WritableImage captura = intro.snapshot(null, null);
                ImageIO.write(convertir(captura), "png", destino.resolve(nombres[i]).toFile());
            }
            return null;
        });
    }

    private IntroCinematicaSica montar(double ancho, double alto) {
        IntroCinematicaSica intro = new IntroCinematicaSica();
        Scene scene = new Scene(intro, ancho, alto);
        scene.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        intro.applyCss();
        intro.resize(ancho, alto);
        intro.layout();
        return intro;
    }

    private BufferedImage convertir(WritableImage imagen) {
        BufferedImage salida = new BufferedImage((int) imagen.getWidth(),
                (int) imagen.getHeight(), BufferedImage.TYPE_INT_ARGB);
        PixelReader pixeles = imagen.getPixelReader();
        for (int y = 0; y < salida.getHeight(); y++) {
            for (int x = 0; x < salida.getWidth(); x++) {
                salida.setRGB(x, y, pixeles.getArgb(x, y));
            }
        }
        return salida;
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get(10, TimeUnit.SECONDS);
    }
}
