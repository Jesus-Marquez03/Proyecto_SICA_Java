package com.proyecto.sica.infrastructure.ui.components;

import java.io.IOException;
import java.io.InputStream;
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
import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

/** Introduccion cinematografica binaria que se ejecuta una vez al abrir SICA. */
public final class IntroCinematicaSica extends StackPane {
    public static final double DURACION_TOTAL_MS = 9000;
    public static final double INICIO_DISPARO_MS = 1050;
    public static final double INICIO_ELEVACION_BRAZO_MS = 1900;
    public static final double INICIO_SUSPENSION_MS = 2850;
    public static final double INICIO_CAIDA_MS = 4950;
    public static final double INICIO_IDENTIDAD_MS = 6750;

    private static final String RUTA_ESCENARIO = "/images/intro/escenario-seguridad.png";
    private static final String RUTA_GUARDIAN = "/images/intro/guardian-binario.png";
    private static final String RUTA_GUARDIAN_REPOSO =
            "/images/intro/guardian-brazos-abajo.png";
    private static final double SEGUNDO_DISPARO = INICIO_DISPARO_MS / 1000.0;
    private static final double SEGUNDO_SUSPENSION = INICIO_SUSPENSION_MS / 1000.0;
    private static final double SEGUNDO_CAIDA = INICIO_CAIDA_MS / 1000.0;
    private static final double SEGUNDO_IDENTIDAD = INICIO_IDENTIDAD_MS / 1000.0;

    enum Fase { APARICION, DISPARO, SUSPENSION, CAIDA, IDENTIDAD, FINALIZADA }

    private final Canvas lienzo = new Canvas();
    private final VBox identidad = new VBox(3);
    private final Button omitir = new Button("Omitir intro");
    private final List<ColumnaBinaria> columnas = new ArrayList<>();
    private final List<Particula> particulas = new ArrayList<>();
    private final List<Proyectil> proyectiles = new ArrayList<>();
    private final Image escenario;
    private final Image guardian;
    private final Image guardianReposo;
    private final Image guardianBase;
    private final Image brazoReposo;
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
        escenario = cargarImagen(RUTA_ESCENARIO);
        guardian = cargarImagen(RUTA_GUARDIAN);
        guardianReposo = cargarImagen(RUTA_GUARDIAN_REPOSO);
        Image[] capasBrazo = prepararCapasBrazo();
        guardianBase = capasBrazo[0];
        brazoReposo = capasBrazo[1];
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

    private Image cargarImagen(String ruta) {
        try (InputStream entrada = getClass().getResourceAsStream(ruta)) {
            if (entrada == null) throw new IllegalStateException("No se encontro " + ruta);
            Image imagen = new Image(entrada);
            if (imagen.isError()) throw new IllegalStateException("No se pudo cargar " + ruta,
                    imagen.getException());
            return imagen;
        } catch (IOException error) {
            throw new IllegalStateException("No se pudo cerrar el recurso " + ruta, error);
        }
    }

    private void crearEscenaDeterminista() {
        Random random = new Random(8126);
        for (int i = 0; i < 42; i++) {
            columnas.add(new ColumnaBinaria(random.nextDouble(), random.nextDouble(),
                    0.055 + random.nextDouble() * 0.15, 5 + random.nextInt(10),
                    0.08 + random.nextDouble() * 0.26, random.nextInt(64),
                    0.55 + random.nextDouble() * 0.7));
        }
        for (int i = 0; i < 56; i++) {
            particulas.add(new Particula(random.nextDouble(), random.nextDouble(),
                    0.012 + random.nextDouble() * 0.035,
                    0.6 + random.nextDouble() * 2.0, random.nextDouble() * Math.PI * 2));
        }
        double[] alturas = {-0.12, -0.075, -0.035, 0.005, 0.045, 0.085, 0.125};
        for (int i = 0; i < alturas.length; i++) {
            proyectiles.add(new Proyectil(i % 2 == 0 ? -1 : 1, alturas[i], i));
        }
    }

