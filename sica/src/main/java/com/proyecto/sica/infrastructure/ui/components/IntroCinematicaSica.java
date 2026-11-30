package com.proyecto.sica.infrastructure.ui.components;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/** Introduccion decorativa binaria que se ejecuta una vez al abrir SICA. */
public final class IntroCinematicaSica extends StackPane {
    public static final double DURACION_TOTAL_MS = 8000;
    public static final double INICIO_DISPARO_MS = 850;
    public static final double INICIO_SUSPENSION_MS = 2500;
    public static final double INICIO_CAIDA_MS = 4400;
    public static final double INICIO_IDENTIDAD_MS = 6000;

    enum Fase { APARICION, DISPARO, SUSPENSION, CAIDA, IDENTIDAD, FINALIZADA }

    private final Canvas lienzo = new Canvas();
    private final VBox identidad = new VBox(3);
    private final Button omitir = new Button("Omitir intro");
    private final List<ColumnaBinaria> columnas = new ArrayList<>();
    private final List<Proyectil> proyectiles = new ArrayList<>();
    private AnimationTimer reloj;
    private FadeTransition salidaRapida;
    private Runnable alFinalizar;
    private Consumer<RuntimeException> alError;
    private long inicioNanos;
    private boolean activa;
    private boolean reproducida;
    private boolean finalizada;
    private Fase fase = Fase.APARICION;
    private double ultimoSegundo;

    public IntroCinematicaSica() {
        setId("intro-cinematica-sica");
        getStyleClass().add("intro-cinematica");
        setAlignment(Pos.CENTER);
        setMinSize(0, 0);

        lienzo.setId("intro-lienzo");
        lienzo.widthProperty().bind(widthProperty());
        lienzo.heightProperty().bind(heightProperty());
        lienzo.setMouseTransparent(true);

        Label sica = new Label("SICA");
        sica.setId("intro-titulo-sica");
        sica.getStyleClass().add("intro-titulo-sica");
        Label zona = new Label("ZONA ACME");
        zona.getStyleClass().add("intro-zona-acme");
        Label sistema = new Label("Sistema Integrado de Control de Acceso");
        sistema.getStyleClass().add("intro-subtitulo");
        identidad.setId("intro-identidad");
        identidad.setAlignment(Pos.CENTER);
        identidad.setOpacity(0);
        identidad.getChildren().addAll(sica, zona, sistema);

        omitir.setId("intro-omitir");
        omitir.getStyleClass().add("intro-omitir");
        omitir.setFocusTraversable(true);
        omitir.setAccessibleText("Omitir introduccion cinematografica");
        omitir.setOnAction(evento -> omitir());
        StackPane.setAlignment(omitir, Pos.TOP_RIGHT);
        StackPane.setMargin(omitir, new Insets(22));

        crearEscenaDeterminista();
        getChildren().addAll(lienzo, identidad, omitir);
    }

    private void crearEscenaDeterminista() {
        Random random = new Random(8126);
        for (int i = 0; i < 58; i++) {
            columnas.add(new ColumnaBinaria(random.nextDouble(), random.nextDouble(),
                    0.09 + random.nextDouble() * 0.22,
                    5 + random.nextInt(10), 0.16 + random.nextDouble() * 0.46,
                    random.nextInt(64)));
        }
        double[] alturas = {-0.11, -0.065, -0.025, 0.02, 0.055, 0.095, 0.13};
        for (int i = 0; i < alturas.length; i++) {
            proyectiles.add(new Proyectil(i % 2 == 0 ? -1 : 1, alturas[i], i));
        }
    }

