package com.proyecto.sica.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.config.ConfiguracionBaseDatos;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.infrastructure.database.ConnectionFactory;
import com.proyecto.sica.infrastructure.persistence.AuditoriaJdbcRepository;
import com.proyecto.sica.infrastructure.persistence.EjecutorTransaccionalJdbc;
import com.proyecto.sica.infrastructure.persistence.PersonaJdbcRepository;
import com.proyecto.sica.infrastructure.ui.PersonaView;
import com.proyecto.sica.infrastructure.ui.components.RecursoFotografiaPersona;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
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
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Comprueba el recorrido real MySQL, JDBC, Persona, PersonaView e ImageView. */
class FotografiasProfesionalesMysqlJavaFxIT {
    private static final String PREFIJO = "classpath:/images/personas-demo/";
    private static final List<Asignacion> ASIGNACIONES = List.of(
            new Asignacion("CC", "10000001", "andrea-trabajadora.jpg"),
            new Asignacion("CC", "10000002", "bruno-restringido.jpg"),
            new Asignacion("CE", "20000001", "carla-invitada.jpg"),
            new Asignacion("CC", "11000001", "valentina-rojas.jpg"),
            new Asignacion("CC", "11000002", "mateo-cardenas.jpg"),
            new Asignacion("CE", "21000001", "laura-mendoza.jpg"),
            new Asignacion("CE", "21000002", "nicolas-torres.jpg"),
            new Asignacion("CC", "11000003", "camila-herrera.jpg"),
            new Asignacion("CC", "11000004", "diego-ramirez.jpg"),
            new Asignacion("CE", "21000003", "mariana-lopez.jpg"),
            new Asignacion("CE", "21000004", "andres-vargas.jpg"),
            new Asignacion("CC", "11000005", "sofia-castillo.jpg"));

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
    void muestraLasDoceFotosRecuperadasDesdeMysql() throws Exception {
        ConnectionFactory factory = new ConnectionFactory(ConfiguracionBaseDatos.cargar());
        PersonaJdbcRepository repositorio = new PersonaJdbcRepository(factory,
                new EjecutorTransaccionalJdbc(factory, new AuditoriaJdbcRepository(factory)));

        for (Asignacion asignacion : ASIGNACIONES) {
            Persona persona = repositorio.buscarPorDocumento(
                    asignacion.tipo(), asignacion.documento()).orElseThrow();
            String esperada = PREFIJO + asignacion.archivo();
            assertEquals(esperada, persona.getFotoUrl(), asignacion.documento());

            Image imagen = new Image(RecursoFotografiaPersona.resolver(persona.getFotoUrl()),
                    500, 500, true, true, false);
            assertFalse(imagen.isError(), asignacion.documento());

            VistaPrueba vista = ejecutarEnFx(() -> prepararVista(persona));
            esperarImagen(vista.preview(), asignacion.documento());
            assertTrue(vista.preview().getImage().getUrl().contains(asignacion.archivo()));

            if ("20000001".equals(asignacion.documento())) {
                // La apertura del overlay dura 300 ms; la captura debe reflejar su estado visible.
                Thread.sleep(350);
                guardarCapturaCarla(vista.root());
            }
            ejecutarEnFx(() -> {
                ((Button) vista.root().lookup("#persona-cerrar-foto")).fire();
                return null;
            });
        }
    }

    private VistaPrueba prepararVista(Persona persona) {
        PersonaView vista = new PersonaView();
        Parent root = vista.getRoot();
        Scene escena = new Scene(root, 1600, 900);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        vista.mostrarPersonas(List.of(persona));
        vista.seleccionar(persona);
        root.applyCss();
        root.layout();
        ((Button) root.lookup("#persona-ver-foto")).fire();
        return new VistaPrueba(root, (ImageView) root.lookup("#persona-foto-preview .image-view"));
    }

    private void esperarImagen(ImageView preview, String documento) throws Exception {
        long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < limite) {
            Boolean lista = ejecutarEnFx(() -> preview.getImage() != null
                    && !preview.getImage().isError());
            if (lista) return;
            Thread.sleep(40);
        }
        assertNotNull(preview.getImage(), documento);
    }

    private void guardarCapturaCarla(Parent root) throws Exception {
        WritableImage captura = ejecutarEnFx(() -> root.snapshot(null, null));
        int ancho = (int) captura.getWidth();
        int alto = (int) captura.getHeight();
        int[] pixeles = new int[ancho * alto];
        captura.getPixelReader().getPixels(0, 0, ancho, alto,
                PixelFormat.getIntArgbPreInstance(), pixeles, 0, ancho);
        BufferedImage salida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        salida.setRGB(0, 0, ancho, alto, pixeles, 0, ancho);
        Path ruta = Path.of("target", "evidencia-fotos-profesionales", "carla-mysql-javafx.png");
        Files.createDirectories(ruta.getParent());
        ImageIO.write(salida, "png", ruta.toFile());
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get(10, TimeUnit.SECONDS);
    }

    private record Asignacion(String tipo, String documento, String archivo) { }
    private record VistaPrueba(Parent root, ImageView preview) { }
}
