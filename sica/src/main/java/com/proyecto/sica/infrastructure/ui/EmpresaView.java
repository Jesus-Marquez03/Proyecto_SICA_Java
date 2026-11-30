package com.proyecto.sica.infrastructure.ui;

import com.proyecto.sica.application.usecase.SolicitudEmpresa;
import com.proyecto.sica.domain.entity.Empresa;
import com.proyecto.sica.infrastructure.ui.components.EncabezadoModulo;
import com.proyecto.sica.infrastructure.ui.components.BotonAccionAnimado;
import com.proyecto.sica.infrastructure.ui.components.TablaCopiable;
import com.proyecto.sica.infrastructure.ui.components.TipoIcono;
import java.util.List;
import java.util.function.Consumer;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Vista de empresas. Solo captura datos y muestra resultados. */
public final class EmpresaView {
    private final BorderPane root = new BorderPane();
    private final TableView<Empresa> tabla = new TableView<>();
    private final TextField buscarField = new TextField();
    private final TextField nitField = new TextField();
    private final TextField nombreField = new TextField();
    private final TextField direccionField = new TextField();
    private final TextField telefonoField = new TextField();
    private final TextField correoField = new TextField();
    private final TextField idEmpresaField = identificadorLectura("empresa-id-interno");
    private final HBox idEmpresaDetalle = new HBox(7);
    private final Button crearButton = new Button("Registrar");
    private final Button actualizarButton = new Button("Guardar cambios");
    private final Button limpiarButton = new Button("Limpiar");
    private final BotonAccionAnimado animarCrear =
            new BotonAccionAnimado(crearButton, "Registrado");
    private final BotonAccionAnimado animarActualizar =
            new BotonAccionAnimado(actualizarButton, "Cambios guardados");
    private final BotonAccionAnimado animarLimpiar =
            new BotonAccionAnimado(limpiarButton, "Limpiado");

    public EmpresaView() {
        construir();
    }

