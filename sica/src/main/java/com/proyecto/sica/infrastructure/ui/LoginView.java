package com.proyecto.sica.infrastructure.ui;

import com.proyecto.sica.infrastructure.ui.components.FondoArquitectonico;
import com.proyecto.sica.infrastructure.ui.components.IconosSica;
import com.proyecto.sica.infrastructure.ui.components.TipoIcono;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

/** Login en dos etapas: seleccion visual del rol y autenticacion real. */
public final class LoginView {
    static final double DURACION_TRANSICION_MS = 780;
    private static final double ANCHO_REFERENCIA = 1040;
    private static final List<RolVisual> ROLES = List.of(
            new RolVisual(1, "Superusuario", "Administracion integral", "#30343B", 0, 0),
            new RolVisual(2, "Supervisor de Seguridad", "Supervision y trazabilidad",
                    "#647184", 1, 0),
            new RolVisual(3, "Guarda de Seguridad", "Control operativo", "#8E999D", 0, 1),
            new RolVisual(4, "Funcionario de Empresa", "Gestion de visitas", "#B7ADA4", 1, 1));

    private final StackPane root = new StackPane();
    private final StackPane viewport = new StackPane();
    private final StackPane rolesPanel = new StackPane();
    private final StackPane credencialesPanel = new StackPane();
    private final TextField correoField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final Label mensajeError = new Label();
    private final Label tituloAcceso = new Label();
    private final Label rolResumen = new Label();
    private final Button iniciarButton = new Button("Ingresar");
    private final Button volverButton = new Button("Volver a roles");
    private final Map<Integer, Button> carnets = new LinkedHashMap<>();
    private final AutenticadorLogin alIniciarSesion;
    private ParallelTransition transicionActual;
    private RolVisual rolSeleccionado;
    private EstadoVista estado = EstadoVista.ROLES;
    private boolean enTransicion;
    private boolean procesandoAcceso;

    public LoginView(AutenticadorLogin alIniciarSesion) {
        this.alIniciarSesion = alIniciarSesion;
        construir();
    }

    private void construir() {
        root.setId("login-root");
        root.getStyleClass().add("login-root");
        FondoArquitectonico fondo = new FondoArquitectonico();
        fondo.prefWidthProperty().bind(root.widthProperty());
        fondo.prefHeightProperty().bind(root.heightProperty());

        viewport.setId("login-viewport");
        viewport.getStyleClass().add("login-viewport");
        viewport.setMaxSize(1120, 680);
        viewport.setPrefSize(1040, 650);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(viewport.widthProperty());
        clip.heightProperty().bind(viewport.heightProperty());
        clip.setArcWidth(52);
        clip.setArcHeight(52);
        viewport.setClip(clip);

        rolesPanel.getChildren().add(crearSeleccionRoles());
        credencialesPanel.getChildren().add(crearCredenciales());
        credencialesPanel.setVisible(false);
        credencialesPanel.setOpacity(0.92);
        viewport.getChildren().addAll(rolesPanel, credencialesPanel);
        viewport.widthProperty().addListener((observable, anterior, nuevo) -> {
            if (enTransicion) return;
            double ancho = anchoMovimiento();
            rolesPanel.setTranslateX(estado == EstadoVista.ROLES ? 0 : ancho);
            credencialesPanel.setTranslateX(estado == EstadoVista.CREDENCIALES ? 0 : -ancho);
        });

        StackPane.setMargin(viewport, new Insets(24));
        root.getChildren().addAll(fondo, viewport);
        root.setOnKeyPressed(evento -> {
            if (evento.getCode() == KeyCode.ESCAPE
                    && estado == EstadoVista.CREDENCIALES && !enTransicion) {
                volverARoles();
                evento.consume();
            }
        });
    }

