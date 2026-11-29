package com.proyecto.sica.infrastructure.ui.components;

import java.util.List;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** Transicion visual posterior a una autenticacion confirmada. */
public final class TransicionAccesoSica extends StackPane {
    public static final double DURACION_PUNTOS_MS = 3000;
    public static final double DURACION_CONTRASTE_MS = 180;
    public static final double DURACION_EXPANSION_MS = 820;
    public static final double DURACION_ESPERA_MS = 80;
    public static final double DURACION_REVELADO_MS = 450;
    public static final double DURACION_TOTAL_MS = DURACION_PUNTOS_MS
            + DURACION_CONTRASTE_MS + DURACION_EXPANSION_MS
            + DURACION_ESPERA_MS + DURACION_REVELADO_MS;

    private final StackPane grupoPuntos = new StackPane();
    private final List<Circle> puntos = List.of(new Circle(14), new Circle(14),
            new Circle(14), new Circle(14));
    private final Rectangle contraste = new Rectangle();
    private final Circle cortinaCircular = new Circle(1, Color.WHITE);
    private final double factorDuracion;
    private SequentialTransition ciclo;
    private boolean dashboardPreparado;

    public TransicionAccesoSica() {
        this(1);
    }

    TransicionAccesoSica(double factorDuracion) {
        this.factorDuracion = factorDuracion;
        setAlignment(Pos.CENTER);
        setStyle("-fx-background-color: #F4F4F4;");
        setOpacity(0);
        setVisible(false);
        setPickOnBounds(true);

        contraste.setFill(Color.web("#111111"));
        contraste.setOpacity(0);
        contraste.widthProperty().bind(widthProperty());
        contraste.heightProperty().bind(heightProperty());

        grupoPuntos.setMinSize(320, 100);
        grupoPuntos.setPrefSize(320, 100);
        grupoPuntos.setMaxSize(320, 100);
        double[] posiciones = {-90, -30, 30, 90};
        for (int indice = 0; indice < puntos.size(); indice++) {
            Circle punto = puntos.get(indice);
            punto.setFill(Color.web("#111111"));
            punto.setTranslateX(posiciones[indice]);
        }
        grupoPuntos.getChildren().addAll(puntos);

        cortinaCircular.setVisible(false);
        cortinaCircular.setScaleX(0);
        cortinaCircular.setScaleY(0);
        getChildren().addAll(contraste, grupoPuntos, cortinaCircular);
    }

    /** Ejecuta una sola secuencia y sustituye cualquier ciclo anterior. */
    public void reproducir(Runnable alCubrir, Runnable alFinalizar,
            java.util.function.Consumer<RuntimeException> alError) {
        detener();
        prepararEstadoInicial();
        setVisible(true);
        setOpacity(1);

        Timeline movimiento = crearMovimientoPuntos();
        ParallelTransition prepararExpansion = crearPreparacionExpansion();
        ScaleTransition expansion = crearExpansionCircular();
        expansion.setOnFinished(evento -> {
            try {
                alCubrir.run();
                dashboardPreparado = true;
            } catch (RuntimeException error) {
                detener();
                alError.accept(error);
            }
        });
        PauseTransition espera = new PauseTransition(duracion(DURACION_ESPERA_MS));
        FadeTransition revelado = new FadeTransition(duracion(DURACION_REVELADO_MS), this);
        revelado.setFromValue(1);
        revelado.setToValue(0);
        revelado.setInterpolator(Interpolator.EASE_BOTH);

        ciclo = new SequentialTransition(movimiento, prepararExpansion, expansion,
                espera, revelado);
        ciclo.setOnFinished(evento -> {
            if (!dashboardPreparado) return;
            setVisible(false);
            ciclo = null;
            alFinalizar.run();
        });
        ciclo.playFromStart();
    }

