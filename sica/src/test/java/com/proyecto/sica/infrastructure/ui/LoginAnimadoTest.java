package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.Rol;
import com.proyecto.sica.domain.entity.Usuario;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javax.imageio.ImageIO;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica distribucion, navegacion y seguridad del login animado. */
class LoginAnimadoTest {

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

    @AfterAll
    static void cerrarJavaFxEnCapturaAislada() {
        if (Boolean.getBoolean("sica.capturarLogin")) Platform.exit();
    }

    @Test
    void presentaCuatroRolesRealesConCarnetsAccesibles() throws Exception {
        ejecutarEnFx(() -> {
            LoginView vista = new LoginView((rol, correo, password) -> { });
            montar(vista, 1366, 768);

            assertEquals(List.of(1, 2, 3, 4),
                    vista.getRolesPresentados().stream().map(LoginView.RolVisual::id).toList());
            assertEquals(List.of("Superusuario", "Supervisor de Seguridad",
                    "Guarda de Seguridad", "Funcionario de Empresa"),
                    vista.getRolesPresentados().stream().map(LoginView.RolVisual::nombre).toList());
            assertNotNull(vista.getRoot().lookup("#login-carnets"));
            for (int id = 1; id <= 4; id++) {
                Button carnet = (Button) vista.getRoot().lookup("#login-rol-" + id);
                assertNotNull(carnet);
                assertTrue(carnet.isFocusTraversable());
                assertTrue(carnet.getAccessibleText().startsWith("Seleccionar rol"));
            }
            assertNotNull(getClass().getResource("/images/login/retratos-roles.png"));
            return null;
        });
    }

    @Test
    void mantieneCuatroCarnetsVisiblesEnResolucionesObjetivo() throws Exception {
        ejecutarEnFx(() -> {
            for (double[] dimension : List.of(new double[] {1920, 1080},
                    new double[] {1600, 900}, new double[] {1366, 768})) {
                LoginView vista = new LoginView((rol, correo, password) -> { });
                Parent root = montar(vista, dimension[0], dimension[1]);
                Region viewport = (Region) root.lookup("#login-viewport");
                assertTrue(viewport.getWidth() <= 1120.1);
                assertTrue(viewport.getHeight() <= 680.1);
                for (int id = 1; id <= 4; id++) {
                    Button carnet = (Button) root.lookup("#login-rol-" + id);
                    assertTrue(carnet.isVisible());
                    assertTrue(carnet.getBoundsInParent().getWidth() > 240);
                    assertTrue(carnet.getBoundsInParent().getHeight() >= 146);
                }
            }
            return null;
        });
    }

    @Test
    void completaTransicionEvitaSuperposicionesYRegresa() throws Exception {
        CountDownLatch finalizada = new CountDownLatch(1);
        AtomicReference<LoginView> referencia = new AtomicReference<>();
        Platform.runLater(() -> {
            LoginView vista = new LoginView((rol, correo, password) -> { });
            referencia.set(vista);
            montar(vista, 1366, 768);
            vista.seleccionarRol(2);
            assertTrue(vista.isEnTransicion());
            vista.seleccionarRol(4);
            assertEquals(2, vista.getRolSeleccionadoId());
            Timeline verificacion = new Timeline(
                    new KeyFrame(Duration.millis(LoginView.DURACION_TRANSICION_MS + 120), evento -> {
                        assertFalse(vista.isEnTransicion());
                        assertTrue(vista.isFormularioVisible());
                        assertEquals("ACCESO — SUPERVISOR DE SEGURIDAD",
                                ((javafx.scene.control.Label) vista.getRoot()
                                        .lookup("#login-titulo-acceso")).getText());
                        vista.volverARoles();
                    }),
                    new KeyFrame(Duration.millis(LoginView.DURACION_TRANSICION_MS * 2 + 260),
                            evento -> {
                                assertFalse(vista.isEnTransicion());
                                assertFalse(vista.isFormularioVisible());
                                assertNull(vista.getRolSeleccionadoId());
                                assertTrue(vista.getPasswordField().getText().isEmpty());
                                finalizada.countDown();
                            }));
            verificacion.play();
        });
        assertTrue(finalizada.await(3, TimeUnit.SECONDS));
        ejecutarEnFx(() -> { referencia.get().detener(); return null; });
    }

    @Test
    void formularioEntregaRolYCredencialesAlAutenticadorExistente() throws Exception {
        CountDownLatch enviado = new CountDownLatch(1);
        AtomicInteger rolRecibido = new AtomicInteger();
        AtomicReference<String> correoRecibido = new AtomicReference<>();
        Platform.runLater(() -> {
            LoginView vista = new LoginView((rol, correo, password) -> {
                rolRecibido.set(rol);
                correoRecibido.set(correo);
                enviado.countDown();
            });
            montar(vista, 1366, 768);
            vista.seleccionarRol(3);
            new Timeline(new KeyFrame(Duration.millis(LoginView.DURACION_TRANSICION_MS + 100),
                    evento -> {
                        vista.getCorreoField().setText("guarda@sica.example");
                        vista.getPasswordField().setText("clave-no-almacenada");
                        vista.getIniciarButton().fire();
                        assertTrue(vista.getPasswordField().getText().isEmpty());
                    })).play();
        });
        assertTrue(enviado.await(2, TimeUnit.SECONDS));
        assertEquals(3, rolRecibido.get());
        assertEquals("guarda@sica.example", correoRecibido.get());
    }

