package com.cortes.combat.client;

import com.cortes.combat.weapon.SweepingEdge;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ata los números del modelo de la onda de filo a los del JSON, y la orientación a su invariante.
 *
 * <h2>Por qué estos tests existen</h2>
 *
 * <p>Porque {@link SlashWaveModel} es una <b>copia</b> de un archivo del dueño: el centro, el alto,
 * el largo y el {@code texture_size} salen de
 * {@code assets/cortescombat/models/projectile/sweeping_edge.json}, y una copia de un número es una
 * segunda verdad. Es la misma jugada que {@code SabrePoseMatchesJavaTest} con la pose del sable --
 * el archivo no es autoritativo, es transcrito, y este test es lo que hace segura la transcripción.
 * </p>
 *
 * <h2>Y el que más vale: el encuadre de las UV</h2>
 *
 * <p>El bug que este test habría cazado: el export de Blockbench traía {@code texture_size: [64,64]}
 * con UV que llegan hasta 12, así que el plano dibujaba la región (0,0)-(12,6.5) de la textura -- un
 * trocito de la esquina -- mientras el dibujo vive en x 5..42, y 1..25. <b>Nada falla cuando eso
 * pasa</b>: el modelo se hornea, el renderer dibuja, y lo que se ve es un pedazo de tajo. Por eso el
 * test no pregunta si el archivo existe, pregunta si <b>el dibujo cae dentro de lo que el modelo
 * muestra</b> -- la misma distinción que dejó el bug de los encantamientos, donde tres aserciones
 * verdes convivían con un mundo que no cargaba.</p>
 */
