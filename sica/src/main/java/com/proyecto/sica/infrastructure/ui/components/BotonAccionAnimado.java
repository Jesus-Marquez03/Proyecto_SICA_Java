package com.proyecto.sica.infrastructure.ui.components;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Arc;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.util.Duration;

/**
 * Representacion animada de un boton existente. El contenedor reserva su espacio
 * normal para que la contraccion visual no desplace los controles vecinos.
 */
public final class BotonAccionAnimado {
    private static final Duration CONTRACCION = Duration.millis(220);
    private static final Duration DIBUJO_CHECK = Duration.millis(320);
    private static final Duration EXPANSION = Duration.millis(280);
    private static final Duration PERMANENCIA = Duration.millis(1250);
    private static final Duration RESTAURACION = Duration.millis(220);
    private static final double LONGITUD_CHECK = 23;
    private static final double ESCALA_CHECK = 0.60;
    private static final double TAMANO_CAJA_CHECK = 12;
    private static final double SEPARACION_CONFIRMACION = 5;

    private final Button boton;
    private final String mensajeExito;
    private final StackPane contenedor;
    private final Arc carga = new Arc(0, 0, 10, 10, 35, 270);
    private final SVGPath check = new SVGPath();
    private final SVGPath checkFinal = new SVGPath();
    private final Label mensaje = new Label();
    private final Label mensajeSinCheck = new Label();
    private final StackPane cajaCheck;
    private final StackPane cajaCheckFinal;
    private final HBox confirmacion;

    private Animation ciclo;
    private RotateTransition rotacion;
    private boolean activo;
    private boolean exitoPendiente;
    private boolean deshabilitadoAntes;
    private boolean mouseTransparenteAntes;
    private double minWidthOriginal;
    private double prefWidthOriginal;
    private double maxWidthOriginal;
    private double minHeightOriginal;
    private double prefHeightOriginal;
    private double maxHeightOriginal;
    private double anchoNormal;
    private double altoNormal;
    private String textoNormal;
    private Node graficoNormal;

    public BotonAccionAnimado(Button boton, String mensajeExito) {
        this.boton = boton;
        this.mensajeExito = mensajeExito;
        boton.getProperties().put("sica.animacion.accion", this);
        boton.getProperties().put("sica.animacion.mensaje", mensajeExito);

        carga.setType(ArcType.OPEN);
        carga.setFill(null);
        carga.setStrokeWidth(2.4);
        carga.setStrokeLineCap(StrokeLineCap.ROUND);
        carga.getStyleClass().add("boton-accion-carga");

        check.setContent("M4 12L9 17L20 6");
        check.setFill(null);
        check.setStrokeWidth(2.8);
        check.setStrokeLineCap(StrokeLineCap.ROUND);
        check.getStyleClass().add("boton-accion-check");
        check.getStrokeDashArray().setAll(LONGITUD_CHECK, LONGITUD_CHECK);
        cajaCheck = crearCajaCheck(check);

        checkFinal.setContent(check.getContent());
        checkFinal.setFill(null);
        checkFinal.setStrokeWidth(check.getStrokeWidth());
        checkFinal.setStrokeLineCap(StrokeLineCap.ROUND);
        checkFinal.getStyleClass().add("boton-accion-check");
        cajaCheckFinal = crearCajaCheck(checkFinal);

        mensaje.setText(mensajeExito);
        mensaje.getStyleClass().add("boton-accion-mensaje");
        mensajeSinCheck.setText(mensajeExito);
        mensajeSinCheck.getStyleClass().add("boton-accion-mensaje");
        confirmacion = new HBox(SEPARACION_CONFIRMACION, cajaCheckFinal, mensaje);
        confirmacion.setAlignment(Pos.CENTER);

        contenedor = new StackPane(boton);
        contenedor.setAlignment(Pos.CENTER);
        contenedor.getStyleClass().add("contenedor-boton-animado");
    }

    public StackPane getContenedor() {
        return contenedor;
    }

