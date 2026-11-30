package com.proyecto.sica.infrastructure.ui;

import com.proyecto.sica.application.usecase.SolicitudActualizarUsuario;
import com.proyecto.sica.application.usecase.SolicitudCrearUsuario;
import com.proyecto.sica.domain.entity.Empresa;
import com.proyecto.sica.domain.entity.Rol;
import com.proyecto.sica.domain.entity.Usuario;
import com.proyecto.sica.infrastructure.ui.components.EncabezadoModulo;
import com.proyecto.sica.infrastructure.ui.components.BotonAccionAnimado;
import com.proyecto.sica.infrastructure.ui.components.ComboBoxLegible;
import com.proyecto.sica.infrastructure.ui.components.TablaCopiable;
import com.proyecto.sica.infrastructure.ui.components.TipoIcono;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Administracion funcional de usuarios, roles y estado de acceso al sistema. */
public final class UsuariosView {
    private final VBox root = new VBox(18);
    private final TableView<Usuario> tabla = new TableView<>();
    private final TextField usuario = new TextField();
    private final TextField idUsuario = new TextField();
    private final HBox idUsuarioDetalle = new HBox(7);
    private final TextField nombres = new TextField();
    private final TextField apellidos = new TextField();
    private final TextField correo = new TextField();
    private final PasswordField password = new PasswordField();
    private final ComboBox<Rol> rol = new ComboBox<>();
    private final ComboBox<Empresa> empresa = new ComboBox<>();
    private final TextArea permisos = new TextArea();
    private final Button crear = new Button("Crear usuario");
    private final Button actualizar = new Button("Guardar cambios");
    private final Button limpiar = new Button("Limpiar");
    private final Button cambiarEstado = new Button("Cambiar estado");
    private final BotonAccionAnimado animarCrear =
            new BotonAccionAnimado(crear, "Usuario creado");
    private final BotonAccionAnimado animarActualizar =
            new BotonAccionAnimado(actualizar, "Cambios guardados");
    private final BotonAccionAnimado animarLimpiar =
            new BotonAccionAnimado(limpiar, "Limpiado");
    private final BotonAccionAnimado animarEstado =
            new BotonAccionAnimado(cambiarEstado, "Estado cambiado");
    private final Label estado = new Label();
    private Consumer<String> onConfirmacion = mensaje -> { };

    public UsuariosView() { construir(); }

    private void construir() {
        root.getStyleClass().add("contenido-modulo-final");
        root.setPadding(new Insets(24, 28, 30, 28));
        root.getChildren().add(new EncabezadoModulo("Usuarios y roles",
                "Administra cuentas sin eliminar el historial de auditoria.", TipoIcono.USUARIOS));
        configurarTabla();
        VBox tablaCaja = tarjeta("Usuarios registrados", tabla);
        GridPane formulario = formulario();
        VBox formularioCaja = tarjeta("Datos del usuario", formulario);
        HBox detalleId = crearDetalleId();
        formularioCaja.getChildren().add(1, detalleId);
        HBox botonesAccion = new HBox(7, animarCrear.getContenedor(),
                animarActualizar.getContenedor(), animarLimpiar.getContenedor(),
                animarEstado.getContenedor());
        botonesAccion.setId("usuarios-botones-accion");
        FlowPane acciones = new FlowPane(9, 6, botonesAccion, estado);
        acciones.setId("usuarios-acciones");
        acciones.setAlignment(Pos.CENTER_LEFT);
        formularioCaja.getChildren().add(acciones);
        HBox cuerpo = new HBox(14, tablaCaja, formularioCaja);
        cuerpo.setId("usuarios-contenido");
        tablaCaja.setId("usuarios-tarjeta-listado");
        formularioCaja.setId("usuarios-tarjeta-formulario");
        HBox.setHgrow(tablaCaja, Priority.ALWAYS);
        HBox.setHgrow(formularioCaja, Priority.ALWAYS);
        tablaCaja.setMinWidth(440); tablaCaja.setMaxWidth(Double.MAX_VALUE);
        formularioCaja.setMinWidth(480); formularioCaja.setMaxWidth(Double.MAX_VALUE);
        tablaCaja.prefWidthProperty().bind(Bindings.max(0,
                cuerpo.widthProperty().subtract(14)).multiply(0.44));
        formularioCaja.prefWidthProperty().bind(Bindings.max(0,
                cuerpo.widthProperty().subtract(14)).multiply(0.56));
        root.getChildren().add(cuerpo);

        crear.getStyleClass().add("boton-principal");
        actualizar.getStyleClass().add("boton-neutro");
        limpiar.setId("usuario-limpiar");
        limpiar.getStyleClass().add("boton-neutro");
        limpiar.setOnAction(evento -> limpiarConAnimacion());
        cambiarEstado.getStyleClass().add("boton-neutro");
        permisos.getStyleClass().add("permisos-consulta");
        permisos.setEditable(false);
        permisos.setWrapText(true);
        permisos.setPrefRowCount(4);
        password.setPromptText("Solo es obligatoria al crear");
        ComboBoxLegible.configurar(rol, Rol::getNombre);
        ComboBoxLegible.configurar(empresa, Empresa::getNombre);
        tabla.getSelectionModel().selectedItemProperty().addListener(
                (obs, anterior, seleccionado) -> mostrarSeleccion(seleccionado));
        rol.valueProperty().addListener((obs, anterior, seleccionado) -> mostrarPermisos(seleccionado));
        root.sceneProperty().addListener((obs, anterior, actual) -> {
            if (anterior != null && actual == null) detenerAnimaciones();
        });
    }

