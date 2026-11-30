package com.proyecto.sica.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** Verifica recursos locales, asociacion por documento e idempotencia SQL. */
class FotografiasDemoSqlTest {
    private static final String PREFIJO = "classpath:/images/personas-demo/";
    private static final List<Asignacion> ASIGNACIONES = List.of(
            new Asignacion("CC", "10000001", "andrea-trabajadora.jpg"),
            new Asignacion("CC", "10000002", "bruno-restringido.jpg"),
            new Asignacion("CE", "20000001", "carla-invitada.jpg"),
            new Asignacion("CC", "11000001", "valentina-rojas.jpg"),
            new Asignacion("CC", "11000002", "mateo-cardenas.jpg"),
            new Asignacion("CE", "21000001", "laura-mendoza.jpg"),
            new Asignacion("CE", "21000002", "nicolas-torres.jpg"),
            new Asignacion("CC", "11000003", "camila-herrera.jpg"),
            new Asignacion("CC", "11000004", "diego-ramirez.jpg"),
            new Asignacion("CE", "21000003", "mariana-lopez.jpg"),
            new Asignacion("CE", "21000004", "andres-vargas.jpg"),
            new Asignacion("CC", "11000005", "sofia-castillo.jpg"));

    @Test
    void datosInicialesYMigracionAsocianLosDoceDocumentos() throws Exception {
        String datos = leerSql("data.sql");
        String migracion = leerSql("migrations/009_fotografias_profesionales.sql");
        String correccion = leerSql("migrations/010_corregir_fotografias_profesionales.sql");
        for (Asignacion asignacion : ASIGNACIONES) {
            String referencia = PREFIJO + asignacion.archivo();
            assertTrue(datos.contains(referencia), referencia);
            assertTrue(migracion.contains(referencia), referencia);
            assertTrue(correccion.contains(referencia), referencia);
            assertTrue(datos.contains("'" + asignacion.documento() + "'"));
            assertTrue(migracion.contains("tipo_documento = '" + asignacion.tipo() + "'"
                    + " AND numero_documento = '" + asignacion.documento() + "'"));
            assertTrue(correccion.contains("tipo_documento = '" + asignacion.tipo() + "'"
                    + " AND numero_documento = '" + asignacion.documento() + "'"));
        }
        assertTrue(migracion.contains("foto_url IS NULL OR TRIM(foto_url) = ''"));
        assertTrue(migracion.contains("OR foto_url IN"));
        assertTrue(correccion.contains("randomuser.me/api/portraits"));
        assertTrue(correccion.contains("OR foto_url IN"));
    }

    @Test
    void existenDoceJpgDistintosYDecodificables() throws Exception {
        Path carpeta = Path.of("src", "main", "resources", "images", "personas-demo");
        List<Path> archivos;
        try (var listado = Files.list(carpeta)) {
            archivos = listado.filter(ruta -> ruta.getFileName().toString().endsWith(".jpg"))
                    .sorted().toList();
        }
        assertEquals(12, archivos.size());
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        var hashes = new java.util.HashSet<String>();
        for (Path archivo : archivos) {
            BufferedImage imagen = ImageIO.read(archivo.toFile());
            assertNotNull(imagen, archivo.toString());
            assertTrue(imagen.getWidth() > 0 && imagen.getHeight() > 0);
            hashes.add(HexFormat.of().formatHex(sha256.digest(Files.readAllBytes(archivo))));
        }
        assertEquals(12, hashes.size());
    }

    @Test
    void cadaPersonaPrecargadaUsaUnaReferenciaLocalControlada() throws Exception {
        String datos = leerSql("data.sql");
        Matcher inserciones = Pattern.compile("(?s)INSERT INTO personas \\(.*?;")
                .matcher(datos);
        int cantidad = 0;
        while (inserciones.find()) {
            cantidad++;
            assertTrue(inserciones.group().contains(PREFIJO));
        }
        assertEquals(12, cantidad);
    }

    private String leerSql(String archivo) throws Exception {
        return Files.readString(Path.of("..", "database", archivo));
    }

    private record Asignacion(String tipo, String documento, String archivo) { }
}