    /** Inicia la contraccion y evita que la misma accion se ejecute dos veces. */
    public boolean iniciar() {
        if (activo || boton.isDisabled()) return false;
        detenerAnimaciones();
        guardarEstadoNormal();
        activo = true;
        exitoPendiente = false;
        boton.getStyleClass().addAll("boton-accion-en-proceso", "boton-accion-circular");
        boton.setText("");
        boton.setGraphic(null);
        boton.setDisable(true);
        boton.setMouseTransparent(true);

        double diametro = altoNormal;
        Timeline contraccion = animarAncho(anchoNormal, diametro, CONTRACCION);
        contraccion.setOnFinished(evento -> {
            mostrarCarga();
            if (exitoPendiente) reproducirExito();
        });
        ciclo = contraccion;
        contraccion.playFromStart();
        return true;
    }

    /** Solicita la confirmacion; si la contraccion sigue activa, espera a que termine. */
    public void confirmarExito() {
        if (!activo) return;
        exitoPendiente = true;
        if (rotacion != null) reproducirExito();
    }

    /** Cancela la carga sin mostrar check ni mensaje de exito. */
    public void cancelar() {
        if (!activo) return;
        restaurar();
    }

    /** Detiene el ciclo al retirar la vista o cerrar la sesion. */
    public void detener() {
        if (activo) restaurar();
        else detenerAnimaciones();
    }

    public boolean isActivo() {
        return activo;
    }

    public String getMensajeExito() {
        return mensajeExito;
    }

    private void guardarEstadoNormal() {
        anchoNormal = Math.max(boton.getWidth(), boton.prefWidth(-1));
        altoNormal = Math.max(boton.getHeight(), boton.prefHeight(anchoNormal));
        anchoNormal = Math.max(anchoNormal, altoNormal);
        minWidthOriginal = boton.getMinWidth();
        prefWidthOriginal = boton.getPrefWidth();
        maxWidthOriginal = boton.getMaxWidth();
        minHeightOriginal = boton.getMinHeight();
        prefHeightOriginal = boton.getPrefHeight();
        maxHeightOriginal = boton.getMaxHeight();
        deshabilitadoAntes = boton.isDisabled();
        mouseTransparenteAntes = boton.isMouseTransparent();
        textoNormal = boton.getText();
        graficoNormal = boton.getGraphic();
        Font fuenteNormal = boton.getFont();
        mensaje.setFont(fuenteNormal);
        mensajeSinCheck.setFont(fuenteNormal);

        double anchoReservado = Math.max(contenedor.getWidth(), anchoNormal);
        contenedor.setMinSize(anchoReservado, altoNormal);
        contenedor.setPrefSize(anchoReservado, altoNormal);
        contenedor.setMaxSize(anchoReservado, altoNormal);
        fijarAlto(altoNormal);
        fijarAncho(anchoNormal);
    }

    private void mostrarCarga() {
        if (!activo) return;
        boton.setGraphic(carga);
        rotacion = new RotateTransition(Duration.millis(760), carga);
        rotacion.setByAngle(360);
        rotacion.setCycleCount(Animation.INDEFINITE);
        rotacion.setInterpolator(Interpolator.LINEAR);
        rotacion.playFromStart();
        ciclo = rotacion;
    }

