package com.proyecto.sica.infrastructure.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.proyecto.sica.application.usecase.SolicitudEmpresa;
import com.proyecto.sica.application.usecase.SolicitudPersona;
import com.proyecto.sica.domain.entity.Empresa;
import com.proyecto.sica.domain.entity.EstadoAcceso;
import com.proyecto.sica.domain.entity.EstadoIncidente;
import com.proyecto.sica.domain.entity.EstadoVisita;
import com.proyecto.sica.domain.entity.GravedadIncidente;
import com.proyecto.sica.domain.entity.Incidente;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.Rol;
import com.proyecto.sica.domain.entity.TipoPersona;
import com.proyecto.sica.domain.entity.TipoSolicitudVisita;
import com.proyecto.sica.domain.entity.Usuario;
import com.proyecto.sica.domain.entity.Visita;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Comprueba que Limpiar reinicie solo el estado visual de cada formulario. */
class LimpiezaFormulariosViewTest {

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
    void limpiaPersonaSinAlterarTablaNiEjecutarAcciones() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();
            PersonaView vista = new PersonaView();
            montar(vista.getRoot());
            vista.mostrarEmpresas(List.of(datos.empresa()));
            vista.mostrarPersonas(List.of(datos.persona()));
            vista.seleccionar(datos.persona());
            AtomicInteger acciones = observarAcciones(vista);

            Button limpiar = boton(vista.getRoot(), "#persona-limpiar");
            verificarOrden(limpiar, "Registrar", "Guardar cambios", "Limpiar");
            limpiar.fire();

