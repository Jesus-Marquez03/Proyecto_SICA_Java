package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Confirma que solo las catorce acciones administrativas solicitadas se animan. */
class BotonesAdministrativosAnimadosTest {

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
    void configuraLosCatorceBotonesConSusMensajes() throws Exception {
        ejecutarEnFx(() -> {
            verificar(new PersonaView(), Map.of(
                    "Registrar", "Registrado",
                    "Guardar cambios", "Cambios guardados",
                    "Limpiar", "Limpiado"));
            verificar(new EmpresaView(), Map.of(
                    "Registrar", "Registrado",
                    "Guardar cambios", "Cambios guardados",
                    "Limpiar", "Limpiado"));
            verificar(new IncidentesView(), Map.of(
                    "Registrar incidente", "Incidente registrado",
                    "Guardar seguimiento", "Seguimiento guardado",
                    "Aplicar prohibicion", "Prohibición aplicada",
                    "Limpiar", "Limpiado"));
            verificar(new UsuariosView(), Map.of(
                    "Crear usuario", "Usuario creado",
                    "Guardar cambios", "Cambios guardados",
                    "Limpiar", "Limpiado",
                    "Cambiar estado", "Estado cambiado"));
            return null;
        });
    }

    private void verificar(Object vista, Map<String, String> esperados) {
        Parent root;
        if (vista instanceof PersonaView v) root = v.getRoot();
        else if (vista instanceof EmpresaView v) root = v.getRoot();
        else if (vista instanceof IncidentesView v) root = v.getRoot();
        else if (vista instanceof UsuariosView v) root = v.getRoot();
        else throw new IllegalArgumentException("Vista no soportada");
        Scene escena = new Scene(root, 1400, 800);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        root.applyCss();
        root.layout();

        Map<String, String> configurados = new LinkedHashMap<>();
        root.lookupAll(".button").stream().filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(boton -> boton.getProperties().containsKey("sica.animacion.mensaje"))
                .forEach(boton -> configurados.put(boton.getText(),
                        (String) boton.getProperties().get("sica.animacion.mensaje")));
        assertEquals(esperados, configurados);
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