    private void reproducirExito() {
        if (!activo || !exitoPendiente) return;
        exitoPendiente = false;
        if (rotacion != null) {
            rotacion.stop();
            rotacion = null;
        }
        check.setStrokeDashOffset(LONGITUD_CHECK);
        mensaje.setOpacity(0);
        mensajeSinCheck.setOpacity(0);
        boton.setGraphic(cajaCheck);

        Timeline dibujo = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(check.strokeDashOffsetProperty(), LONGITUD_CHECK)),
                new KeyFrame(DIBUJO_CHECK,
                        new KeyValue(check.strokeDashOffsetProperty(), 0,
                                Interpolator.EASE_BOTH)));

        double anchoFinal = calcularAnchoFinal();
        Node contenidoFinal = contenidoConfirmacion(anchoFinal);
        Timeline expansion = animarAncho(altoNormal, anchoFinal, EXPANSION);
        expansion.setOnFinished(evento -> {
            boton.setGraphic(contenidoFinal);
            mensaje.setOpacity(1);
            mensajeSinCheck.setOpacity(1);
        });

        PauseTransition pausa = new PauseTransition(PERMANENCIA);
        Timeline regreso = animarAncho(anchoFinal, anchoNormal, RESTAURACION);
        regreso.setOnFinished(evento -> restaurar());
        ciclo = new SequentialTransition(dibujo, expansion, pausa, regreso);
        ciclo.playFromStart();
    }

    private double calcularAnchoFinal() {
        // La expansion recupera exactamente el ancho reservado originalmente.
        // El contenedor exterior evita que se muevan los botones vecinos.
        return anchoNormal;
    }

    private Node contenidoConfirmacion(double anchoDisponible) {
        double anchoConCheck = medirMensaje() + TAMANO_CAJA_CHECK
                + SEPARACION_CONFIRMACION;
        return anchoConCheck <= anchoDisponible ? confirmacion : mensajeSinCheck;
    }

    private double medirMensaje() {
        Text medicion = new Text(mensajeExito);
        medicion.setFont(mensaje.getFont());
        return medicion.getLayoutBounds().getWidth();
    }

    private StackPane crearCajaCheck(SVGPath figura) {
        figura.setScaleX(ESCALA_CHECK);
        figura.setScaleY(ESCALA_CHECK);
        StackPane caja = new StackPane(figura);
        caja.setAlignment(Pos.CENTER);
        caja.setMinSize(TAMANO_CAJA_CHECK, TAMANO_CAJA_CHECK);
        caja.setPrefSize(TAMANO_CAJA_CHECK, TAMANO_CAJA_CHECK);
        caja.setMaxSize(TAMANO_CAJA_CHECK, TAMANO_CAJA_CHECK);
        return caja;
    }

    private Timeline animarAncho(double desde, double hasta, Duration duracion) {
        return new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(boton.minWidthProperty(), desde),
                        new KeyValue(boton.prefWidthProperty(), desde),
                        new KeyValue(boton.maxWidthProperty(), desde)),
                new KeyFrame(duracion,
                        new KeyValue(boton.minWidthProperty(), hasta, Interpolator.EASE_BOTH),
                        new KeyValue(boton.prefWidthProperty(), hasta, Interpolator.EASE_BOTH),
                        new KeyValue(boton.maxWidthProperty(), hasta, Interpolator.EASE_BOTH)));
    }

    private void fijarAncho(double ancho) {
        boton.setMinWidth(ancho);
        boton.setPrefWidth(ancho);
        boton.setMaxWidth(ancho);
    }

    private void fijarAlto(double alto) {
        boton.setMinHeight(alto);
        boton.setPrefHeight(alto);
        boton.setMaxHeight(alto);
    }

    private void restaurar() {
        detenerAnimaciones();
        boton.setText(textoNormal);
        boton.setGraphic(graficoNormal);
        boton.getStyleClass().removeAll("boton-accion-en-proceso", "boton-accion-circular");
        boton.setMinWidth(minWidthOriginal);
        boton.setPrefWidth(prefWidthOriginal);
        boton.setMaxWidth(maxWidthOriginal);
        boton.setMinHeight(minHeightOriginal);
        boton.setPrefHeight(prefHeightOriginal);
        boton.setMaxHeight(maxHeightOriginal);
        boton.setDisable(deshabilitadoAntes);
        boton.setMouseTransparent(mouseTransparenteAntes);
        contenedor.setMinSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        contenedor.setPrefSize(Region.USE_COMPUTED_SIZE, Region.USE_COMPUTED_SIZE);
        contenedor.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        activo = false;
        exitoPendiente = false;
    }

    private void detenerAnimaciones() {
        if (ciclo != null) {
            ciclo.stop();
            ciclo = null;
        }
        if (rotacion != null) {
            rotacion.stop();
            rotacion = null;
        }
    }
}