            SolicitudPersona solicitud = vista.getSolicitud();
            assertNull(vista.getSeleccionada());
            assertEquals(1, tabla(vista.getRoot()).getItems().size());
            assertEquals("CC", solicitud.getTipoDocumento());
            assertEquals(TipoPersona.VISITANTE, solicitud.getTipoPersona());
            assertNull(solicitud.getEmpresaId());
            assertEquals("", solicitud.getNumeroDocumento());
            assertEquals("", solicitud.getNombres());
            assertEquals("", solicitud.getApellidos());
            assertEquals("", solicitud.getTelefono());
            assertEquals("", solicitud.getCorreo());
            assertEquals("", solicitud.getFotoUrl());
            verificarIdOculto(vista.getRoot(), "#persona-id-interno");
            assertTrue(tieneEtiqueta(vista.getRoot(), "Estado: nuevo registro"));
            assertEquals(0, acciones.get());
            assertEquals("Persona", datos.persona().getNombres());
            return null;
        });
    }

    @Test
    void limpiaEmpresaSinAlterarBusquedaNiTabla() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();
            EmpresaView vista = new EmpresaView();
            montar(vista.getRoot());
            vista.mostrarEmpresas(List.of(datos.empresa()));
            tabla(vista.getRoot()).getSelectionModel().select(0);
            AtomicInteger acciones = observarAcciones(vista);

            Button limpiar = boton(vista.getRoot(), "#empresa-limpiar");
            verificarOrden(limpiar, "Registrar", "Guardar cambios", "Limpiar");
            limpiar.fire();

            SolicitudEmpresa solicitud = vista.getSolicitud();
            assertNull(vista.getSeleccionada());
            assertEquals(1, tabla(vista.getRoot()).getItems().size());
            assertEquals("", solicitud.getNit());
            assertEquals("", solicitud.getNombre());
            assertEquals("", solicitud.getDireccion());
            assertEquals("", solicitud.getTelefono());
            assertEquals("", solicitud.getCorreo());
            verificarIdOculto(vista.getRoot(), "#empresa-id-interno");
            assertEquals(0, acciones.get());
            assertEquals("Empresa prueba", datos.empresa().getNombre());
            return null;
        });
    }

    @Test
    void limpiaSoloFormularioDeIncidentesYConservaFiltros() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();
            Incidente incidente = new Incidente(19L, datos.visita(), datos.persona(),
                    datos.usuario(), "NOVEDAD", GravedadIncidente.ALTA,
                    EstadoIncidente.EN_REVISION, "Descripcion", "Acciones",
                    LocalDateTime.now(), LocalDateTime.now(), null);
            IncidentesView vista = new IncidentesView();
            montar(vista.getRoot());
            vista.getFiltroVisita().setText("17");
            vista.getFiltroPersona().setText("11");
            vista.getFiltroResponsable().setText("13");
            vista.getFiltroDesde().setText("2026-11-01");
            vista.getFiltroHasta().setText("2026-11-28");
            vista.getFiltroEstado().setValue("EN_REVISION");
            vista.getTabla().getItems().setAll(incidente);
            vista.getTabla().getSelectionModel().select(0);
            vista.getJustificacion().setText("Correccion autorizada");
            AtomicInteger acciones = new AtomicInteger();
            AtomicInteger confirmaciones = new AtomicInteger();
            vista.getRegistrar().setOnAction(e -> acciones.incrementAndGet());
            vista.getActualizar().setOnAction(e -> acciones.incrementAndGet());
            vista.getRestringir().setOnAction(e -> acciones.incrementAndGet());
            vista.alConfirmar(mensaje -> confirmaciones.incrementAndGet());

            Button limpiar = boton(vista.getRoot(), "#incidente-limpiar");
            verificarOrden(limpiar, "Registrar incidente", "Guardar seguimiento",
                    "Aplicar prohibicion", "Limpiar");
            limpiar.fire();

            assertNull(vista.seleccionado());
            assertEquals(1, vista.getTabla().getItems().size());
            assertEquals("", vista.getVisitaId().getText());
            assertEquals("", vista.getTipo().getText());
            assertEquals("", vista.getFecha().getText());
            assertEquals("", vista.getJustificacion().getText());
            assertEquals("", vista.getDescripcion().getText());
            assertEquals("", vista.getAcciones().getText());
            assertEquals(GravedadIncidente.BAJA, vista.getGravedad().getValue());
            assertEquals(EstadoIncidente.ABIERTO, vista.getEstado().getValue());
            assertEquals("17", vista.getFiltroVisita().getText());
            assertEquals("11", vista.getFiltroPersona().getText());
            assertEquals("13", vista.getFiltroResponsable().getText());
            assertEquals("2026-11-01", vista.getFiltroDesde().getText());
            assertEquals("2026-11-28", vista.getFiltroHasta().getText());
            assertEquals("EN_REVISION", vista.getFiltroEstado().getValue());
            Node ids = vista.getRoot().lookup(".detalle-ids-relacionados");
            assertFalse(ids.isVisible());
            assertFalse(ids.isManaged());
            assertEquals(0, acciones.get());
            assertEquals(0, confirmaciones.get());
            assertEquals("Descripcion", incidente.getDescripcion());
            return null;
        });
    }

    @Test
    void limpiaUsuarioYConservaCatalogosSinEjecutarAcciones() throws Exception {
        ejecutarEnFx(() -> {
            Datos datos = datos();
            UsuariosView vista = new UsuariosView();
            montar(vista.getRoot());
            vista.mostrarDatos(List.of(datos.usuario()), List.of(datos.rol()),
                    List.of(datos.empresa()));
            tabla(vista.getRoot()).getSelectionModel().select(0);
            PasswordField password = (PasswordField) vista.getRoot().lookup(".password-field");
            password.setText("temporal");
            AtomicInteger acciones = new AtomicInteger();
            AtomicInteger confirmaciones = new AtomicInteger();
            vista.alCrear(acciones::incrementAndGet);
            vista.alActualizar(acciones::incrementAndGet);
            vista.alCambiarEstado(acciones::incrementAndGet);
            vista.alConfirmar(mensaje -> confirmaciones.incrementAndGet());

            Button limpiar = boton(vista.getRoot(), "#usuario-limpiar");
            verificarOrden(limpiar, "Crear usuario", "Guardar cambios", "Limpiar",
                    "Desactivar");
            limpiar.fire();

            var solicitud = vista.solicitudCrear();
            assertNull(vista.seleccionado());
            assertEquals(1, tabla(vista.getRoot()).getItems().size());
            assertEquals("", solicitud.getNombreUsuario());
            assertEquals("", solicitud.getNombres());
            assertEquals("", solicitud.getApellidos());
            assertEquals("", solicitud.getCorreo());
            assertArrayEquals(new char[0], solicitud.copiarPassword());
            assertEquals(0, solicitud.getRolId());
            assertNull(solicitud.getEmpresaId());
            verificarIdOculto(vista.getRoot(), "#usuario-id-interno");
            assertTrue(tieneBoton(vista.getRoot(), "Cambiar estado"));
            assertEquals(0, acciones.get());
            assertEquals(0, confirmaciones.get());
            assertEquals("funcionario", datos.usuario().getNombreUsuario());
            return null;
        });
    }

    private AtomicInteger observarAcciones(PersonaView vista) {
        AtomicInteger contador = new AtomicInteger();
        vista.alCrear(contador::incrementAndGet);
        vista.alActualizar(contador::incrementAndGet);
        vista.alBuscar(contador::incrementAndGet);
        vista.alConfirmar(mensaje -> contador.incrementAndGet());
        return contador;
    }

    private AtomicInteger observarAcciones(EmpresaView vista) {
        AtomicInteger contador = new AtomicInteger();
        vista.alCrear(contador::incrementAndGet);
        vista.alActualizar(contador::incrementAndGet);
        vista.alBuscar(contador::incrementAndGet);
        vista.alConfirmar(mensaje -> contador.incrementAndGet());
        return contador;
    }

    private Button boton(Parent root, String selector) {
        Button boton = (Button) root.lookup(selector);
        assertTrue(boton.getStyleClass().contains("boton-neutro"));
        return boton;
    }

    private void verificarOrden(Button referencia, String... textos) {
        Parent acciones = referencia.getParent();
        while (acciones != null && !(acciones instanceof javafx.scene.layout.HBox)) {
            acciones = acciones.getParent();
        }
        assertTrue(acciones != null);
        List<String> orden = acciones.getChildrenUnmodifiable().stream().map(nodo -> {
            if (nodo instanceof Button boton) return boton;
            return nodo instanceof Parent padre ? (Button) padre.lookup(".button") : null;
        }).filter(java.util.Objects::nonNull).map(Button::getText).toList();
        assertEquals(List.of(textos), orden);
    }

    @SuppressWarnings("unchecked")
    private <T> TableView<T> tabla(Parent root) {
        return (TableView<T>) root.lookup(".table-view");
    }

    private void verificarIdOculto(Parent root, String selector) {
        TextField id = (TextField) root.lookup(selector);
        assertEquals("", id.getText());
        assertFalse(id.getParent().isVisible());
        assertFalse(id.getParent().isManaged());
    }

    private boolean tieneEtiqueta(Parent root, String texto) {
        return root.lookupAll(".label").stream()
                .filter(Label.class::isInstance).map(Label.class::cast)
                .anyMatch(etiqueta -> texto.equals(etiqueta.getText()));
    }

    private boolean tieneBoton(Parent root, String texto) {
        return root.lookupAll(".button").stream()
                .filter(Button.class::isInstance).map(Button.class::cast)
                .anyMatch(boton -> texto.equals(boton.getText()));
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