    /** Inicia una sola secuencia; los errores visuales conducen al login normal. */
    public void reproducir(Runnable alFinalizar, Consumer<RuntimeException> alError) {
        if (reproducida || activa) return;
        reproducida = true;
        activa = true;
        finalizada = false;
        this.alFinalizar = alFinalizar;
        this.alError = alError;
        setVisible(true);
        setOpacity(1);
        inicioNanos = System.nanoTime();
        reloj = new AnimationTimer() {
            @Override public void handle(long ahora) {
                try {
                    double segundos = (ahora - inicioNanos) / 1_000_000_000.0;
                    mostrarFotograma(segundos);
                    if (segundos * 1000 >= DURACION_TOTAL_MS) completar();
                } catch (RuntimeException error) {
                    detenerReloj();
                    activa = false;
                    if (IntroCinematicaSica.this.alError != null) {
                        IntroCinematicaSica.this.alError.accept(error);
                    }
                }
            }
        };
        reloj.start();
    }

    /** Dibuja un instante concreto y permite generar evidencia reproducible. */
    void mostrarFotograma(double segundos) {
        ultimoSegundo = Math.max(0, segundos);
        actualizarFase(ultimoSegundo * 1000);
        double ancho = getWidth() > 1 ? getWidth() : 1366;
        double alto = getHeight() > 1 ? getHeight() : 768;
        GraphicsContext g = lienzo.getGraphicsContext2D();
        g.clearRect(0, 0, ancho, alto);
        dibujarFondo(g, ancho, alto);
        dibujarLluvia(g, ancho, alto, ultimoSegundo);
        dibujarAtacantes(g, ancho, alto);
        dibujarFigura(g, ancho, alto, ultimoSegundo);
        dibujarProyectiles(g, ancho, alto, ultimoSegundo);
        actualizarIdentidad(ultimoSegundo);
        setOpacity(calcularOpacidad(ultimoSegundo));
    }

    private void dibujarFondo(GraphicsContext g, double ancho, double alto) {
        g.setFill(Color.web("#050706"));
        g.fillRect(0, 0, ancho, alto);
        g.setFill(Color.rgb(18, 25, 22, 0.72));
        g.fillOval(ancho * 0.18, alto * 0.08, ancho * 0.64, alto * 1.12);
        g.setFill(Color.rgb(0, 0, 0, 0.48));
        g.fillRect(0, alto * 0.82, ancho, alto * 0.18);
    }

    private void dibujarLluvia(GraphicsContext g, double ancho, double alto, double tiempo) {
        double desvanecer = tiempo < 6.7 ? 1 : Math.max(0, (7.7 - tiempo));
        g.setFont(Font.font("Consolas", FontWeight.BOLD, Math.max(10, alto * 0.017)));
        g.setTextAlign(TextAlignment.CENTER);
        for (ColumnaBinaria columna : columnas) {
            double yBase = ((columna.inicioY + tiempo * columna.velocidad) % 1.32) * alto
                    - columna.longitud * alto * 0.025;
            double x = columna.x * ancho;
            for (int i = 0; i < columna.longitud; i++) {
                double brillo = columna.alpha * desvanecer * (1.0 - i / (double) columna.longitud);
                if (i == 0) brillo = Math.min(0.92, brillo + 0.35);
                g.setFill(Color.rgb(94, 255, 174, Math.max(0, brillo)));
                g.fillText(((i + columna.semilla) & 1) == 0 ? "0" : "1",
                        x, yBase + i * alto * 0.025);
            }
        }
    }

    private void dibujarAtacantes(GraphicsContext g, double ancho, double alto) {
        g.setFill(Color.rgb(10, 11, 11, 0.88));
        g.fillOval(ancho * 0.025, alto * 0.41, ancho * 0.055, alto * 0.11);
        g.fillRoundRect(ancho * 0.012, alto * 0.50, ancho * 0.09, alto * 0.28, 18, 18);
        g.fillOval(ancho * 0.92, alto * 0.41, ancho * 0.055, alto * 0.11);
        g.fillRoundRect(ancho * 0.898, alto * 0.50, ancho * 0.09, alto * 0.28, 18, 18);
    }

