package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.TipoPersona;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javax.imageio.ImageIO;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Comprueba los modos de URL y vista previa dentro de la tarjeta de personas. */
class PersonaFotografiaViewTest {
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
    void alternaEntreCreacionConsultaEdicionYCierre() throws Exception {
        PersonaView vista = ejecutarEnFx(() -> {
            PersonaView nuevaVista = new PersonaView();
            montar(nuevaVista.getRoot());
            assertNotNull(nuevaVista.getRoot().lookup("#persona-foto-url"));
            assertNull(nuevaVista.getRoot().lookup("#persona-ver-foto"));

            Persona sinFoto = persona(1, null);
            nuevaVista.mostrarPersonas(List.of(sinFoto));
            nuevaVista.seleccionar(sinFoto);
            Button ver = boton(nuevaVista.getRoot(), "#persona-ver-foto");
            assertNull(nuevaVista.getRoot().lookup("#persona-foto-url"));
            ver.fire();
            Node preview = nuevaVista.getRoot().lookup("#persona-foto-preview");
            assertTrue(preview.isVisible());
            assertTrue(tieneTexto(nuevaVista.getRoot(), "Sin fotografia disponible"));
            return nuevaVista;
        });

        ejecutarEnFx(() -> {
            Node preview = vista.getRoot().lookup("#persona-foto-preview");
            boton(vista.getRoot(), "#persona-cerrar-foto").fire();
            assertTrue(preview.isVisible());
            return null;
        });
        Thread.sleep(320);

        ejecutarEnFx(() -> {
            assertFalse(vista.getRoot().lookup("#persona-foto-overlay").isVisible());
            assertEquals(1L, vista.getSeleccionada().getId());
            boton(vista.getRoot(), "#persona-editar-foto").fire();
            TextField url = (TextField) vista.getRoot().lookup("#persona-foto-url");
            assertNotNull(url);
            url.setText("https://randomuser.me/api/portraits/women/2.jpg");
            assertEquals(url.getText(), vista.getSolicitud().getFotoUrl());

            boton(vista.getRoot(), "#persona-limpiar").fire();
            assertNull(vista.getSeleccionada());
            assertEquals("", ((TextField) vista.getRoot().lookup(
                    "#persona-foto-url")).getText());
            assertFalse(vista.getRoot().lookup("#persona-foto-overlay").isVisible());
            return null;
        });
    }

    @Test
    void tarjetaFlotanteEsCompactaYPermaneceSobreElFormulario() throws Exception {
        int[][] resoluciones = {{1920, 1080}, {1600, 900}, {1366, 768}};
        for (int[] resolucion : resoluciones) {
            ejecutarEnFx(() -> {
                PersonaView vista = new PersonaView();
                Scene escena = new Scene(vista.getRoot(), resolucion[0], resolucion[1]);
                escena.getStylesheets().add(getClass().getResource(
                        "/styles/sica.css").toExternalForm());
                Persona persona = persona(3, null);
                vista.mostrarPersonas(List.of(persona));
                vista.seleccionar(persona);
                vista.getRoot().applyCss();
                vista.getRoot().layout();
                boton(vista.getRoot(), "#persona-ver-foto").fire();
                vista.getRoot().applyCss();
                vista.getRoot().layout();

                Region tarjetaFoto = (Region) vista.getRoot().lookup("#persona-foto-preview");
                Node tarjetaFormulario = vista.getRoot().lookup("#personas-tarjeta-formulario");
                Node tabla = vista.getRoot().lookup(".table-view");
                Node contenido = vista.getRoot().lookup("#personas-formulario-contenido");
                ImageView imagen = (ImageView) vista.getRoot().lookup(
                        "#persona-foto-preview .image-view");
                assertEquals(278, tarjetaFoto.getPrefWidth());
                assertTrue(tarjetaFoto.getMaxWidth() <= 290);
                assertTrue(imagen.isPreserveRatio());
                assertTrue(contenido.getEffect() instanceof GaussianBlur);
                assertFalse(tarjetaFoto.getEffect() instanceof GaussianBlur);
                assertTrue(tarjetaFormulario.localToScene(
                        tarjetaFormulario.getBoundsInLocal()).contains(
                                tarjetaFoto.localToScene(tarjetaFoto.getBoundsInLocal())));
                assertFalse(tabla.localToScene(tabla.getBoundsInLocal()).intersects(
                        tarjetaFoto.localToScene(tarjetaFoto.getBoundsInLocal())));
                vista.limpiarFormulario();
                assertFalse(vista.getRoot().lookup("#persona-foto-overlay").isVisible());
                assertEquals(0, ((GaussianBlur) contenido.getEffect()).getRadius());
                return null;
            });
        }
    }

