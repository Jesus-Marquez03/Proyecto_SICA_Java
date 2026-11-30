package com.proyecto.sica.infrastructure.ui;

import com.proyecto.sica.application.usecase.SolicitudPersona;
import com.proyecto.sica.domain.entity.Empresa;
import com.proyecto.sica.domain.entity.Persona;
import com.proyecto.sica.domain.entity.TipoPersona;
import com.proyecto.sica.infrastructure.ui.components.RecursoFotografiaPersona;
import com.proyecto.sica.infrastructure.ui.components.EncabezadoModulo;
import com.proyecto.sica.infrastructure.ui.components.BotonAccionAnimado;
import com.proyecto.sica.infrastructure.ui.components.ComboBoxLegible;
import com.proyecto.sica.infrastructure.ui.components.TablaCopiable;
import com.proyecto.sica.infrastructure.ui.components.TipoIcono;
import java.util.List;
import java.util.function.Consumer;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Vista JavaFX para registrar, buscar y editar personas. */
public final class PersonaView {
    private final BorderPane root = new BorderPane();
    private final TableView<Persona> tabla = new TableView<>();
    private final TextField buscarDocumentoField = new TextField();
    private final ComboBox<TipoPersona> tipoPersonaCombo = new ComboBox<>();
    private final ComboBox<Empresa> empresaCombo = new ComboBox<>();
    private final TextField tipoDocumentoField = new TextField("CC");
    private final TextField numeroDocumentoField = new TextField();
    private final TextField nombresField = new TextField();
    private final TextField apellidosField = new TextField();
    private final TextField telefonoField = new TextField();
    private final TextField correoField = new TextField();
    private final TextField fotoUrlField = new TextField();
    private final Label fotoControlLabel = new Label("Foto URL");
    private final VBox fotoControlCaja = new VBox();
    private final HBox fotoEdicionCaja = new HBox(8);
    private final HBox fotoAccionesCaja = new HBox(8);
    private final Button verFotoButton = new Button("Ver foto");
    private final Button editarFotoButton = new Button("Editar foto");
    private final Button cancelarEdicionFotoButton = new Button("Cancelar");
    private final VBox contenidoTarjeta = new VBox(16);
    private final StackPane fotoOverlay = new StackPane();
    private final Region fotoOverlayFondo = new Region();
    private final StackPane fotoPreviewPanel = new StackPane();
    private final ImageView fotoPreview = new ImageView();
    private final Label fotoMensaje = new Label();
    private final ProgressIndicator fotoCargaIndicador = new ProgressIndicator();
    private final VBox fotoEstado = new VBox(10, fotoCargaIndicador, fotoMensaje);
    private final GaussianBlur desenfoqueFormulario = new GaussianBlur(0);
    private Animation animacionFoto;
    private Image fotoEnCarga;
    private final TextField idPersonaField = identificadorLectura("persona-id-interno");
    private final HBox idPersonaDetalle = new HBox(7);
    private final Label estadoLabel = new Label("Estado: nuevo registro");
    private final Button crearButton = new Button("Registrar");
    private final Button actualizarButton = new Button("Guardar cambios");
    private final Button limpiarButton = new Button("Limpiar");
    private final BotonAccionAnimado animarCrear =
            new BotonAccionAnimado(crearButton, "Registrado");
    private final BotonAccionAnimado animarActualizar =
            new BotonAccionAnimado(actualizarButton, "Cambios guardados");
    private final BotonAccionAnimado animarLimpiar =
            new BotonAccionAnimado(limpiarButton, "Limpiado");

    public PersonaView() {
        construir();
    }