    Timeline crearMovimientoPuntos() {
        double[] inicio = {-90, -30, 30, 90};
        double[] cruceUno = {45, 85, -85, -45};
        double[] cruceDos = {90, 25, -25, -90};
        Timeline linea = new Timeline();
        for (int indice = 0; indice < puntos.size(); indice++) {
            Circle punto = puntos.get(indice);
            double escalaGrande = indice % 2 == 0 ? 1.34 : 1.12;
            linea.getKeyFrames().addAll(
                    fotograma(0, punto, inicio[indice], 1),
                    fotograma(760, punto, cruceUno[indice], escalaGrande),
                    fotograma(1450, punto, cruceDos[indice], indice == 1 ? 1.42 : 1),
                    fotograma(2180, punto, cruceUno[3 - indice], escalaGrande),
                    fotograma(DURACION_PUNTOS_MS, punto, inicio[indice], 1));
        }
        return linea;
    }

    private KeyFrame fotograma(double milisegundos, Circle punto, double posicion,
            double escala) {
        return new KeyFrame(duracion(milisegundos),
                new KeyValue(punto.translateXProperty(), posicion, Interpolator.EASE_BOTH),
                new KeyValue(punto.scaleXProperty(), escala, Interpolator.EASE_BOTH),
                new KeyValue(punto.scaleYProperty(), escala, Interpolator.EASE_BOTH));
    }

    private ParallelTransition crearPreparacionExpansion() {
        FadeTransition ocultarPuntos = new FadeTransition(duracion(DURACION_CONTRASTE_MS),
                grupoPuntos);
        ocultarPuntos.setFromValue(1);
        ocultarPuntos.setToValue(0);
        FadeTransition mostrarContraste = new FadeTransition(duracion(DURACION_CONTRASTE_MS),
                contraste);
        mostrarContraste.setFromValue(0);
        mostrarContraste.setToValue(0.14);
        ocultarPuntos.setInterpolator(Interpolator.EASE_BOTH);
        mostrarContraste.setInterpolator(Interpolator.EASE_BOTH);
        return new ParallelTransition(ocultarPuntos, mostrarContraste);
    }

    private ScaleTransition crearExpansionCircular() {
        cortinaCircular.setVisible(true);
        double radio = calcularRadioCobertura(getWidth(), getHeight());
        ScaleTransition expansion = new ScaleTransition(duracion(DURACION_EXPANSION_MS),
                cortinaCircular);
        expansion.setFromX(0);
        expansion.setFromY(0);
        expansion.setToX(radio);
        expansion.setToY(radio);
        expansion.setInterpolator(Interpolator.EASE_BOTH);
        return expansion;
    }

    private void prepararEstadoInicial() {
        dashboardPreparado = false;
        setOpacity(1);
        grupoPuntos.setOpacity(1);
        contraste.setOpacity(0);
        cortinaCircular.setVisible(false);
        cortinaCircular.setScaleX(0);
        cortinaCircular.setScaleY(0);
        double[] posiciones = {-90, -30, 30, 90};
        for (int indice = 0; indice < puntos.size(); indice++) {
            puntos.get(indice).setTranslateX(posiciones[indice]);
            puntos.get(indice).setScaleX(1);
            puntos.get(indice).setScaleY(1);
        }
    }

    /** Radio minimo que cubre las cuatro esquinas desde el centro. */
    double calcularRadioCobertura(double ancho, double alto) {
        return Math.hypot(ancho / 2.0, alto / 2.0) + 4;
    }

    private Duration duracion(double milisegundos) {
        return Duration.millis(milisegundos * factorDuracion);
    }

    public boolean estaActiva() {
        return ciclo != null && ciclo.getStatus() != Animation.Status.STOPPED;
    }

    public void detener() {
        if (ciclo != null) ciclo.stop();
        ciclo = null;
        dashboardPreparado = false;
        setVisible(false);
        setOpacity(0);
        grupoPuntos.setOpacity(1);
        contraste.setOpacity(0);
        cortinaCircular.setVisible(false);
        cortinaCircular.setScaleX(0);
        cortinaCircular.setScaleY(0);
    }

    List<Circle> getPuntos() { return puntos; }
    Circle getCortinaCircular() { return cortinaCircular; }
}