    private Parent crearSeleccionRoles() {
        VBox marca = crearMarca();
        GridPane cuadricula = new GridPane();
        cuadricula.setId("login-carnets");
        cuadricula.getStyleClass().add("login-carnets");
        cuadricula.setHgap(16);
        cuadricula.setVgap(16);
        ColumnConstraints primera = crearColumna();
        ColumnConstraints segunda = crearColumna();
        cuadricula.getColumnConstraints().addAll(primera, segunda);
        for (int indice = 0; indice < ROLES.size(); indice++) {
            RolVisual rol = ROLES.get(indice);
            Button carnet = crearCarnet(rol);
            carnets.put(rol.id(), carnet);
            cuadricula.add(carnet, indice % 2, indice / 2);
            GridPane.setHgrow(carnet, Priority.ALWAYS);
            GridPane.setVgrow(carnet, Priority.ALWAYS);
        }

        VBox seleccion = new VBox(18,
                texto("Selecciona tu rol para continuar", "login-instruccion"), cuadricula);
        seleccion.setAlignment(Pos.CENTER_LEFT);
        seleccion.setMaxWidth(650);
        HBox.setHgrow(seleccion, Priority.ALWAYS);

        HBox contenido = new HBox(42, marca, seleccion);
        contenido.setAlignment(Pos.CENTER);
        contenido.setPadding(new Insets(42, 48, 42, 48));
        contenido.getStyleClass().addAll("panel-login-cristal", "login-etapa-roles");
        return contenido;
    }

    private ColumnConstraints crearColumna() {
        ColumnConstraints columna = new ColumnConstraints();
        columna.setPercentWidth(50);
        columna.setHgrow(Priority.ALWAYS);
        columna.setHalignment(HPos.CENTER);
        return columna;
    }

    private VBox crearMarca() {
        Label zona = texto("ZONA ACME", "etiqueta-zona");
        Label titulo = texto("BIENVENIDO A SICA", "login-bienvenida");
        titulo.setWrapText(true);
        Label subtitulo = texto("Sistema Integrado de Control de Acceso",
                "subtitulo-login-grande");
        subtitulo.setWrapText(true);
        Label descripcion = texto("Seguridad, trazabilidad y control en un solo lugar.",
                "frase-login");
        descripcion.setWrapText(true);
        VBox marca = new VBox(15, zona, titulo, subtitulo, descripcion);
        marca.setAlignment(Pos.CENTER_LEFT);
        marca.setMaxWidth(330);
        marca.setMinWidth(260);
        return marca;
    }

    private Button crearCarnet(RolVisual rol) {
        ImageView retrato = crearRetrato(rol);
        StackPane retratoMarco = new StackPane(retrato);
        retratoMarco.getStyleClass().add("carnet-retrato");
        retratoMarco.setMinSize(104, 112);
        retratoMarco.setPrefSize(104, 112);
        retratoMarco.setMaxSize(104, 112);

        Label categoria = texto("ACCESO INSTITUCIONAL", "carnet-categoria");
        Label nombre = texto(rol.nombre(), "carnet-rol");
        nombre.setWrapText(true);
        Label funcion = texto(rol.descripcion(), "carnet-descripcion");
        funcion.setWrapText(true);
        Label codigo = texto(String.format("SICA • ROL %02d", rol.id()), "carnet-codigo");
        VBox datos = new VBox(7, categoria, nombre, funcion, crearIdentificador(codigo));
        datos.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(datos, Priority.ALWAYS);

        HBox contenido = new HBox(14, retratoMarco, datos);
        contenido.setAlignment(Pos.CENTER_LEFT);
        contenido.setPadding(new Insets(12));
        Button carnet = new Button();
        carnet.setId("login-rol-" + rol.id());
        carnet.setGraphic(contenido);
        carnet.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        carnet.setMinHeight(146);
        carnet.setPrefHeight(154);
        carnet.setStyle("-color-acento: " + rol.acento() + ";");
        carnet.getStyleClass().add("carnet-rol-boton");
        carnet.setAccessibleText("Seleccionar rol " + rol.nombre());
        carnet.setOnAction(evento -> seleccionarRol(rol.id()));
        animarHover(carnet);
        return carnet;
    }

    private Node crearIdentificador(Label codigo) {
        Node escudo = IconosSica.crear(TipoIcono.ESCUDO);
        HBox fila = new HBox(7, escudo, codigo);
        fila.setAlignment(Pos.CENTER_LEFT);
        fila.getStyleClass().add("carnet-identificador");
        return fila;
    }

