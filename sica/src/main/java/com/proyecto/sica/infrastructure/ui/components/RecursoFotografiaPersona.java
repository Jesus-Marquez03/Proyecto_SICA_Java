package com.proyecto.sica.infrastructure.ui.components;

import java.net.URL;
import java.util.Objects;
import java.util.regex.Pattern;

/** Resuelve exclusivamente las fotografias academicas empaquetadas por SICA. */
public final class RecursoFotografiaPersona {
    public static final String PREFIJO_INTERNO = "classpath:/images/personas-demo/";
    private static final Pattern NOMBRE_SEGURO = Pattern.compile(
            "[a-z0-9]+(?:-[a-z0-9]+)*\\.(?:jpg|jpeg|png)");

    private RecursoFotografiaPersona() { }

    /** Mantiene URLs externas y convierte identificadores internos controlados. */
    public static String resolver(String referencia) {
        String valor = Objects.requireNonNull(referencia, "referencia").trim();
        if (!valor.startsWith(PREFIJO_INTERNO)) {
            if (valor.startsWith("classpath:")) {
                throw new IllegalArgumentException("Referencia fotografica interna no permitida");
            }
            return valor;
        }

        String nombre = valor.substring(PREFIJO_INTERNO.length());
        if (!NOMBRE_SEGURO.matcher(nombre).matches()) {
            throw new IllegalArgumentException("Referencia fotografica interna no permitida");
        }
        URL recurso = RecursoFotografiaPersona.class.getResource(
                "/images/personas-demo/" + nombre);
        if (recurso == null) {
            throw new IllegalArgumentException("Fotografia academica no encontrada");
        }
        return recurso.toExternalForm();
    }
}