    private void configurarTabla() {
        tabla.setId("usuarios-tabla");
        TableColumn<Usuario, String> id = columna("ID", u -> String.valueOf(u.getId()));
        TableColumn<Usuario, String> nombreUsuario = columna("Usuario", Usuario::getNombreUsuario);
        TableColumn<Usuario, String> nombre = columna("Nombre", Usuario::getNombreCompleto);
        TableColumn<Usuario, String> correoColumna = columna("Correo", Usuario::getCorreo);
        TableColumn<Usuario, String> rolColumna = columna("Rol", u -> u.getRol().getNombre());
        TableColumn<Usuario, String> estadoColumna =
                columna("Estado", u -> u.isActivo() ? "Activo" : "Inactivo");
        id.setMinWidth(40); nombreUsuario.setMinWidth(60); nombre.setMinWidth(75);
        correoColumna.setMinWidth(90); rolColumna.setMinWidth(75);
        estadoColumna.setMinWidth(50);
        tabla.getColumns().addAll(id, nombreUsuario, nombre, correoColumna,
                rolColumna, estadoColumna);
        ajustarColumnasTabla(0.08, 0.16, 0.21, 0.25, 0.19, 0.11);
        tabla.setMinHeight(520);
        TablaCopiable.habilitar(tabla);
    }

    private void ajustarColumnasTabla(double... proporciones) {
        tabla.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
        for (int indice = 0; indice < proporciones.length; indice++) {
            TableColumn<?, ?> columna = tabla.getColumns().get(indice);
            columna.setResizable(false);
            columna.prefWidthProperty().bind(Bindings.max(0,
                    tabla.widthProperty().subtract(18)).multiply(proporciones[indice]));
        }
    }

    private HBox crearDetalleId() {
        Label etiqueta = new Label("ID de usuario:");
        etiqueta.getStyleClass().add("etiqueta-campo");
        idUsuario.setId("usuario-id-interno");
        idUsuario.setEditable(false); idUsuario.setPrefWidth(72);
        idUsuario.getStyleClass().add("campo-id-interno");
        idUsuarioDetalle.getChildren().addAll(etiqueta, idUsuario);
        idUsuarioDetalle.setAlignment(Pos.CENTER_LEFT);
        idUsuarioDetalle.setVisible(false); idUsuarioDetalle.setManaged(false);
        return idUsuarioDetalle;
    }