    private ImageView crearRetrato(RolVisual rol) {
        Image atlas = new Image(getClass().getResourceAsStream(
                "/images/login/retratos-roles.png"));
        double anchoCelda = atlas.getWidth() / 2.0;
        double altoCelda = atlas.getHeight() / 2.0;
        ImageView vista = new ImageView(atlas);
        vista.setViewport(new Rectangle2D(rol.columnaRetrato() * anchoCelda,
                rol.filaRetrato() * altoCelda, anchoCelda, altoCelda));
        vista.setFitWidth(104);
        vista.setFitHeight(112);
        vista.setPreserveRatio(true);
        vista.setSmooth(true);
        return vista;
    }

    private Parent crearCredenciales() {
        VBox formulario = crearFormulario();
        VBox contexto = crearContextoRol();
        // El formulario queda a la derecha para ser el primer contenido que entra
        // desde el borde izquierdo durante el desplazamiento del panel completo.
        HBox contenido = new HBox(54, contexto, formulario);
        contenido.setAlignment(Pos.CENTER);
        contenido.setPadding(new Insets(46, 70, 46, 70));
        contenido.getStyleClass().addAll("panel-login-cristal", "login-etapa-credenciales");
        return contenido;
    }

    private VBox crearFormulario() {
        StackPane simbolo = new StackPane(IconosSica.crear(TipoIcono.ESCUDO));
        simbolo.getStyleClass().add("simbolo-login");
        tituloAcceso.setId("login-titulo-acceso");
        tituloAcceso.getStyleClass().add("titulo-login-acceso");
        tituloAcceso.setWrapText(true);
        Label indicacion = texto("Ingresa tus credenciales para continuar", "texto-secundario");

        correoField.setPromptText("Correo institucional");
        passwordField.setPromptText("Contraseña");
        correoField.setId("login-correo");
        passwordField.setId("login-password");
        correoField.getStyleClass().add("login-campo-interior");
        passwordField.getStyleClass().add("login-campo-interior");
        HBox correo = crearCampoConIcono(correoField, false);
        HBox password = crearCampoConIcono(passwordField, true);

        mensajeError.getStyleClass().add("mensaje-error");
        mensajeError.setVisible(false);
        mensajeError.setManaged(false);
        mensajeError.setWrapText(true);
        iniciarButton.setId("login-ingresar");
        iniciarButton.setGraphic(IconosSica.crear(TipoIcono.SALIR));
        iniciarButton.getStyleClass().add("boton-principal");
        iniciarButton.setMaxWidth(Double.MAX_VALUE);
        iniciarButton.setDefaultButton(true);
        iniciarButton.setOnAction(evento -> autenticar());
        volverButton.setId("login-volver");
        volverButton.getStyleClass().add("boton-neutro");
        volverButton.setMaxWidth(Double.MAX_VALUE);
        volverButton.setOnAction(evento -> volverARoles());

        VBox tarjeta = new VBox(12, simbolo, tituloAcceso, indicacion,
                texto("Correo institucional", "login-etiqueta-campo"), correo,
                texto("Contraseña", "login-etiqueta-campo"), password,
                mensajeError, iniciarButton, volverButton);
        tarjeta.setAlignment(Pos.CENTER_LEFT);
        tarjeta.setPadding(new Insets(32));
        tarjeta.setMinWidth(390);
        tarjeta.setPrefWidth(420);
        tarjeta.setMaxWidth(440);
        tarjeta.getStyleClass().add("tarjeta-login");
        return tarjeta;
    }