    private void construir() {
        root.getStyleClass().add("modulo-root");
        buscarDocumentoField.setPromptText("Numero de documento");
        Button buscarButton = new Button("Buscar documento");
        buscarButton.getStyleClass().add("boton-neutro");
        buscarButton.setOnAction(evento -> onBuscar.run());
        HBox filtros = new HBox(10, buscarDocumentoField, buscarButton);
        filtros.getStyleClass().add("panel-filtros");
        VBox cabecera = new VBox(16,
                new EncabezadoModulo("Gestion de personas",
                        "Consulta y administra trabajadores e invitados.", TipoIcono.PERSONAS),
                filtros);

        agregarColumnaId("ID", persona -> String.valueOf(persona.getId()));
        agregarColumna("Documento", persona -> persona.getTipoDocumento()
                + " " + persona.getNumeroDocumento(), 145);
        agregarColumna("Nombre", Persona::getNombreCompleto, 220);
        agregarColumna("Tipo", persona -> persona.getTipoPersona().getNombreVisible(), 100);
        agregarColumna("Empresa", persona -> persona.getEmpresa() == null
                ? "Sin empresa" : persona.getEmpresa().getNombre(), 170);
        agregarColumna("Estado", persona -> persona.getEstadoAcceso().getNombre(), 180);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TablaCopiable.habilitar(tabla);
        tabla.getSelectionModel().selectedItemProperty().addListener(
                (observable, anterior, persona) -> cargarFormulario(persona));

        tipoPersonaCombo.setItems(FXCollections.observableArrayList(TipoPersona.values()));
        tipoPersonaCombo.setValue(TipoPersona.VISITANTE);
        empresaCombo.setPromptText("Sin empresa");
        ComboBoxLegible.configurar(tipoPersonaCombo, TipoPersona::getNombreVisible);
        ComboBoxLegible.configurar(empresaCombo, Empresa::getNombre);
        GridPane formulario = new GridPane();
        formulario.getStyleClass().add("formulario-administrativo");
        formulario.setHgap(12);
        formulario.setVgap(12);
        agregarCampo(formulario, 0, "Tipo", tipoPersonaCombo);
        agregarCampo(formulario, 1, "Empresa", empresaCombo);
        agregarCampo(formulario, 2, "Tipo documento", tipoDocumentoField);
        agregarCampo(formulario, 3, "Numero", numeroDocumentoField);
        agregarCampo(formulario, 4, "Nombres", nombresField);
        agregarCampo(formulario, 5, "Apellidos", apellidosField);
        agregarCampo(formulario, 6, "Telefono", telefonoField);
        agregarCampo(formulario, 7, "Correo", correoField);
        configurarFotografia(formulario, 8);
        estadoLabel.getStyleClass().add("estado-acceso-formulario");
        crearButton.getStyleClass().add("boton-principal");
        actualizarButton.getStyleClass().add("boton-neutro");
        limpiarButton.setId("persona-limpiar");
        limpiarButton.getStyleClass().add("boton-neutro");
        crearButton.setOnAction(evento -> onCrear.run());
        actualizarButton.setOnAction(evento -> onActualizar.run());
        limpiarButton.setOnAction(evento -> limpiarConAnimacion());
        Label tituloFormulario = new Label("Datos de la persona");
        tituloFormulario.getStyleClass().add("titulo-formulario-interno");
        configurarDetalleId(idPersonaDetalle, "ID de persona", idPersonaField);
        Region espacioTitulo = new Region();
        HBox.setHgrow(espacioTitulo, Priority.ALWAYS);
        HBox encabezadoFormulario = new HBox(10, tituloFormulario, espacioTitulo, idPersonaDetalle);
        encabezadoFormulario.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox acciones = new HBox(10, animarCrear.getContenedor(),
                animarActualizar.getContenedor(), animarLimpiar.getContenedor());
        acciones.setId("personas-acciones");
        contenidoTarjeta.getChildren().addAll(encabezadoFormulario, formulario,
                estadoLabel, acciones);
        contenidoTarjeta.setId("personas-formulario-contenido");
        contenidoTarjeta.setEffect(desenfoqueFormulario);
        configurarOverlayFotografia();
        StackPane tarjeta = new StackPane(contenidoTarjeta, fotoOverlay);
        tarjeta.setId("personas-tarjeta-formulario");
        tarjeta.getStyleClass().add("tarjeta-formulario");
        tarjeta.setPrefWidth(440);
        tarjeta.setMinWidth(410);
        tarjeta.setMaxWidth(460);

        root.setTop(cabecera);
        root.setCenter(tabla);
        root.setRight(tarjeta);
        BorderPane.setMargin(tabla, new Insets(16, 14, 0, 0));
        BorderPane.setMargin(tarjeta, new Insets(16, 0, 0, 0));
        root.sceneProperty().addListener((obs, anterior, actual) -> {
            if (anterior != null && actual == null) {
                cerrarFoto();
                detenerAnimaciones();
            }
        });
    }