    @Test
    void bloqueaSegundoEnvioMientrasElPrimerAccesoSigueProcesando() throws Exception {
        AtomicInteger intentos = new AtomicInteger();
        CountDownLatch formularioListo = new CountDownLatch(1);
        AtomicReference<LoginView> referencia = new AtomicReference<>();
        Platform.runLater(() -> {
            LoginView vista = new LoginView((rol, correo, password) -> intentos.incrementAndGet());
            referencia.set(vista);
            montar(vista, 1366, 768);
            vista.seleccionarRol(1);
            new Timeline(new KeyFrame(Duration.millis(LoginView.DURACION_TRANSICION_MS + 100),
                    evento -> {
                        vista.getCorreoField().setText("superusuario@sica.example");
                        vista.getPasswordField().setText("clave-local");
                        vista.getIniciarButton().fire();
                        vista.getIniciarButton().fire();
                        formularioListo.countDown();
                    })).play();
        });
        assertTrue(formularioListo.await(2, TimeUnit.SECONDS));
        assertEquals(1, intentos.get());
        assertTrue(referencia.get().isProcesandoAcceso());
        ejecutarEnFx(() -> { referencia.get().detener(); return null; });
    }

    @Test
    void seleccionVisualNoConcedeUnRolDistintoAlAutenticado() {
        Rol guarda = new Rol(3, "Guarda de Seguridad", null, true, false, Set.of());
        Usuario usuario = new Usuario(3L, guarda, null, null, "guarda", "hash",
                "Gabriela", "Guarda", "guarda@sica.example", true, null);

        assertTrue(SicaApplication.coincideRol(usuario, 3));
        assertFalse(SicaApplication.coincideRol(usuario, 1));
    }

    @Test
    void ventanaComienzaMaximizadaPeroConservaControlesNormales() throws Exception {
        ejecutarEnFx(() -> {
            Stage stage = new Stage();
            SicaApplication.configurarVentanaInicial(stage);
            assertTrue(stage.isMaximized());
            assertFalse(stage.isFullScreen());
            assertTrue(stage.isResizable());
            assertEquals(1050, stage.getMinWidth());
            assertEquals(680, stage.getMinHeight());
            stage.close();
            return null;
        });
    }

    @Test
    void conservaEscenaYEstadoDeVentanaAlCambiarEntreLoginYDashboard() throws Exception {
        ejecutarEnFx(() -> {
            Stage stage = new Stage();
            StackPane login = new StackPane();
            SicaApplication.aplicarContenido(stage, login, 1100, 720,
                    getClass().getResource("/styles/sica.css").toExternalForm());
            Scene escenaInicial = stage.getScene();
            stage.setX(120);
            stage.setY(80);
            stage.setWidth(1500);
            stage.setHeight(860);
            stage.setMaximized(true);

            StackPane dashboard = new StackPane();
            SicaApplication.aplicarContenido(stage, dashboard, 1366, 820,
                    getClass().getResource("/styles/sica.css").toExternalForm());

            assertSame(escenaInicial, stage.getScene());
            assertSame(dashboard, stage.getScene().getRoot());
            assertTrue(stage.isMaximized());
            assertEquals(120, stage.getX());
            assertEquals(80, stage.getY());
            assertEquals(1500, stage.getWidth());
            assertEquals(860, stage.getHeight());
            stage.close();
            return null;
        });
    }

    @Test
    void generaEvidenciaVisualOpcional() throws Exception {
        if (!Boolean.getBoolean("sica.capturarLogin")) return;
        CountDownLatch capturas = new CountDownLatch(7);
        Path destino = Path.of("target", "login-evidencia");
        Files.createDirectories(destino);
        Platform.runLater(() -> {
            LoginView vista = new LoginView((rol, correo, password) -> { });
            Parent root = montar(vista, 1366, 768);
            capturar("01-bienvenida.png", root, destino, capturas);
            Button primerCarnet = (Button) root.lookup("#login-rol-1");
            primerCarnet.pseudoClassStateChanged(
                    javafx.css.PseudoClass.getPseudoClass("hover"), true);
            capturar("02-hover.png", root, destino, capturas);
            vista.seleccionarRol(1);
            Timeline evidencia = new Timeline(
                    fotograma(80, "03-seleccion.png", root, destino, capturas),
                    fotograma(390, "04-transicion-media.png", root, destino, capturas),
                    fotograma(900, "05-formulario.png", root, destino, capturas),
                    new KeyFrame(Duration.millis(980), evento -> vista.volverARoles()),
                    fotograma(1370, "06-regreso-medio.png", root, destino, capturas),
                    fotograma(1850, "07-regreso-completo.png", root, destino, capturas));
            evidencia.play();
        });
        assertTrue(capturas.await(4, TimeUnit.SECONDS));
    }

    private Parent montar(LoginView vista, double ancho, double alto) {
        Parent root = vista.getRoot();
        Scene escena = new Scene(root, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        root.applyCss();
        ((Region) root).resize(ancho, alto);
        root.layout();
        return root;
    }

    private KeyFrame fotograma(double ms, String nombre, Parent root,
            Path destino, CountDownLatch capturas) {
        return new KeyFrame(Duration.millis(ms), evento ->
                capturar(nombre, root, destino, capturas));
    }

    private void capturar(String nombre, Parent root, Path destino, CountDownLatch capturas) {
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