    private VBox crearContextoRol() {
        Label zona = texto("ZONA ACME", "etiqueta-zona");
        Label marca = texto("SICA", "marca-login-grande");
        rolResumen.setId("login-rol-resumen");
        rolResumen.getStyleClass().add("login-rol-resumen");
        rolResumen.setWrapText(true);
        Label detalle = texto("El rol elegido orienta esta pantalla. Tus permisos se validan "
                + "con la cuenta autenticada y la configuración de MySQL.", "frase-login");
        detalle.setWrapText(true);
        VBox contexto = new VBox(16, zona, marca,
                texto("Acceso seleccionado", "login-contexto-etiqueta"), rolResumen, detalle);
        contexto.setAlignment(Pos.CENTER_LEFT);
        contexto.setMaxWidth(410);
        HBox.setHgrow(contexto, Priority.ALWAYS);
        return contexto;
    }

    private HBox crearCampoConIcono(TextField campo, boolean iconoDerecha) {
        SVGPath icono = new SVGPath();
        icono.setContent(iconoDerecha
                ? "M7 10V7C7 4.2 9.2 2 12 2S17 4.2 17 7V10H19V22H5V10ZM9 10H15V7C15 5.3 13.7 4 12 4S9 5.3 9 7ZM11 14V18H13V14Z"
                : "M12 12C14.8 12 17 9.8 17 7S14.8 2 12 2 7 4.2 7 7 9.2 12 12 12ZM3 22V19C3 15.2 7 13 12 13S21 15.2 21 19V22Z");
        icono.getStyleClass().add("login-icono-campo");
        StackPane iconoMarco = new StackPane(icono);
        iconoMarco.setMinSize(42, 42);
        iconoMarco.setPrefSize(42, 42);
        campo.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(campo, Priority.ALWAYS);
        HBox contenedor = iconoDerecha
                ? new HBox(campo, iconoMarco) : new HBox(iconoMarco, campo);
        contenedor.setAlignment(Pos.CENTER_LEFT);
        contenedor.getStyleClass().add("login-campo-icono");
        return contenedor;
    }

    private void autenticar() {
        if (rolSeleccionado == null || enTransicion || procesandoAcceso) return;
        setProcesandoAcceso(true);
        ocultarError();
        char[] password = passwordField.getText().toCharArray();
        try {
            alIniciarSesion.autenticar(rolSeleccionado.id(), correoField.getText(), password);
        } finally {
            passwordField.clear();
        }
    }

    void seleccionarRol(int rolId) {
        if (enTransicion || estado != EstadoVista.ROLES) return;
        RolVisual rol = ROLES.stream().filter(valor -> valor.id() == rolId).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Rol visual desconocido"));
        rolSeleccionado = rol;
        carnets.values().forEach(carnet -> carnet.getStyleClass()
                .remove("carnet-rol-seleccionado"));
        carnets.get(rol.id()).getStyleClass().add("carnet-rol-seleccionado");
        tituloAcceso.setText("ACCESO — " + rol.nombre().toUpperCase());
        rolResumen.setText(rol.nombre());
        ocultarError();
        animarHaciaCredenciales();
    }

    void volverARoles() {
        if (enTransicion || estado != EstadoVista.CREDENCIALES) return;
        passwordField.clear();
        ocultarError();
        credencialesPanel.setVisible(true);
        rolesPanel.setVisible(true);
        double ancho = anchoMovimiento();
        rolesPanel.setTranslateX(ancho);
        credencialesPanel.setTranslateX(0);
        reproducirTransicion(rolesPanel, 0, credencialesPanel, -ancho, () -> {
            estado = EstadoVista.ROLES;
            credencialesPanel.setVisible(false);
            rolSeleccionado = null;
            carnets.values().forEach(carnet -> carnet.getStyleClass()
                    .remove("carnet-rol-seleccionado"));
            carnets.values().stream().findFirst().ifPresent(Button::requestFocus);
        });
    }

    private void animarHaciaCredenciales() {
        double ancho = anchoMovimiento();
        rolesPanel.setVisible(true);
        credencialesPanel.setVisible(true);
        rolesPanel.setTranslateX(0);
        credencialesPanel.setTranslateX(-ancho);
        reproducirTransicion(rolesPanel, ancho, credencialesPanel, 0, () -> {
            estado = EstadoVista.CREDENCIALES;
            rolesPanel.setVisible(false);
            correoField.requestFocus();
        });
    }

