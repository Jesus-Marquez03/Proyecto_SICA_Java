package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.domain.entity.Empresa;
import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.EstadoIncidente;
import com.proyecto.sica.domain.entity.EstadoVisita;
import com.proyecto.sica.domain.entity.GravedadIncidente;
import com.proyecto.sica.domain.entity.Incidente;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.RegistroAuditoria;
import com.proyecto.sica.domain.entity.Rol;
import com.proyecto.sica.domain.entity.TipoPersona;
import com.proyecto.sica.domain.entity.TipoSolicitudVisita;
import com.proyecto.sica.domain.entity.Usuario;
import com.proyecto.sica.domain.entity.Visita;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Verifica que las vistas expongan IDs reales sin reemplazar las referencias existentes. */
class IdsVisiblesViewTest {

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
    void muestraIdsRealesEnPersonasEmpresasUsuariosYVisitas() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();

            PersonaView personas = new PersonaView();
            montar(personas.getRoot());
            personas.mostrarPersonas(List.of(datos.persona()));
            personas.seleccionar(datos.persona());
            TableView<?> tablaPersonas = tablas(personas.getRoot()).get(0);
            verificarPrimerasColumnas(tablaPersonas, "ID", "Documento");
            assertEquals("11", tablaPersonas.getColumns().get(0).getCellData(0));
            verificarCampoLectura(personas.getRoot(), "#persona-id-interno", "11");

            EmpresaView empresas = new EmpresaView();
            montar(empresas.getRoot());
            empresas.mostrarEmpresas(List.of(datos.empresa()));
            TableView<?> tablaEmpresas = tablas(empresas.getRoot()).get(0);
            tablaEmpresas.getSelectionModel().select(0);
            verificarPrimerasColumnas(tablaEmpresas, "ID", "NIT");
            assertEquals("7", tablaEmpresas.getColumns().get(0).getCellData(0));
            verificarCampoLectura(empresas.getRoot(), "#empresa-id-interno", "7");

            UsuariosView usuarios = new UsuariosView();
            montar(usuarios.getRoot());
            usuarios.mostrarDatos(List.of(datos.usuario()), List.of(datos.rol()),
                    List.of(datos.empresa()));
            TableView<?> tablaUsuarios = tablas(usuarios.getRoot()).get(0);
            tablaUsuarios.getSelectionModel().select(0);
            verificarPrimerasColumnas(tablaUsuarios, "ID", "Usuario");
            assertEquals("13", tablaUsuarios.getColumns().get(0).getCellData(0));
            verificarCampoLectura(usuarios.getRoot(), "#usuario-id-interno", "13");