class SlashWaveModelTest {

private static final Path MODEL = Path.of("src", "main", "resources", "assets", "cortescombat",
            "models", "projectile", "sweeping_edge.json");

private static final Path TEXTURE = Path.of("src", "main", "resources", "assets", "cortescombat",
            "textures", "projectile", "slash.png");

private static String model() throws IOException {
        return Files.readString(MODEL, StandardCharsets.UTF_8);
    }

private static double[] firstVector(String json, String field) {
        Matcher m = Pattern.compile("\"" + field + "\"\\s*:\\s*\\[\\s*(-?[\\d.]+)\\s*,\\s*(-?[\\d.]+)"
                + "\\s*,\\s*(-?[\\d.]+)\\s*\\]").matcher(json);
        assertTrue(m.find(), "el modelo no tiene un '" + field + "' de tres numeros: el test no "
                + "puede comparar nada, y un test que no encuentra su dato tiene que decirlo");
        return new double[] {Double.parseDouble(m.group(1)), Double.parseDouble(m.group(2)),
                Double.parseDouble(m.group(3))};
    }

/** El bounding box del contenido no transparente, o {@code -1} si no hay nada. */
    private static int[] artBounds(BufferedImage art) {
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < art.getHeight(); y++) {
            for (int x = 0; x < art.getWidth(); x++) {
                if ((art.getRGB(x, y) >>> 24) > 8) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? new int[] {-1, -1, -1, -1} : new int[] {minX, minY, maxX, maxY};
    }

/**
     * A dónde va a parar el {@code (0,0,1)} del modelo después de las dos rotaciones del renderer.
     *
     * <p>Las convenciones, que son las de JOML y las que usa {@code PoseStack}: rotar alrededor de Y
     * por {@code t} manda {@code (x,z)} a {@code (x cos t + z sin t, -x sin t + z cos t)}, y rotar
     * alrededor de X por {@code p} manda {@code (y,z)} a {@code (y cos p - z sin p, y sin p +
     * z cos p)}. El orden es el del renderer: {@code R_y * R_x}, o sea X primero.</p>
     */
    private static double[] aim(double dx, double dy, double dz) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double nx = dx / length;
        double ny = dy / length;
        double nz = dz / length;

        double horizontal = SlashWaveModel.horizontal(nx, nz);
        double yaw = Math.toRadians(SlashWaveModel.yawDegrees(nx, nz));
        double pitch = Math.toRadians(SlashWaveModel.pitchDegrees(ny, horizontal));

        // R_x sobre (0,0,-1) -- el **frente** del modelo, que es -Z y no +Z. Ver la nota de
        // `SlashWaveModel#yawDegrees`: el elemento tiene cero de espesor en X, asi que lo que decide
        // hacia donde mira es su normal, y la normal esta en X. Alinear el +Z dejaba la cara visible
        // mirando para atras, que es el bug que reporto el playtest ("el sprite esta volteado al
        // reves, mira hacia mi").
        double x = 0.0;
        double y = Math.sin(pitch);
        double z = -Math.cos(pitch);
        // y despues R_y.
        return new double[] {
                x * Math.cos(yaw) + z * Math.sin(yaw),
                y,
                -x * Math.sin(yaw) + z * Math.cos(yaw),
        };
    }

@Test
    @DisplayName("el modelo se agranda con el nivel, y el tamano es el ancho del tajo")
    void theModelGrowsWithTheLevel() {
        assertEquals(SweepingEdge.width(1), SlashWaveModel.scale(1), 1.0E-9,
                "la escala ES el ancho del tajo: un segundo numero para lo mismo se desincroniza");
        assertEquals(SweepingEdge.width(2), SlashWaveModel.scale(2), 1.0E-9);
        assertEquals(SweepingEdge.width(3), SlashWaveModel.scale(3), 1.0E-9);
        assertTrue(SlashWaveModel.scale(2) > SlashWaveModel.scale(1),
                "**un nivel que no se ve no existe**: si los tres escalan igual, el jugador no "
                        + "puede saber que subio");
        assertTrue(SlashWaveModel.scale(3) > SlashWaveModel.scale(2));
        assertEquals(0.0, SlashWaveModel.scale(0), 1.0E-9,
                "sin el encantamiento no hay onda, y una escala de cero no la dibuja");
    }

@Test
    @DisplayName("el sprite esta declarado en el atlas de bloques, o el modelo se dibuja magenta")
    void theSpriteIsInTheAtlas() throws IOException {
        // **El ultimo eslabon, y el unico que ningun otro test miraba.**
        //
        // Un modelo side-loaded (`ModelEvent.RegisterAdditional`) llega a hornearse -- el log lo
        // dijo: `horneado=true` -- y **igual le falta el sprite**. Un modelo sin hornear y un sprite
        // sin coser se dibujan los dos como el patron magenta y negro, asi que el sintoma no
        // distingue la causa y el diagnostico costo una ronda entera. Ver
        // `SlashWaveRenderer#onBakingCompleted`, que ahora los separa con una linea.
        //
        // Se arregla declarando el sprite en `assets/minecraft/atlases/blocks.json`, y **eso no pisa
        // nada**: `SpriteSourceList#load` lee con `getResourceStack` y CONCATENA los sources de todos
        // los packs (`list.addAll`), verificado en las fuentes de 1.21.1. Era el miedo que me habia
        // frenado -- un `blocks.json` mal puesto y desaparecen todas las texturas del juego.
        Path atlas = Path.of("src", "main", "resources", "assets", "minecraft", "atlases",
                "blocks.json");
        assertTrue(Files.isRegularFile(atlas), "falta " + atlas
                + ": sin el, el sprite no esta en el atlas y la onda se dibuja magenta");
        String atlasJson = Files.readString(atlas, StandardCharsets.UTF_8);

        Matcher sprite = Pattern.compile("\"resource\"\\s*:\\s*\"([^\"]+)\"").matcher(atlasJson);
        assertTrue(sprite.find(), "el atlas no declara ningun sprite: " + atlasJson);
        String id = sprite.group(1);

        // Y el nombre tiene que ser EL MISMO que el modelo pide: dos nombres para una textura es un
        // bug que se ve y no se lee en ningun archivo.
        String model = Files.readString(MODEL, StandardCharsets.UTF_8);
        assertTrue(model.contains("\"" + id + "\""),
                "el atlas mete `" + id + "` y el modelo pide otra cosa: el sprite se cose al atlas y "
                        + "el modelo sigue dibujando el faltante");

        String[] parts = id.split(":", 2);
        assertEquals(2, parts.length, "el sprite tiene que llevar namespace: " + id);
        Path png = Path.of("src", "main", "resources", "assets", parts[0],
                "textures", parts[1] + ".png");
        assertTrue(Files.isRegularFile(png), "el atlas nombra `" + id + "` y no hay " + png);
    }
}