    @Test
    void unaDireccionHistoricaInvalidaMuestraErrorSinCerrarLaVista() throws Exception {
        ejecutarEnFx(() -> {
            PersonaView vista = new PersonaView();
            montar(vista.getRoot());
            Persona invalida = persona(2, "direccion-invalida");
            vista.mostrarPersonas(List.of(invalida));
            vista.seleccionar(invalida);
            boton(vista.getRoot(), "#persona-ver-foto").fire();
            assertTrue(tieneTexto(vista.getRoot(), "No fue posible cargar la fotografia"));
            assertEquals(invalida, vista.getSeleccionada());
            return null;
        });
    }

    @Test
    void renderizaAperturaFotoYCierreSinResiduos() throws Exception {
        Path evidencia = Path.of("target", "evidencia-fotografia");
        Files.createDirectories(evidencia);
        Path retrato = crearRetratoTemporal(evidencia);
        PersonaView vista = ejecutarEnFx(() -> {
            PersonaView nuevaVista = new PersonaView();
            montar(nuevaVista.getRoot());
            Persona conFoto = persona(4, retrato.toUri().toString());
            nuevaVista.mostrarPersonas(List.of(conFoto));
            nuevaVista.seleccionar(conFoto);
            boton(nuevaVista.getRoot(), "#persona-ver-foto").fire();
            return nuevaVista;
        });

        Thread.sleep(90);
        guardarCaptura(vista.getRoot(), evidencia.resolve("01-apertura.png"));
        Thread.sleep(330);
        guardarCaptura(vista.getRoot(), evidencia.resolve("02-foto-visible.png"));
        ejecutarEnFx(() -> {
            assertNotNull(((ImageView) vista.getRoot().lookup(
                    "#persona-foto-preview .image-view")).getImage());
            boton(vista.getRoot(), "#persona-cerrar-foto").fire();
            return null;
        });
        Thread.sleep(110);
        guardarCaptura(vista.getRoot(), evidencia.resolve("03-cierre.png"));
        Thread.sleep(180);
        ejecutarEnFx(() -> {
            assertFalse(vista.getRoot().lookup("#persona-foto-overlay").isVisible());
            GaussianBlur desenfoque = (GaussianBlur) vista.getRoot().lookup(
                    "#personas-formulario-contenido").getEffect();
            assertEquals(0, desenfoque.getRadius());
            return null;
        });
    }

    private Persona persona(long id, String foto) {
        return new Persona(id, null, new EstadoAcceso(5, "ACTIVO", "Activo", null),
                "CC", "1000000" + id, "Persona", "Demo", null, null,
                TipoPersona.VISITANTE, true, foto);
    }

    private Button boton(Parent root, String selector) {
        return (Button) root.lookup(selector);
    }

    private boolean tieneTexto(Parent root, String texto) {
        return root.lookupAll(".label").stream()
                .filter(Label.class::isInstance).map(Label.class::cast)
                .anyMatch(label -> texto.equals(label.getText()));
    }

    private void montar(Parent root) {
        Scene escena = new Scene(root, 1600, 900);
        escena.getStylesheets().add(getClass().getResource(
                "/styles/sica.css").toExternalForm());
        root.applyCss();
        root.layout();
    }

    private Path crearRetratoTemporal(Path destino) throws Exception {
        BufferedImage mosaico = ImageIO.read(getClass().getResourceAsStream(
                "/images/login/retratos-roles.png"));
        BufferedImage retrato = mosaico.getSubimage(0, 0,
                mosaico.getWidth() / 2, mosaico.getHeight() / 2);
        Path archivo = destino.resolve("retrato-prueba.png");
        ImageIO.write(retrato, "png", archivo.toFile());
        return archivo;
    }

    private void guardarCaptura(Parent root, Path destino) throws Exception {
        WritableImage imagen = ejecutarEnFx(() -> root.snapshot(null, null));
        int ancho = (int) imagen.getWidth();
        int alto = (int) imagen.getHeight();
        int[] pixeles = new int[ancho * alto];
        imagen.getPixelReader().getPixels(0, 0, ancho, alto,
                PixelFormat.getIntArgbPreInstance(), pixeles, 0, ancho);
        BufferedImage salida = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB_PRE);
        salida.setRGB(0, 0, ancho, alto, pixeles, 0, ancho);
        ImageIO.write(salida, "png", destino.toFile());
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
