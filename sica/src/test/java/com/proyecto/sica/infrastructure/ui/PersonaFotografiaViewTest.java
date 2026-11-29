package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.TipoPersona;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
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
        ejecutarEnFx(() -> {
            PersonaView vista = new PersonaView();
            montar(vista.getRoot());
            assertNotNull(vista.getRoot().lookup("#persona-foto-url"));
            assertNull(vista.getRoot().lookup("#persona-ver-foto"));

            Persona sinFoto = persona(1, null);
            vista.mostrarPersonas(List.of(sinFoto));
            vista.seleccionar(sinFoto);
            Button ver = boton(vista.getRoot(), "#persona-ver-foto");
            assertNull(vista.getRoot().lookup("#persona-foto-url"));
            ver.fire();
            Node preview = vista.getRoot().lookup("#persona-foto-preview");
            assertTrue(preview.isVisible());
            assertTrue(tieneTexto(vista.getRoot(), "Sin fotografia disponible"));

            boton(vista.getRoot(), "#persona-cerrar-foto").fire();
            assertFalse(preview.isVisible());
            assertEquals(sinFoto, vista.getSeleccionada());

            boton(vista.getRoot(), "#persona-editar-foto").fire();
            TextField url = (TextField) vista.getRoot().lookup("#persona-foto-url");
            assertNotNull(url);
            url.setText("https://randomuser.me/api/portraits/women/2.jpg");
            assertEquals(url.getText(), vista.getSolicitud().getFotoUrl());

            boton(vista.getRoot(), "#persona-limpiar").fire();
            assertNull(vista.getSeleccionada());
            assertEquals("", ((TextField) vista.getRoot().lookup(
                    "#persona-foto-url")).getText());
            assertFalse(preview.isVisible());
            return null;
        });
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

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