    private TableColumn<Usuario, String> columna(String titulo,
            java.util.function.Function<Usuario, String> valor) {
        TableColumn<Usuario, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(valor.apply(d.getValue())));
        return columna;
    }

    private GridPane formulario() {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("formulario-administrativo");
        grid.setHgap(12);
        grid.setVgap(9);
        subtitulo(grid, 0, "IDENTIFICACI\u00D3N DEL USUARIO");
        agregar(grid, 1, "Nombre de usuario", usuario);
        subtitulo(grid, 2, "INFORMACI\u00D3N PERSONAL");
        agregar(grid, 3, "Nombres", nombres);
        agregar(grid, 4, "Apellidos", apellidos);
        agregar(grid, 5, "Correo", correo);
        subtitulo(grid, 6, "DATOS DE ACCESO");
        agregar(grid, 7, "Contrasena inicial", password);
        subtitulo(grid, 8, "ROL Y EMPRESA");
        agregar(grid, 9, "Rol", rol);
        agregar(grid, 10, "Empresa", empresa);
        subtitulo(grid, 11, "PERMISOS CONSULTABLES");
        agregar(grid, 12, "Permisos del rol", permisos);
        return grid;
    }

    private void subtitulo(GridPane grid, int fila, String texto) {
        Label subtitulo = new Label(texto);
        subtitulo.getStyleClass().add("subtitulo-formulario");
        subtitulo.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(subtitulo, Priority.ALWAYS);
        grid.add(subtitulo, 0, fila, 2, 1);
    }

    private void agregar(GridPane grid, int fila, String texto, javafx.scene.Node campo) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("etiqueta-campo");
        grid.add(etiqueta, 0, fila);
        grid.add(campo, 1, fila);
        GridPane.setHgrow(campo, Priority.ALWAYS);
        if (campo instanceof javafx.scene.control.Control control) {
            control.setMaxWidth(Double.MAX_VALUE);
            control.getStyleClass().add("campo-formulario");
        }
    }

    private VBox tarjeta(String titulo, javafx.scene.Node contenido) {
        Label etiqueta = new Label(titulo);
        etiqueta.getStyleClass().add("titulo-tarjeta");
        VBox caja = new VBox(12, etiqueta, contenido);
        caja.getStyleClass().addAll("tarjeta-bento", "tarjeta-administrativa");
        return caja;
    }

    private void mostrarSeleccion(Usuario seleccionado) {
        if (seleccionado == null) return;
        idUsuario.setText(String.valueOf(seleccionado.getId()));
        idUsuarioDetalle.setVisible(true); idUsuarioDetalle.setManaged(true);
        usuario.setText(seleccionado.getNombreUsuario());
        nombres.setText(seleccionado.getNombres());
        apellidos.setText(seleccionado.getApellidos());
        correo.setText(seleccionado.getCorreo());
        rol.getItems().stream().filter(r -> r.getId() == seleccionado.getRol().getId())
                .findFirst().ifPresent(rol::setValue);
        empresa.getItems().stream().filter(e -> e.getId().equals(seleccionado.getEmpresaId()))
                .findFirst().ifPresentOrElse(empresa::setValue, () -> empresa.setValue(null));
        password.clear();
        cambiarEstado.setText(seleccionado.isActivo() ? "Desactivar" : "Activar");
    }

    private void mostrarPermisos(Rol seleccionado) {
        permisos.setText(seleccionado == null ? "" : seleccionado.getPermisos().stream()
                .map(p -> p.getCodigo()).sorted().collect(Collectors.joining("\n")));
    }

    /** Prepara una cuenta nueva y conserva los roles y empresas ya cargados. */
    public void limpiarFormulario() {
        tabla.getSelectionModel().clearSelection();
        idUsuario.clear();
        idUsuarioDetalle.setVisible(false); idUsuarioDetalle.setManaged(false);
        usuario.clear();
        nombres.clear();
        apellidos.clear();
        correo.clear();
        password.clear();
        rol.setValue(null);
        empresa.setValue(null);
        permisos.clear();
        cambiarEstado.setText("Cambiar estado");
        estado.setText("");
    }

    private void limpiarConAnimacion() {
        if (!iniciar(animarLimpiar)) return;
        try {
            limpiarFormulario();
            animarLimpiar.confirmarExito();
        } catch (RuntimeException error) {
            animarLimpiar.cancelar();
            this.error(error.getMessage() == null ? "No fue posible limpiar" : error.getMessage());
        }
    }

    private boolean iniciar(BotonAccionAnimado animacion) {
        if (animarCrear.isActivo() || animarActualizar.isActivo()
                || animarLimpiar.isActivo() || animarEstado.isActivo()) return false;
        return animacion.iniciar();
    }

    public boolean iniciarCreacion() { return iniciar(animarCrear); }
    public void confirmarCreacion() { animarCrear.confirmarExito(); }
    public void fallarCreacion() { animarCrear.cancelar(); }
    public boolean iniciarActualizacion() { return iniciar(animarActualizar); }
    public void confirmarActualizacion() { animarActualizar.confirmarExito(); }
    public void fallarActualizacion() { animarActualizar.cancelar(); }
    public boolean iniciarCambioEstado() { return iniciar(animarEstado); }
    public void confirmarCambioEstado() { animarEstado.confirmarExito(); }
    public void fallarCambioEstado() { animarEstado.cancelar(); }
    public void detenerAnimaciones() {
        animarCrear.detener(); animarActualizar.detener();
        animarLimpiar.detener(); animarEstado.detener();
    }

    public void mostrarDatos(List<Usuario> usuarios, List<Rol> roles, List<Empresa> empresas) {
        tabla.setItems(FXCollections.observableArrayList(usuarios));
        rol.setItems(FXCollections.observableArrayList(roles));
        empresa.setItems(FXCollections.observableArrayList(empresas));
        estado.setText("Datos actualizados");
        habilitar(true);
    }

    public SolicitudCrearUsuario solicitudCrear() {
        Rol rolSeleccionado = rol.getValue();
        Empresa empresaSeleccionada = empresa.getValue();
        return new SolicitudCrearUsuario(usuario.getText(), password.getText().toCharArray(),
                nombres.getText(), apellidos.getText(), correo.getText(),
                rolSeleccionado == null ? 0 : rolSeleccionado.getId(),
                empresaSeleccionada == null ? null : empresaSeleccionada.getId());
    }

    public SolicitudActualizarUsuario solicitudActualizar() {
        Usuario seleccionado = seleccionado();
        Rol rolSeleccionado = rol.getValue();
        Empresa empresaSeleccionada = empresa.getValue();
        return new SolicitudActualizarUsuario(seleccionado == null ? 0 : seleccionado.getId(),
                usuario.getText(), nombres.getText(), apellidos.getText(), correo.getText(),
                rolSeleccionado == null ? 0 : rolSeleccionado.getId(),
                empresaSeleccionada == null ? null : empresaSeleccionada.getId());
    }

    public Usuario seleccionado() { return tabla.getSelectionModel().getSelectedItem(); }
    public void alCrear(Runnable accion) { crear.setOnAction(e -> accion.run()); }
    public void alActualizar(Runnable accion) { actualizar.setOnAction(e -> accion.run()); }
    public void alCambiarEstado(Runnable accion) { cambiarEstado.setOnAction(e -> accion.run()); }
    public void alConfirmar(Consumer<String> accion) { onConfirmacion = accion; }
    public void mostrarConfirmacion(String mensaje) { onConfirmacion.accept(mensaje); }
    public void permitir(boolean puedeCrear, boolean puedeActualizar, boolean puedeEstado) {
        crear.setVisible(puedeCrear); crear.setManaged(puedeCrear);
        actualizar.setVisible(puedeActualizar); actualizar.setManaged(puedeActualizar);
        cambiarEstado.setVisible(puedeEstado); cambiarEstado.setManaged(puedeEstado);
    }
    public void cargando() { estado.setText("Consultando..."); habilitar(false); }
    public void error(String mensaje) { estado.setText(mensaje); habilitar(true); }
    private void habilitar(boolean valor) {
        crear.setDisable(!valor || animarCrear.isActivo());
        actualizar.setDisable(!valor || animarActualizar.isActivo());
        cambiarEstado.setDisable(!valor || animarEstado.isActivo());
    }
    public Parent getRoot() { return root; }
}