    private void construir() {
        root.getStyleClass().add("modulo-root");
        buscarField.setPromptText("Buscar por nombre");
        Button buscarButton = new Button("Buscar");
        buscarButton.getStyleClass().add("boton-neutro");
        buscarButton.setOnAction(evento -> onBuscar.run());
        HBox filtros = new HBox(10, buscarField, buscarButton);
        filtros.getStyleClass().add("panel-filtros");
        VBox cabecera = new VBox(16,
                new EncabezadoModulo("Gestion de empresas",
                        "Administra las empresas registradas en Zona Acme.", TipoIcono.EMPRESAS),
                filtros);

        agregarColumnaId("ID", empresa -> String.valueOf(empresa.getId()));
        agregarColumna("NIT", empresa -> empresa.getNit(), 120);
        agregarColumna("Nombre", empresa -> empresa.getNombre(), 220);
        agregarColumna("Telefono", empresa -> valor(empresa.getTelefono()), 130);
        agregarColumna("Correo", empresa -> valor(empresa.getCorreo()), 210);
        tabla.setId("empresas-tabla");
        tabla.setMinWidth(620);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TablaCopiable.habilitar(tabla);
        tabla.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, empresa) -> cargarFormulario(empresa));

        GridPane formulario = new GridPane();
        formulario.getStyleClass().add("formulario-administrativo");
        formulario.setHgap(12);
        formulario.setVgap(13);
        agregarCampo(formulario, 0, "NIT", nitField);
        agregarCampo(formulario, 1, "Nombre", nombreField);
        agregarCampo(formulario, 2, "Direccion", direccionField);
        agregarCampo(formulario, 3, "Telefono", telefonoField);
        agregarCampo(formulario, 4, "Correo", correoField);
        crearButton.getStyleClass().add("boton-principal");
        actualizarButton.getStyleClass().add("boton-neutro");
        limpiarButton.setId("empresa-limpiar");
        limpiarButton.getStyleClass().add("boton-neutro");
        crearButton.setOnAction(evento -> onCrear.run());
        actualizarButton.setOnAction(evento -> onActualizar.run());
        limpiarButton.setOnAction(evento -> limpiarConAnimacion());
        HBox acciones = new HBox(10, animarCrear.getContenedor(),
                animarActualizar.getContenedor(), animarLimpiar.getContenedor());
        acciones.setId("empresas-acciones");
        crearButton.setMinWidth(Region.USE_PREF_SIZE);
        actualizarButton.setMinWidth(Region.USE_PREF_SIZE);
        limpiarButton.setMinWidth(Region.USE_PREF_SIZE);
        Label tituloFormulario = new Label("Datos de la empresa");
        tituloFormulario.getStyleClass().add("titulo-formulario-interno");
        configurarDetalleId(idEmpresaDetalle, "ID de empresa", idEmpresaField);
        Region espacioTitulo = new Region();
        HBox.setHgrow(espacioTitulo, Priority.ALWAYS);
        HBox encabezadoFormulario = new HBox(10, tituloFormulario, espacioTitulo, idEmpresaDetalle);
        encabezadoFormulario.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        VBox tarjeta = new VBox(17, encabezadoFormulario, formulario, acciones);
        tarjeta.setId("empresas-tarjeta-formulario");
        tarjeta.getStyleClass().add("tarjeta-formulario");
        tarjeta.setPrefWidth(430);
        tarjeta.setMinWidth(410);
        tarjeta.setMaxWidth(450);

        root.setTop(cabecera);
        root.setCenter(tabla);
        root.setRight(tarjeta);
        BorderPane.setMargin(tabla, new Insets(16, 14, 0, 0));
        BorderPane.setMargin(tarjeta, new Insets(16, 0, 0, 0));
        root.sceneProperty().addListener((obs, anterior, actual) -> {
            if (anterior != null && actual == null) detenerAnimaciones();
        });
    }

    private void agregarCampo(GridPane formulario, int fila, String texto, TextField campo) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("etiqueta-campo");
        campo.getStyleClass().add("campo-formulario");
        campo.setMaxWidth(Double.MAX_VALUE);
        formulario.addRow(fila, etiqueta, campo);
        GridPane.setHgrow(campo, javafx.scene.layout.Priority.ALWAYS);
    }

    private void agregarColumna(String titulo,
            java.util.function.Function<Empresa, String> valor, double ancho) {
        TableColumn<Empresa, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(dato -> new SimpleStringProperty(valor.apply(dato.getValue())));
        columna.setPrefWidth(ancho);
        tabla.getColumns().add(columna);
    }

    private void agregarColumnaId(String titulo,
            java.util.function.Function<Empresa, String> valor) {
        TableColumn<Empresa, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(dato -> new SimpleStringProperty(valor.apply(dato.getValue())));
        columna.setMinWidth(44); columna.setPrefWidth(54); columna.setMaxWidth(64);
        tabla.getColumns().add(columna);
    }

    private TextField identificadorLectura(String id) {
        TextField campo = new TextField();
        campo.setId(id); campo.setEditable(false); campo.setPrefWidth(72);
        campo.getStyleClass().add("campo-id-interno");
        return campo;
    }

    private void configurarDetalleId(HBox contenedor, String texto, TextField campo) {
        Label etiqueta = new Label(texto + ":");
        etiqueta.getStyleClass().add("etiqueta-campo");
        contenedor.getChildren().addAll(etiqueta, campo);
        contenedor.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        contenedor.setVisible(false); contenedor.setManaged(false);
    }

    private String valor(String texto) { return texto == null ? "" : texto; }

    private void cargarFormulario(Empresa empresa) {
        if (empresa == null) return;
        idEmpresaField.setText(String.valueOf(empresa.getId()));
        idEmpresaDetalle.setVisible(true); idEmpresaDetalle.setManaged(true);
        nitField.setText(empresa.getNit());
        nombreField.setText(empresa.getNombre());
        direccionField.setText(valor(empresa.getDireccion()));
        telefonoField.setText(valor(empresa.getTelefono()));
        correoField.setText(valor(empresa.getCorreo()));
    }

    /** Prepara el formulario para registrar una empresa sin alterar la lista cargada. */
    public void limpiarFormulario() {
        tabla.getSelectionModel().clearSelection();
        idEmpresaField.clear();
        idEmpresaDetalle.setVisible(false); idEmpresaDetalle.setManaged(false);
        nitField.clear();
        nombreField.clear();
        direccionField.clear();
        telefonoField.clear();
        correoField.clear();
    }

    private void limpiarConAnimacion() {
        if (!iniciar(animarLimpiar)) return;
        try {
            limpiarFormulario();
            animarLimpiar.confirmarExito();
        } catch (RuntimeException error) {
            animarLimpiar.cancelar();
            mostrarError(error.getMessage() == null ? "No fue posible limpiar" : error.getMessage());
        }
    }

    private boolean iniciar(BotonAccionAnimado animacion) {
        if (animarCrear.isActivo() || animarActualizar.isActivo() || animarLimpiar.isActivo()) {
            return false;
        }
        return animacion.iniciar();
    }

    public boolean iniciarRegistro() { return iniciar(animarCrear); }
    public void confirmarRegistro() { animarCrear.confirmarExito(); }
    public void fallarRegistro() { animarCrear.cancelar(); }
    public boolean iniciarActualizacion() { return iniciar(animarActualizar); }
    public void confirmarActualizacion() { animarActualizar.confirmarExito(); }
    public void fallarActualizacion() { animarActualizar.cancelar(); }
    public void detenerAnimaciones() {
        animarCrear.detener(); animarActualizar.detener(); animarLimpiar.detener();
    }

    private Runnable onCrear = () -> { };
    private Runnable onActualizar = () -> { };
    private Runnable onBuscar = () -> { };
    private Consumer<String> onConfirmacion = mensaje -> { };

    public void alCrear(Runnable accion) { onCrear = accion; }
    public void alActualizar(Runnable accion) { onActualizar = accion; }
    public void alBuscar(Runnable accion) { onBuscar = accion; }
    public void alConfirmar(Consumer<String> accion) { onConfirmacion = accion; }
    public Parent getRoot() { return root; }
    public Empresa getSeleccionada() { return tabla.getSelectionModel().getSelectedItem(); }
    public String getTextoBusqueda() { return buscarField.getText(); }
    public SolicitudEmpresa getSolicitud() {
        return new SolicitudEmpresa(nitField.getText(), nombreField.getText(),
                direccionField.getText(), telefonoField.getText(), correoField.getText());
    }
    public void mostrarEmpresas(List<Empresa> empresas) {
        tabla.setItems(FXCollections.observableArrayList(empresas));
    }
    public void permitirCrear(boolean permitido) { crearButton.setDisable(!permitido); }
    public void permitirActualizar(boolean permitido) { actualizarButton.setDisable(!permitido); }
    public void mostrarError(String mensaje) { mostrarAlerta(Alert.AlertType.ERROR, "Error", mensaje); }
    public void mostrarInformacion(String mensaje) {
        onConfirmacion.accept(mensaje);
    }
    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setHeaderText(null);
        alerta.setTitle(titulo);
        alerta.showAndWait();
    }
}