    private void configurarFotografia(GridPane formulario, int fila) {
        fotoControlLabel.getStyleClass().add("etiqueta-campo");
        fotoUrlField.setId("persona-foto-url");
        fotoUrlField.getStyleClass().add("campo-formulario");
        fotoUrlField.setPromptText("https://ejemplo.com/foto.jpg");
        HBox.setHgrow(fotoUrlField, Priority.ALWAYS);
        fotoUrlField.setMaxWidth(Double.MAX_VALUE);

        verFotoButton.setId("persona-ver-foto");
        editarFotoButton.setId("persona-editar-foto");
        cancelarEdicionFotoButton.setId("persona-cancelar-edicion-foto");
        verFotoButton.getStyleClass().add("boton-neutro");
        editarFotoButton.getStyleClass().add("boton-neutro");
        cancelarEdicionFotoButton.getStyleClass().add("boton-neutro");
        verFotoButton.setOnAction(evento -> abrirFotoSeleccionada());
        editarFotoButton.setOnAction(evento -> mostrarEdicionFoto());
        cancelarEdicionFotoButton.setOnAction(evento -> mostrarModoConsultaFoto());
        fotoEdicionCaja.getChildren().addAll(fotoUrlField, cancelarEdicionFotoButton);
        fotoAccionesCaja.getChildren().addAll(verFotoButton, editarFotoButton);
        fotoControlCaja.setMaxWidth(Double.MAX_VALUE);
        formulario.addRow(fila, fotoControlLabel, fotoControlCaja);
        GridPane.setHgrow(fotoControlCaja, Priority.ALWAYS);

        fotoPreview.setFitWidth(252);
        fotoPreview.setFitHeight(252);
        fotoPreview.setPreserveRatio(true);
        fotoPreview.setSmooth(true);
        Rectangle recorteFoto = new Rectangle(252, 252);
        recorteFoto.setArcWidth(22);
        recorteFoto.setArcHeight(22);
        fotoPreview.setClip(recorteFoto);
        fotoMensaje.getStyleClass().add("foto-preview-mensaje");
        fotoMensaje.setWrapText(true);
        fotoMensaje.setMaxWidth(210);
        fotoCargaIndicador.setMaxSize(28, 28);
        fotoEstado.setAlignment(Pos.CENTER);
        Button cerrarFotoButton = new Button("×");
        cerrarFotoButton.setId("persona-cerrar-foto");
        cerrarFotoButton.setAccessibleText("Cerrar fotografia");
        cerrarFotoButton.getStyleClass().add("foto-preview-cerrar");
        cerrarFotoButton.setOnAction(evento -> cerrarFotoAnimado());
        fotoPreviewPanel.getChildren().addAll(fotoPreview, fotoEstado, cerrarFotoButton);
        fotoPreviewPanel.setId("persona-foto-preview");
        StackPane.setAlignment(cerrarFotoButton, Pos.TOP_RIGHT);
        fotoPreviewPanel.getStyleClass().add("foto-preview-persona");
        fotoPreviewPanel.setMinSize(238, 238);
        fotoPreviewPanel.setPrefSize(278, 278);
        fotoPreviewPanel.setMaxSize(286, 286);
        mostrarModoCreacionFoto();
    }

    private void configurarOverlayFotografia() {
        fotoOverlay.setId("persona-foto-overlay");
        fotoOverlay.getStyleClass().add("foto-preview-capa");
        fotoOverlayFondo.getStyleClass().add("foto-preview-capa-fondo");
        fotoOverlay.setAlignment(Pos.CENTER);
        fotoOverlay.getChildren().addAll(fotoOverlayFondo, fotoPreviewPanel);
        fotoOverlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        fotoOverlay.setVisible(false);
        fotoOverlay.setManaged(false);
    }