    private void dibujarFigura(GraphicsContext g, double ancho, double alto, double tiempo) {
        double cx = ancho * 0.5;
        double suelo = alto * 0.84;
        double escala = Math.min(ancho / 1366.0, alto / 768.0);
        double cabezaY = suelo - 430 * escala;
        g.setEffect(new GaussianBlur(8 * escala));
        g.setFill(Color.rgb(120, 255, 190, 0.14));
        g.fillOval(cx - 76 * escala, cabezaY - 12 * escala, 152 * escala, 190 * escala);
        g.setEffect(null);
        g.setFill(Color.web("#101313"));
        g.fillOval(cx - 48 * escala, cabezaY, 96 * escala, 122 * escala);
        g.fillRoundRect(cx - 116 * escala, cabezaY + 106 * escala,
                232 * escala, 330 * escala, 70 * escala, 40 * escala);
        g.setFill(Color.web("#262c2a"));
        g.fillPolygon(new double[] {cx - 116 * escala, cx - 38 * escala, cx},
                new double[] {cabezaY + 145 * escala, suelo, cabezaY + 190 * escala}, 3);
        g.fillPolygon(new double[] {cx + 116 * escala, cx + 38 * escala, cx},
                new double[] {cabezaY + 145 * escala, suelo, cabezaY + 190 * escala}, 3);

        double mano = suavizar(Math.min(1, Math.max(0, (tiempo - 1.35) / 0.8)));
        double hombroX = cx + 76 * escala;
        double hombroY = cabezaY + 165 * escala;
        double manoX = hombroX + (105 * mano + 40) * escala;
        double manoY = hombroY - (62 * mano) * escala;
        g.setStroke(Color.web("#161a19"));
        g.setLineWidth(38 * escala);
        g.strokeLine(hombroX, hombroY, manoX - 10 * escala, manoY + 22 * escala);
        g.setFill(Color.web("#b8b8b4"));
        g.fillOval(manoX - 18 * escala, manoY - 23 * escala, 40 * escala, 54 * escala);
        g.setStroke(Color.web("#d9d9d4"));
        g.setLineWidth(5 * escala);
        for (int i = 0; i < 4; i++) {
            g.strokeLine(manoX + (i - 1.5) * 8 * escala, manoY,
                    manoX + (i - 1.5) * 9 * escala, manoY - 35 * escala);
        }

        g.setFill(Color.rgb(190, 255, 220, 0.55));
        g.setFont(Font.font("Consolas", FontWeight.BOLD, Math.max(9, 11 * escala)));
        for (int i = 0; i < 24; i++) {
            double angulo = i * 2.399;
            double radio = (34 + (i % 6) * 18) * escala;
            g.fillText((i & 1) == 0 ? "0" : "1",
                    cx + Math.cos(angulo) * radio,
                    cabezaY + 220 * escala + Math.sin(angulo) * radio * 1.55);
        }
    }

    private void dibujarProyectiles(GraphicsContext g, double ancho, double alto,
            double tiempo) {
        double escala = Math.min(ancho / 1366.0, alto / 768.0);
        for (int i = 0; i < proyectiles.size(); i++) {
            Proyectil p = proyectiles.get(i);
            double x = posicionX(p, tiempo, ancho);
            double y = posicionY(p, tiempo, alto);
            double direccion = p.lado < 0 ? 1 : -1;
            g.setStroke(Color.rgb(215, 255, 230, 0.20));
            g.setLineWidth(3 * escala);
            g.strokeLine(x - direccion * 68 * escala, y, x, y);
            g.setEffect(new GaussianBlur(5 * escala));
            g.setFill(Color.rgb(210, 255, 230, 0.28));
            g.fillOval(x - 13 * escala, y - 7 * escala, 26 * escala, 14 * escala);
            g.setEffect(null);
            g.setFill(Color.web("#d9dad8"));
            g.fillRoundRect(x - 8 * escala, y - 3 * escala,
                    16 * escala, 6 * escala, 4, 4);
            if (tiempo >= 4.45) {
                g.setFill(Color.rgb(105, 255, 174, 0.56));
                g.setFont(Font.font("Consolas", Math.max(8, 10 * escala)));
                g.fillText(((i + (int) (tiempo * 8)) & 1) == 0 ? "0" : "1",
                        x + direccion * 15 * escala, y - 12 * escala);
            }
        }
    }

