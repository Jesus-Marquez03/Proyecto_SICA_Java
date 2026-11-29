package com.proyecto.sica.infrastructure.ui.components;

import static com.proyecto.sica.support.DatosPrueba.rolSinPermisos;
import static com.proyecto.sica.support.DatosPrueba.usuario;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.Usuario;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica la asignacion estable de retratos academicos en el sidebar. */
class AvatarUsuarioTest {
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
    void usaRetratoParaLasCuatroIdentidadesAcademicas() throws Exception {
        ejecutarEnFx(() -> {
            List<String> correos = List.of("superusuario@sica.example",
                    "supervisor@sica.example", "guarda@sica.example",
                    "funcionario@sica.example");
            for (int indice = 0; indice < correos.size(); indice++) {
                Usuario usuario = usuario(indice + 1, rolSinPermisos(), correos.get(indice),
                        "hash", true);
                assertTrue(AvatarUsuario.tieneRetratoAcademico(usuario));
                assertInstanceOf(StackPane.class, AvatarUsuario.crear(usuario));
            }
            return null;
        });
    }

    @Test
    void conservaInicialParaUnaCuentaSinRetratoAsignado() throws Exception {
        ejecutarEnFx(() -> {
            Usuario nuevo = usuario(20, rolSinPermisos(), "nuevo@sica.example", "hash", true);
            assertFalse(AvatarUsuario.tieneRetratoAcademico(nuevo));
            assertInstanceOf(Label.class, AvatarUsuario.crear(nuevo));
            return null;
        });
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }
}
