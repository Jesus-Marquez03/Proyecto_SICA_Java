package com.proyecto.sica.infrastructure.ui.components;

import com.proyecto.sica.domain.entity.Usuario;
import java.util.Locale;
import java.util.Map;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

/** Crea el avatar del sidebar usando retratos academicos o iniciales. */
public final class AvatarUsuario {
    private static final String RECURSO = "/images/login/retratos-roles.png";
    private static final double TAMANO = 34;
    private static final Map<String, PosicionRetrato> RETRATOS = Map.of(
            "superusuario@sica.example", new PosicionRetrato(0, 0),
            "supervisor@sica.example", new PosicionRetrato(1, 0),
            "guarda@sica.example", new PosicionRetrato(0, 1),
            "funcionario@sica.example", new PosicionRetrato(1, 1));

    private AvatarUsuario() {
    }

    public static Node crear(Usuario usuario) {
        PosicionRetrato posicion = RETRATOS.get(usuario.getCorreo().toLowerCase(Locale.ROOT));
        if (posicion == null) {
            return crearInicial(usuario);
        }
        Image atlas = new Image(AvatarUsuario.class.getResourceAsStream(RECURSO));
        double anchoCelda = atlas.getWidth() / 2.0;
        double altoCelda = atlas.getHeight() / 2.0;
        ImageView retrato = new ImageView(atlas);
        retrato.setViewport(new Rectangle2D(posicion.columna() * anchoCelda,
                posicion.fila() * altoCelda, anchoCelda, altoCelda));
        retrato.setFitWidth(TAMANO);
        retrato.setFitHeight(TAMANO);
        retrato.setPreserveRatio(false);
        retrato.setSmooth(true);
        retrato.setClip(new Circle(TAMANO / 2, TAMANO / 2, TAMANO / 2));
        StackPane avatar = new StackPane(retrato);
        avatar.getStyleClass().addAll("avatar-usuario", "avatar-usuario-foto");
        avatar.setMinSize(TAMANO, TAMANO);
        avatar.setPrefSize(TAMANO, TAMANO);
        avatar.setMaxSize(TAMANO, TAMANO);
        avatar.setAccessibleText("Retrato de " + usuario.getNombreCompleto());
        return avatar;
    }

    private static Node crearInicial(Usuario usuario) {
        String inicial = usuario.getNombreCompleto().isBlank()
                ? "U" : usuario.getNombreCompleto().substring(0, 1).toUpperCase(Locale.ROOT);
        Label avatar = new Label(inicial);
        avatar.getStyleClass().add("avatar-usuario");
        avatar.setAccessibleText("Inicial de " + usuario.getNombreCompleto());
        return avatar;
    }

    static boolean tieneRetratoAcademico(Usuario usuario) {
        return RETRATOS.containsKey(usuario.getCorreo().toLowerCase(Locale.ROOT));
    }

    private record PosicionRetrato(int columna, int fila) {
    }
}