    /** Separa el brazo relajado para poder rotarlo desde el hombro sin mover el cuerpo. */
    private Image[] prepararCapasBrazo() {
        int ancho = (int) guardianReposo.getWidth();
        int alto = (int) guardianReposo.getHeight();
        WritableImage base = new WritableImage(ancho, alto);
        WritableImage brazo = new WritableImage(ancho, alto);
        PixelReader reposo = guardianReposo.getPixelReader();
        PixelReader levantado = guardian.getPixelReader();
        PixelWriter escritorBase = base.getPixelWriter();
        PixelWriter escritorBrazo = brazo.getPixelWriter();
        double[] poligonoX = {604, 660, 710, 735, 758, 770, 744, 690, 642, 615};
        double[] poligonoY = {250, 238, 282, 410, 585, 755, 818, 828, 710, 470};
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                int pixelReposo = reposo.getArgb(x, y);
                if (!dentroPoligono(x, y, poligonoX, poligonoY)) {
                    escritorBase.setArgb(x, y, pixelReposo);
                    continue;
                }
                escritorBrazo.setArgb(x, y, pixelReposo);
                int pixelLevantado = levantado.getArgb(x, y);
                escritorBase.setArgb(x, y, x < 700 ? pixelLevantado : 0x00000000);
            }
        }
        return new Image[] {base, brazo};
    }

    private boolean dentroPoligono(double x, double y, double[] puntosX, double[] puntosY) {
        boolean dentro = false;
        for (int i = 0, j = puntosX.length - 1; i < puntosX.length; j = i++) {
            boolean cruza = (puntosY[i] > y) != (puntosY[j] > y)
                    && x < (puntosX[j] - puntosX[i]) * (y - puntosY[i])
                    / (puntosY[j] - puntosY[i]) + puntosX[i];
            if (cruza) dentro = !dentro;
        }
        return dentro;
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
        Camara camara = calcularCamara(ultimoSegundo, ancho, alto);
        dibujarEscenario(g, ancho, alto, camara);
        dibujarAtmosfera(g, ancho, alto, ultimoSegundo);
        dibujarLluvia(g, ancho, alto, ultimoSegundo, camara);
        dibujarDestellosLaterales(g, ancho, alto, ultimoSegundo);
        dibujarGuardian(g, ancho, alto, ultimoSegundo, camara);
        dibujarProyectiles(g, ancho, alto, ultimoSegundo, camara);
        dibujarConvergenciaIdentidad(g, ancho, alto, ultimoSegundo);
        dibujarVineta(g, ancho, alto, ultimoSegundo);
        actualizarIdentidad(ultimoSegundo);
        setOpacity(calcularOpacidad(ultimoSegundo));
    }

    private Camara calcularCamara(double tiempo, double ancho, double alto) {
        double aproximacion = suavizar(rango(tiempo, 2.25, 3.55));
        double seguimiento = suavizar(rango(tiempo, 4.95, 6.15));
        double regreso = suavizar(rango(tiempo, 6.1, 6.8));
        double zoom = 1 + aproximacion * 0.165 - seguimiento * 0.025
                - regreso * 0.14;
        double desplazamientoX = -ancho * 0.055 * aproximacion * (1 - regreso);
        double desplazamientoY = alto * (0.09 * aproximacion * (1 - seguimiento)
                + 0.035 * seguimiento * (1 - regreso));
        return new Camara(zoom, desplazamientoX, desplazamientoY);
    }

    private void dibujarEscenario(GraphicsContext g, double ancho, double alto, Camara camara) {
        double escalaBase = Math.max(ancho / escenario.getWidth(), alto / escenario.getHeight());
        double anchoImagen = escenario.getWidth() * escalaBase * camara.zoom;
        double altoImagen = escenario.getHeight() * escalaBase * camara.zoom;
        double x = (ancho - anchoImagen) / 2 + camara.x;
        double y = (alto - altoImagen) / 2 + camara.y * 0.38;
        g.drawImage(escenario, x, y, anchoImagen, altoImagen);
        LinearGradient profundidad = new LinearGradient(0, 0, 0, 1, true,
                CycleMethod.NO_CYCLE, new Stop(0, Color.rgb(0, 0, 0, 0.10)),
                new Stop(0.58, Color.TRANSPARENT),
                new Stop(1, Color.rgb(0, 0, 0, 0.55)));
        g.setFill(profundidad);
        g.fillRect(0, 0, ancho, alto);
    }

    private void dibujarAtmosfera(GraphicsContext g, double ancho, double alto, double tiempo) {
        g.setEffect(new GaussianBlur(alto * 0.018));
        for (Particula p : particulas) {
            double x = p.x * ancho + Math.sin(tiempo * p.velocidad + p.fase) * ancho * 0.012;
            double y = ((p.y - tiempo * p.velocidad * 0.015 + 1.1) % 1.1) * alto;
            double alpha = 0.09 + 0.11 * (0.5 + 0.5 * Math.sin(tiempo + p.fase));
            g.setFill(Color.rgb(188, 240, 222, alpha));
            g.fillOval(x, y, p.radio * 2.4, p.radio * 2.4);
        }
        g.setEffect(null);
        RadialGradient niebla = new RadialGradient(0, 0, ancho * 0.5, alto * 0.72,
                ancho * 0.48, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(204, 224, 218, 0.10)),
                new Stop(1, Color.TRANSPARENT));
        g.setFill(niebla);
        g.fillOval(ancho * 0.05, alto * 0.48, ancho * 0.9, alto * 0.54);
    }

    private void dibujarLluvia(GraphicsContext g, double ancho, double alto,
            double tiempo, Camara camara) {
        double desvanecer = tiempo < 6.45 ? 1 : Math.max(0, 1 - (tiempo - 6.45) / 1.1);
        g.setTextAlign(TextAlignment.CENTER);
        for (ColumnaBinaria columna : columnas) {
            double x = ((columna.x - 0.5) * camara.zoom + 0.5) * ancho + camara.x * 0.25;
            double yBase = ((columna.inicioY + tiempo * columna.velocidad) % 1.28) * alto
                    - columna.longitud * alto * 0.022;
            double tamano = Math.max(9, alto * 0.014 * columna.escala);
            g.setFont(Font.font("Consolas", FontWeight.BOLD, tamano));
            for (int i = 0; i < columna.longitud; i++) {
                double brillo = columna.alpha * desvanecer
                        * (1.0 - i / (double) columna.longitud);
                if (i == 0) brillo = Math.min(0.72, brillo + 0.24);
                g.setFill(Color.rgb(96, 240, 172, Math.max(0, brillo)));
                g.fillText(((i + columna.semilla) & 1) == 0 ? "0" : "1",
                        x, yBase + i * alto * 0.022);
            }
        }
    }

    private void dibujarDestellosLaterales(GraphicsContext g, double ancho,
            double alto, double tiempo) {
        double intensidad = Math.sin(Math.PI * rango(tiempo, 1.05, 1.48));
        if (intensidad <= 0) return;
        g.setEffect(new GaussianBlur(18));
        g.setFill(Color.rgb(255, 211, 136, 0.45 * intensidad));
        g.fillOval(-ancho * 0.025, alto * 0.42, ancho * 0.09, alto * 0.13);
        g.fillOval(ancho * 0.935, alto * 0.37, ancho * 0.09, alto * 0.13);
        g.setEffect(null);
    }

    private void dibujarGuardian(GraphicsContext g, double ancho, double alto,
            double tiempo, Camara camara) {
        double altoBase = alto * 0.91;
        double escalaImagen = altoBase / guardian.getHeight() * camara.zoom;
        double anchoImagen = guardian.getWidth() * escalaImagen;
        double altoImagen = guardian.getHeight() * escalaImagen;
        double x = ancho * 0.5 - anchoImagen * 0.5 + camara.x;
        double y = alto * 0.91 - altoImagen + camara.y;

        g.setEffect(new GaussianBlur(18));
        g.setFill(Color.rgb(0, 0, 0, 0.56));
        g.fillOval(x + anchoImagen * 0.16, alto * 0.855 + camara.y,
                anchoImagen * 0.72, alto * 0.075);
        g.setEffect(null);
        double elevacionBrazo = progresoBrazo(tiempo);
        double mezclaPoseFinal = suavizar(rango(elevacionBrazo, 0.82, 1));
        g.setGlobalAlpha(1 - mezclaPoseFinal);
        g.drawImage(guardianBase, x, y, anchoImagen, altoImagen);
        double hombroX = x + anchoImagen * (660.0 / 1024.0);
        double hombroY = y + altoImagen * (260.0 / 1536.0);
        g.save();
        g.translate(hombroX, hombroY);
        g.rotate(-126 * elevacionBrazo);
        double escalaBrazo = 1 - 0.70 * elevacionBrazo;
        g.scale(escalaBrazo, escalaBrazo);
        g.translate(-hombroX, -hombroY);
        g.drawImage(brazoReposo, x, y, anchoImagen, altoImagen);
        g.restore();
        g.setGlobalAlpha(mezclaPoseFinal);
        g.drawImage(guardian, x, y, anchoImagen, altoImagen);
        g.setGlobalAlpha(1);

        double manoX = x + anchoImagen * 0.716;
        double manoY = y + altoImagen * 0.185;
        double pulso = 0.65 + Math.sin(tiempo * 4.5) * 0.15;
        RadialGradient halo = new RadialGradient(0, 0, manoX, manoY,
                alto * 0.095, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(190, 255, 223,
                        0.24 * pulso * elevacionBrazo)),
                new Stop(1, Color.TRANSPARENT));
        g.setFill(halo);
        g.fillOval(manoX - alto * 0.095, manoY - alto * 0.095,
                alto * 0.19, alto * 0.19);
        if (elevacionBrazo > 0.05 && tiempo < 6.65) {
            g.setFont(Font.font("Consolas", FontWeight.BOLD, Math.max(9, alto * 0.014)));
            for (int i = 0; i < 18; i++) {
                double angulo = i * 2.399 + tiempo * 0.18;
                double radio = alto * (0.045 + (i % 5) * 0.012);
                g.setFill(Color.rgb(127, 255, 190,
                        (0.26 + (i % 4) * 0.08) * elevacionBrazo));
                g.fillText((i & 1) == 0 ? "0" : "1",
                        manoX + Math.cos(angulo) * radio,
                        manoY + Math.sin(angulo) * radio);
            }
        }
    }

    private void dibujarProyectiles(GraphicsContext g, double ancho, double alto,
            double tiempo, Camara camara) {
        double escala = Math.min(ancho / 1366.0, alto / 768.0) * camara.zoom;
        for (int i = 0; i < proyectiles.size(); i++) {
            Proyectil p = proyectiles.get(i);
            double x = posicionX(p, tiempo, ancho) + camara.x * 0.52;
            double y = posicionY(p, tiempo, alto) + camara.y * 0.38;
            double direccion = p.lado < 0 ? 1 : -1;
            double angulo = tiempo >= SEGUNDO_CAIDA ? Math.min(1,
                    (tiempo - SEGUNDO_CAIDA) / 0.7) * direccion * Math.PI * 0.42 : 0;
            g.save();
            g.translate(x, y);
            g.rotate(Math.toDegrees(angulo));
            g.setStroke(Color.rgb(189, 244, 220, 0.13));
            g.setLineWidth(2.2 * escala);
            g.strokeLine(-direccion * 92 * escala, 0, -direccion * 12 * escala, 0);
            g.setEffect(new GaussianBlur(6 * escala));
            g.setFill(Color.rgb(204, 244, 226, 0.24));
            g.fillOval(-14 * escala, -6 * escala, 28 * escala, 12 * escala);
            g.setEffect(null);
            LinearGradient metal = new LinearGradient(0, 0, 0, 1, true,
                    CycleMethod.NO_CYCLE,
                    new Stop(0, Color.web("#f6f2df")),
                    new Stop(0.4, Color.web("#8c8d88")),
                    new Stop(0.72, Color.web("#e0c790")),
                    new Stop(1, Color.web("#4d504e")));
            g.setFill(metal);
            g.fillRoundRect(-10 * escala, -3.6 * escala, 16 * escala,
                    7.2 * escala, 3.5 * escala, 3.5 * escala);
            g.fillPolygon(new double[] {6 * escala, 13 * escala, 6 * escala},
                    new double[] {-3.6 * escala, 0, 3.6 * escala}, 3);
            g.setStroke(Color.rgb(255, 255, 255, 0.62));
            g.setLineWidth(0.8 * escala);
            g.strokeLine(-7 * escala, -2.0 * escala, 6 * escala, -2.0 * escala);
            g.restore();
            dibujarImpacto(g, x, y, p, tiempo, escala);
        }
    }

    private void dibujarImpacto(GraphicsContext g, double x, double y,
            Proyectil proyectil, double tiempo, double escala) {
        double impacto = rango(tiempo, 6.02 + proyectil.indice * 0.025,
                6.42 + proyectil.indice * 0.025);
        if (impacto <= 0 || impacto >= 1) return;
        double alpha = Math.sin(impacto * Math.PI);
        g.setStroke(Color.rgb(204, 255, 225, 0.48 * alpha));
        g.setLineWidth(1.3 * escala);
        for (int j = 0; j < 6; j++) {
            double angulo = Math.PI + j * Math.PI / 5.0;
            double largo = (12 + j * 2.5) * escala * impacto;
            g.strokeLine(x, y, x + Math.cos(angulo) * largo,
                    y + Math.sin(angulo) * largo * 0.55);
        }
    }

    double posicionX(Proyectil p, double tiempo, double ancho) {
        double inicio = p.lado < 0 ? -ancho * 0.08 : ancho * 1.08;
        double parada = ancho * 0.60 + p.lado * (35 + p.indice * 10);
        if (tiempo <= SEGUNDO_DISPARO) return inicio;
        if (tiempo >= SEGUNDO_SUSPENSION) return parada;
        double normalizado = rango(tiempo, SEGUNDO_DISPARO, SEGUNDO_SUSPENSION);
        double avance = 1 - Math.pow(1 - normalizado, 3);
        return inicio + (parada - inicio) * avance;
    }

    double posicionY(Proyectil p, double tiempo, double alto) {
        double inicial = alto * (0.37 + p.altura);
        if (tiempo <= SEGUNDO_CAIDA) return inicial;
        double caida = Math.min(1, (tiempo - SEGUNDO_CAIDA) / 1.25);
        return inicial + (alto * 0.88 - inicial) * caida * caida;
    }

    /** Progreso suavizado de la pose relajada a la pose con la palma extendida. */
    double progresoBrazo(double tiempo) {
        return suavizar(rango(tiempo, INICIO_ELEVACION_BRAZO_MS / 1000.0,
                SEGUNDO_SUSPENSION));
    }

    private void dibujarConvergenciaIdentidad(GraphicsContext g, double ancho,
            double alto, double tiempo) {
        double progreso = suavizar(rango(tiempo, 6.15, 7.38));
        if (progreso <= 0) return;
        g.setFont(Font.font("Consolas", FontWeight.BOLD, Math.max(9, alto * 0.015)));
        g.setTextAlign(TextAlignment.CENTER);
        for (int i = 0; i < 64; i++) {
            double angulo = i * 2.399;
            double radioInicial = Math.max(ancho, alto) * (0.18 + (i % 11) * 0.035);
            double radio = radioInicial * (1 - progreso);
            double x = ancho * 0.5 + Math.cos(angulo) * radio;
            double y = alto * 0.5 + Math.sin(angulo) * radio * 0.58;
            g.setFill(Color.rgb(151, 255, 207, (1 - progreso) * 0.48));
            g.fillText((i & 1) == 0 ? "0" : "1", x, y);
        }
        g.setFill(Color.rgb(3, 5, 4, Math.min(0.84, progreso * 0.95)));
        g.fillRect(0, 0, ancho, alto);
    }

    private void dibujarVineta(GraphicsContext g, double ancho, double alto, double tiempo) {
        RadialGradient vineta = new RadialGradient(0, 0, ancho * 0.5, alto * 0.48,
                Math.max(ancho, alto) * 0.68, false, CycleMethod.NO_CYCLE,
                new Stop(0, Color.TRANSPARENT),
                new Stop(0.68, Color.rgb(0, 0, 0, 0.12)),
                new Stop(1, Color.rgb(0, 0, 0, 0.72)));
        g.setFill(vineta);
        g.fillRect(0, 0, ancho, alto);
        if (tiempo > 8.15) {
            double luz = suavizar(rango(tiempo, 8.15, 9.0));
            g.setFill(Color.rgb(242, 242, 242, luz * 0.88));
            g.fillRect(0, 0, ancho, alto);
        }
    }

    private void actualizarIdentidad(double tiempo) {
        double alpha = suavizar(rango(tiempo, SEGUNDO_IDENTIDAD, 7.42));
        if (tiempo > 8.35) alpha *= Math.max(0, (9 - tiempo) / 0.65);
        identidad.setOpacity(alpha);
        identidad.setScaleX(0.91 + alpha * 0.09);
        identidad.setScaleY(0.91 + alpha * 0.09);
        identidad.setTranslateY((1 - alpha) * 18);
    }

    private double calcularOpacidad(double tiempo) {
        if (tiempo < 0.55) return suavizar(tiempo / 0.55);
        if (tiempo > 8.55) return Math.max(0, (9 - tiempo) / 0.45);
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

    private double rango(double valor, double inicio, double fin) {
        return Math.max(0, Math.min(1, (valor - inicio) / (fin - inicio)));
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
    Image getEscenario() { return escenario; }
    Image getGuardian() { return guardian; }
    Image getGuardianReposo() { return guardianReposo; }

    record Camara(double zoom, double x, double y) { }
    record ColumnaBinaria(double x, double inicioY, double velocidad, int longitud,
            double alpha, int semilla, double escala) { }
    record Particula(double x, double y, double velocidad, double radio, double fase) { }
    record Proyectil(int lado, double altura, int indice) { }
}