            VisitasView visitas = new VisitasView();
            montar(visitas.getRoot());
            visitas.mostrarVisitas(List.of(datos.visita()));
            for (TableView<?> tabla : tablas(visitas.getRoot())) {
                verificarPrimerasColumnas(tabla, "ID", "Solicitud");
            }
            TableView<?> tablaVisitas = tablas(visitas.getRoot()).stream()
                    .filter(tabla -> !tabla.getItems().isEmpty()).findFirst().orElseThrow();
            assertEquals("17", tablaVisitas.getColumns().get(0).getCellData(0));
            assertEquals("VIS-PRUEBA", tablaVisitas.getColumns().get(1).getCellData(0));
            return null;
        });
    }

    @Test
    void muestraRelacionesDeIncidenteYAclaraFiltrosDeAuditoria() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();
            Incidente incidente = new Incidente(19L, datos.visita(), datos.persona(),
                    datos.usuario(), "NOVEDAD", GravedadIncidente.BAJA,
                    EstadoIncidente.ABIERTO, "Descripcion", null,
                    LocalDateTime.now(), LocalDateTime.now(), null);

            IncidentesView incidentes = new IncidentesView();
            montar(incidentes.getRoot());
            incidentes.getTabla().getItems().setAll(incidente);
            incidentes.getTabla().getSelectionModel().select(0);
            assertEquals("ID", incidentes.getTabla().getColumns().get(0).getText());
            verificarCampoLectura(incidentes.getRoot(), "#incidente-id-detalle", "19");
            verificarCampoLectura(incidentes.getRoot(), "#incidente-persona-id-detalle", "11");
            verificarCampoLectura(incidentes.getRoot(), "#incidente-visita-id-detalle", "17");
            verificarCampoLectura(incidentes.getRoot(), "#incidente-responsable-id-detalle", "13");
            assertNotNull(incidentes.getFiltroVisita().getTooltip());
            assertNotNull(incidentes.getFiltroPersona().getTooltip());
            assertNotNull(incidentes.getFiltroResponsable().getTooltip());

            AuditoriaView auditoria = new AuditoriaView();
            montar(auditoria.getRoot());
            RegistroAuditoria registro = new RegistroAuditoria(23L, 13L, "Usuario prueba",
                    null, "ACTUALIZAR_PERSONA", "personas", "11", "EXITOSO",
                    "Detalle", null, LocalDateTime.now());
            auditoria.getTabla().getItems().setAll(registro);
            auditoria.getTabla().getSelectionModel().select(0);
            assertTrue(auditoria.getTabla().getColumns().stream()
                    .anyMatch(columna -> "Registro".equals(columna.getText())));
            verificarCampoLectura(auditoria.getRoot(), "#auditoria-usuario-id-detalle", "13");
            assertNotNull(auditoria.getUsuario().getTooltip());
            assertNotNull(auditoria.getEntidad().getTooltip());
            assertNotNull(auditoria.getRegistro().getTooltip());
            assertNotNull(auditoria.getPersona().getTooltip());
            assertNotNull(auditoria.getVisita().getTooltip());
            return null;
        });
    }

    private void verificarPrimerasColumnas(TableView<?> tabla, String primera, String segunda) {
        assertEquals(primera, tabla.getColumns().get(0).getText());
        assertEquals(segunda, tabla.getColumns().get(1).getText());
    }

    private void verificarCampoLectura(Parent root, String selector, String valor) {
        TextField campo = (TextField) root.lookup(selector);
        assertNotNull(campo);
        assertEquals(valor, campo.getText());
        assertFalse(campo.isEditable());
    }

    private List<TableView<?>> tablas(Parent root) {
        List<TableView<?>> resultado = new ArrayList<>();
        for (Node nodo : root.lookupAll(".table-view")) {
            if (nodo instanceof TableView<?> tabla) resultado.add(tabla);
        }
        return resultado;
    }

    private void montar(Parent root) {
        Scene escena = new Scene(root, 1600, 900);
        escena.getStylesheets().add(getClass().getResource("/styles/sica.css").toExternalForm());
        root.applyCss();
        root.layout();
    }

    private <T> T ejecutarEnFx(java.util.concurrent.Callable<T> accion) throws Exception {
        FutureTask<T> tarea = new FutureTask<>(accion);
        Platform.runLater(tarea);
        return tarea.get();
    }

    private Datos datos() {
        Empresa empresa = new Empresa(7L, "900000000-1", "Empresa prueba",
                "Direccion", "6000000", "empresa@example.com", true);
        EstadoAcceso acceso = new EstadoAcceso(1, "ACTIVO", "Activo", null);
        Persona persona = new Persona(11L, empresa, acceso, "CC", "10000000",
                "Persona", "Prueba", null, null, TipoPersona.TRABAJADOR, true, null);
        Rol rol = new Rol(2, "Funcionario", null, true, true, Set.of());
        Usuario usuario = new Usuario(13L, rol, empresa.getId(), empresa.getNombre(),
                "funcionario", "hash", "Usuario", "Prueba", "usuario@example.com",
                true, null);
        EstadoVisita estado = new EstadoVisita(1, "APROBADA", "Aprobada", null);
        Visita visita = new Visita(17L, "VIS-PRUEBA", persona, usuario, estado,
                usuario.getId(), usuario.getId(), null, TipoSolicitudVisita.PRERREGISTRADA,
                "Motivo", null, LocalDateTime.now(), LocalDateTime.now(), null,
                null, null, null, null, null, null, null);
        return new Datos(empresa, persona, rol, usuario, visita);
    }

    private record Datos(Empresa empresa, Persona persona, Rol rol, Usuario usuario,
            Visita visita) { }
}