    private void reproducirTransicion(Node saliente, double destinoSaliente,
            Node entrante, double destinoEntrante, Runnable alFinalizar) {
        detenerTransicion();
        enTransicion = true;
        root.setDisable(true);
        Duration duracion = Duration.millis(DURACION_TRANSICION_MS);
        TranslateTransition moverSaliente = new TranslateTransition(duracion, saliente);
        moverSaliente.setToX(destinoSaliente);
        moverSaliente.setInterpolator(Interpolator.EASE_BOTH);
        TranslateTransition moverEntrante = new TranslateTransition(duracion, entrante);
        moverEntrante.setToX(destinoEntrante);
        moverEntrante.setInterpolator(Interpolator.EASE_BOTH);
        FadeTransition revelar = new FadeTransition(duracion, entrante);
        revelar.setFromValue(0.82);
        revelar.setToValue(1);
        revelar.setInterpolator(Interpolator.EASE_BOTH);
        transicionActual = new ParallelTransition(moverSaliente, moverEntrante, revelar);
        transicionActual.setOnFinished(evento -> {
            transicionActual = null;
            enTransicion = false;
            root.setDisable(false);
            alFinalizar.run();
        });
        transicionActual.playFromStart();
    }

    private void animarHover(Button carnet) {
        carnet.setOnMouseEntered(evento -> escalar(carnet, 1.018));
        carnet.setOnMouseExited(evento -> escalar(carnet, 1.0));
    }

    private void escalar(Node nodo, double escala) {
        ScaleTransition transicion = new ScaleTransition(Duration.millis(150), nodo);
        transicion.setToX(escala);
        transicion.setToY(escala);
        transicion.setInterpolator(Interpolator.EASE_BOTH);
        transicion.play();
    }

    private double anchoMovimiento() {
        return viewport.getWidth() > 1 ? viewport.getWidth() : ANCHO_REFERENCIA;
    }

    private Label texto(String valor, String clase) {
        Label label = new Label(valor);
        label.getStyleClass().add(clase);
        return label;
    }

    public void mostrarError(String mensaje) {
        setProcesandoAcceso(false);
        mensajeError.setText(mensaje);
        mensajeError.setManaged(true);
        mensajeError.setVisible(true);
    }

    public void ocultarError() {
        mensajeError.setManaged(false);
        mensajeError.setVisible(false);
    }

    /** Impide reenvios mientras se autentica o se presenta el acceso exitoso. */
    public void setProcesandoAcceso(boolean procesando) {
        procesandoAcceso = procesando;
        iniciarButton.setDisable(procesando);
        volverButton.setDisable(procesando);
        correoField.setDisable(procesando);
        passwordField.setDisable(procesando);
    }

    /** Detiene animaciones y borra credenciales al abandonar el login. */
    public void detener() {
        detenerTransicion();
        passwordField.clear();
        correoField.clear();
        setProcesandoAcceso(false);
        enTransicion = false;
        root.setDisable(false);
    }

    private void detenerTransicion() {
        if (transicionActual != null
                && transicionActual.getStatus() != Animation.Status.STOPPED) {
            transicionActual.stop();
        }
        transicionActual = null;
    }

    List<RolVisual> getRolesPresentados() { return ROLES; }
    boolean isFormularioVisible() { return estado == EstadoVista.CREDENCIALES; }
    boolean isEnTransicion() { return enTransicion; }
    boolean isProcesandoAcceso() { return procesandoAcceso; }
    Integer getRolSeleccionadoId() { return rolSeleccionado == null ? null : rolSeleccionado.id(); }
    TextField getCorreoField() { return correoField; }
    PasswordField getPasswordField() { return passwordField; }
    Button getIniciarButton() { return iniciarButton; }
    Button getVolverButton() { return volverButton; }
    public Parent getRoot() { return root; }

    @FunctionalInterface
    public interface AutenticadorLogin {
        void autenticar(int rolSeleccionadoId, String correo, char[] password);
    }

    record RolVisual(int id, String nombre, String descripcion, String acento,
            int columnaRetrato, int filaRetrato) { }

    private enum EstadoVista { ROLES, CREDENCIALES }
}