    double posicionX(Proyectil p, double tiempo, double ancho) {
        double centro = ancho * 0.5;
        double inicio = p.lado < 0 ? -ancho * 0.05 : ancho * 1.05;
        double parada = centro + p.lado * (85 + p.indice * 13);
        if (tiempo <= 0.85) return inicio;
        if (tiempo >= 2.5) return parada;
        double avance = suavizar((tiempo - 0.85) / 1.65);
        return inicio + (parada - inicio) * avance;
    }

    double posicionY(Proyectil p, double tiempo, double alto) {
        double inicial = alto * (0.48 + p.altura);
        if (tiempo <= 4.4) return inicial;
        double caida = Math.min(1, (tiempo - 4.4) / 1.55);
        return inicial + (alto * 0.84 - inicial) * caida * caida;
    }

    private void actualizarIdentidad(double tiempo) {
        double alpha = tiempo < 6 ? 0 : Math.min(1, (tiempo - 6) / 0.65);
        if (tiempo > 7.45) alpha *= Math.max(0, (8 - tiempo) / 0.55);
        identidad.setOpacity(alpha);
        identidad.setScaleX(0.92 + alpha * 0.08);
        identidad.setScaleY(0.92 + alpha * 0.08);
    }

    private double calcularOpacidad(double tiempo) {
        if (tiempo < 0.45) return Math.min(1, tiempo / 0.45);
        if (tiempo > 7.5) return Math.max(0, (8 - tiempo) / 0.5);
        return 1;
    }

    private void actualizarFase(double ms) {
        if (ms >= DURACION_TOTAL_MS) fase = Fase.FINALIZADA;
        else if (ms >= INICIO_IDENTIDAD_MS) fase = Fase.IDENTIDAD;
        else if (ms >= INICIO_CAIDA_MS) fase = Fase.CAIDA;
        else if (ms >= INICIO_SUSPENSION_MS) fase = Fase.SUSPENSION;
        else if (ms >= INICIO_DISPARO_MS) fase = Fase.DISPARO;
        else fase = Fase.APARICION;
    }

    private double suavizar(double valor) {
        double t = Math.max(0, Math.min(1, valor));
        return t * t * (3 - 2 * t);
    }

    private void omitir() {
        if (!activa || finalizada) return;
        detenerReloj();
        activa = false;
        if (salidaRapida != null) salidaRapida.stop();
        salidaRapida = new FadeTransition(Duration.millis(220), this);
        salidaRapida.setFromValue(getOpacity());
        salidaRapida.setToValue(0);
        salidaRapida.setOnFinished(evento -> completar());
        salidaRapida.playFromStart();
    }

    private void completar() {
        if (finalizada) return;
        finalizada = true;
        activa = false;
        fase = Fase.FINALIZADA;
        detenerReloj();
        setVisible(false);
        if (alFinalizar != null) alFinalizar.run();
    }

    private void detenerReloj() {
        if (reloj != null) reloj.stop();
        reloj = null;
    }

    /** Detiene y libera las animaciones sin disparar la navegacion. */
    public void detener() {
        detenerReloj();
        if (salidaRapida != null) salidaRapida.stop();
        salidaRapida = null;
        activa = false;
    }

    public boolean estaActiva() { return activa; }
    public boolean fueReproducida() { return reproducida; }
    Fase getFase() { return fase; }
    double getUltimoSegundo() { return ultimoSegundo; }
    List<Proyectil> getProyectiles() { return proyectiles; }

    record ColumnaBinaria(double x, double inicioY, double velocidad, int longitud,
            double alpha, int semilla) { }
    record Proyectil(int lado, double altura, int indice) { }
}