    private void agregarCampo(GridPane formulario, int fila, String texto,
            javafx.scene.control.Control control) {
        Label etiqueta = new Label(texto);
        etiqueta.getStyleClass().add("etiqueta-campo");
        control.getStyleClass().add("campo-formulario");
        control.setMaxWidth(Double.MAX_VALUE);
        formulario.addRow(fila, etiqueta, control);
        GridPane.setHgrow(control, javafx.scene.layout.Priority.ALWAYS);
    }

    private void agregarColumna(String titulo,
            java.util.function.Function<Persona, String> valor, double ancho) {
        TableColumn<Persona, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(dato -> new SimpleStringProperty(valor.apply(dato.getValue())));
        columna.setPrefWidth(ancho);
        tabla.getColumns().add(columna);
    }

    private void agregarColumnaId(String titulo,
            java.util.function.Function<Persona, String> valor) {
        TableColumn<Persona, String> columna = new TableColumn<>(titulo);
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

    private void cargarFormulario(Persona persona) {
        if (persona == null) return;
        cerrarFoto();
        idPersonaField.setText(String.valueOf(persona.getId()));
        idPersonaDetalle.setVisible(true); idPersonaDetalle.setManaged(true);
        tipoPersonaCombo.setValue(persona.getTipoPersona());
        empresaCombo.setValue(persona.getEmpresa());
        tipoDocumentoField.setText(persona.getTipoDocumento());
        numeroDocumentoField.setText(persona.getNumeroDocumento());
        nombresField.setText(persona.getNombres());
        apellidosField.setText(persona.getApellidos());
        telefonoField.setText(valor(persona.getTelefono()));
        correoField.setText(valor(persona.getCorreo()));
        fotoUrlField.setText(valor(persona.getFotoUrl()));
        mostrarModoConsultaFoto();
        estadoLabel.setText("Estado: " + persona.getEstadoAcceso().getNombre());
    }

    private void mostrarModoCreacionFoto() {
        fotoControlLabel.setText("Foto URL");
        cancelarEdicionFotoButton.setVisible(false);
        cancelarEdicionFotoButton.setManaged(false);
        fotoControlCaja.getChildren().setAll(fotoEdicionCaja);
    }

    private void mostrarModoConsultaFoto() {
        Persona seleccionada = getSeleccionada();
        if (seleccionada != null) {
            fotoUrlField.setText(valor(seleccionada.getFotoUrl()));
        }
        fotoControlLabel.setText("Fotografia");
        fotoControlCaja.getChildren().setAll(fotoAccionesCaja);
    }

    private void mostrarEdicionFoto() {
        cerrarFoto();
        fotoControlLabel.setText("Foto URL");
        cancelarEdicionFotoButton.setVisible(true);
        cancelarEdicionFotoButton.setManaged(true);
        fotoControlCaja.getChildren().setAll(fotoEdicionCaja);
        fotoUrlField.requestFocus();
    }

    private void abrirFotoSeleccionada() {
        Persona persona = getSeleccionada();
        if (persona == null || persona.getFotoUrl() == null
                || persona.getFotoUrl().isBlank()) {
            mostrarEstadoFoto("Sin fotografia disponible", false);
            return;
        }
        fotoPreview.setImage(null);
        mostrarEstadoFoto("Cargando fotografia...", true);
        try {
            String origen = RecursoFotografiaPersona.resolver(persona.getFotoUrl());
            Image imagen = new Image(origen, 500, 500,
                    true, true, true);
            fotoEnCarga = imagen;
            imagen.errorProperty().addListener((observable, anterior, error) -> {
                if (imagen == fotoEnCarga && error) {
                    mostrarEstadoFoto("No fue posible cargar la fotografia", false);
                }
            });
            imagen.progressProperty().addListener((observable, anterior, progreso) -> {
                if (imagen == fotoEnCarga && progreso.doubleValue() >= 1 && !imagen.isError()) {
                    fotoPreview.setImage(imagen);
                    fotoEstado.setVisible(false);
                    fotoEstado.setManaged(false);
                }
            });
            if (imagen.getProgress() >= 1 && !imagen.isError()) {
                fotoPreview.setImage(imagen);
                fotoEstado.setVisible(false);
                fotoEstado.setManaged(false);
            }
        } catch (IllegalArgumentException error) {
            mostrarEstadoFoto("No fue posible cargar la fotografia", false);
        }
    }

    private void mostrarEstadoFoto(String mensaje, boolean cargando) {
        if (!cargando) fotoEnCarga = null;
        fotoPreview.setImage(null);
        fotoMensaje.setText(mensaje);
        fotoCargaIndicador.setVisible(cargando);
        fotoCargaIndicador.setManaged(cargando);
        fotoEstado.setVisible(true);
        fotoEstado.setManaged(true);
        if (!fotoOverlay.isVisible()) mostrarFotoAnimado();
    }

    private void mostrarFotoAnimado() {
        detenerAnimacionFoto();
        fotoOverlay.setVisible(true);
        fotoOverlay.setManaged(true);
        fotoOverlayFondo.setOpacity(0);
        fotoPreviewPanel.setOpacity(0);
        fotoPreviewPanel.setScaleX(0.94);
        fotoPreviewPanel.setScaleY(0.94);
        fotoPreviewPanel.setTranslateY(10);
        desenfoqueFormulario.setRadius(0);

        FadeTransition fondo = new FadeTransition(Duration.millis(300), fotoOverlayFondo);
        fondo.setFromValue(0); fondo.setToValue(1);
        FadeTransition tarjeta = new FadeTransition(Duration.millis(300), fotoPreviewPanel);
        tarjeta.setFromValue(0); tarjeta.setToValue(1);
        ScaleTransition escala = new ScaleTransition(Duration.millis(300), fotoPreviewPanel);
        escala.setFromX(0.94); escala.setFromY(0.94);
        escala.setToX(1); escala.setToY(1);
        TranslateTransition desplazamiento = new TranslateTransition(
                Duration.millis(300), fotoPreviewPanel);
        desplazamiento.setFromY(10); desplazamiento.setToY(0);
        Timeline desenfoque = new Timeline(new KeyFrame(Duration.millis(300),
                new KeyValue(desenfoqueFormulario.radiusProperty(), 7,
                        Interpolator.EASE_BOTH)));
        ParallelTransition entrada = new ParallelTransition(
                fondo, tarjeta, escala, desplazamiento, desenfoque);
        entrada.setInterpolator(Interpolator.EASE_BOTH);
        entrada.setOnFinished(evento -> animacionFoto = null);
        animacionFoto = entrada;
        entrada.play();
    }

    private void cerrarFotoAnimado() {
        fotoEnCarga = null;
        if (!fotoOverlay.isVisible()) return;
        detenerAnimacionFoto();
        FadeTransition fondo = new FadeTransition(Duration.millis(240), fotoOverlayFondo);
        fondo.setToValue(0);
        FadeTransition tarjeta = new FadeTransition(Duration.millis(240), fotoPreviewPanel);
        tarjeta.setToValue(0);
        ScaleTransition escala = new ScaleTransition(Duration.millis(240), fotoPreviewPanel);
        escala.setToX(0.96); escala.setToY(0.96);
        TranslateTransition desplazamiento = new TranslateTransition(
                Duration.millis(240), fotoPreviewPanel);
        desplazamiento.setToY(8);
        Timeline enfoque = new Timeline(new KeyFrame(Duration.millis(240),
                new KeyValue(desenfoqueFormulario.radiusProperty(), 0,
                        Interpolator.EASE_BOTH)));
        ParallelTransition salida = new ParallelTransition(
                fondo, tarjeta, escala, desplazamiento, enfoque);
        salida.setInterpolator(Interpolator.EASE_BOTH);
        salida.setOnFinished(evento -> {
            restaurarFotoCerrada();
            animacionFoto = null;
        });
        animacionFoto = salida;
        salida.play();
    }

    private void cerrarFoto() {
        detenerAnimacionFoto();
        fotoEnCarga = null;
        restaurarFotoCerrada();
    }

    private void detenerAnimacionFoto() {
        if (animacionFoto != null) {
            animacionFoto.stop();
            animacionFoto = null;
        }
    }

    private void restaurarFotoCerrada() {
        fotoPreview.setImage(null);
        fotoMensaje.setText("");
        fotoEstado.setVisible(false);
        fotoEstado.setManaged(false);
        fotoCargaIndicador.setVisible(false);
        fotoCargaIndicador.setManaged(false);
        fotoPreviewPanel.setOpacity(1);
        fotoPreviewPanel.setScaleX(1);
        fotoPreviewPanel.setScaleY(1);
        fotoPreviewPanel.setTranslateY(0);
        fotoOverlayFondo.setOpacity(1);
        fotoOverlay.setVisible(false);
        fotoOverlay.setManaged(false);
        desenfoqueFormulario.setRadius(0);
    }

    /** Prepara el formulario para registrar una persona sin alterar la lista cargada. */
    public void limpiarFormulario() {
        cerrarFoto();
        tabla.getSelectionModel().clearSelection();
        idPersonaField.clear();
        idPersonaDetalle.setVisible(false); idPersonaDetalle.setManaged(false);
        tipoPersonaCombo.setValue(TipoPersona.VISITANTE);
        empresaCombo.setValue(null);
        tipoDocumentoField.setText("CC");
        numeroDocumentoField.clear();
        nombresField.clear();
        apellidosField.clear();
        telefonoField.clear();
        correoField.clear();
        fotoUrlField.clear();
        mostrarModoCreacionFoto();
        estadoLabel.setText("Estado: nuevo registro");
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

    private String valor(String texto) { return texto == null ? "" : texto; }
    private Runnable onCrear = () -> { };
    private Runnable onActualizar = () -> { };
    private Runnable onBuscar = () -> { };
    private Consumer<String> onConfirmacion = mensaje -> { };

    public void alCrear(Runnable accion) { onCrear = accion; }
    public void alActualizar(Runnable accion) { onActualizar = accion; }
    public void alBuscar(Runnable accion) { onBuscar = accion; }
    public void alConfirmar(Consumer<String> accion) { onConfirmacion = accion; }
    public Parent getRoot() { return root; }
    public Persona getSeleccionada() { return tabla.getSelectionModel().getSelectedItem(); }
    public String getDocumentoBusqueda() { return buscarDocumentoField.getText(); }
    public String getTipoDocumentoBusqueda() { return tipoDocumentoField.getText(); }
    public void mostrarPersonas(List<Persona> personas) {
        tabla.setItems(FXCollections.observableArrayList(personas));
    }
    public void mostrarEmpresas(List<Empresa> empresas) {
        Empresa seleccionada = empresaCombo.getValue();
        empresaCombo.setItems(FXCollections.observableArrayList(empresas));
        empresaCombo.setValue(seleccionada);
    }
    public void seleccionar(Persona persona) {
        tabla.getSelectionModel().select(persona);
        tabla.scrollTo(persona);
        cargarFormulario(persona);
    }
    public SolicitudPersona getSolicitud() {
        Empresa empresa = empresaCombo.getValue();
        return new SolicitudPersona(empresa == null ? null : empresa.getId(),
                tipoDocumentoField.getText(), numeroDocumentoField.getText(),
                nombresField.getText(), apellidosField.getText(), telefonoField.getText(),
                correoField.getText(), tipoPersonaCombo.getValue(), fotoUrlField.getText());
    }
    public void permitirCrear(boolean permitido) { crearButton.setDisable(!permitido); }
    public void permitirActualizar(boolean permitido) { actualizarButton.setDisable(!permitido); }
    public void mostrarError(String mensaje) { alerta(Alert.AlertType.ERROR, mensaje); }
    public void mostrarInformacion(String mensaje) { onConfirmacion.accept(mensaje); }
    private void alerta(Alert.AlertType tipo, String mensaje) {
        Alert alerta = new Alert(tipo, mensaje);
        alerta.setHeaderText(null);
        alerta.setTitle("SICA");
        alerta.showAndWait();
    }
}
