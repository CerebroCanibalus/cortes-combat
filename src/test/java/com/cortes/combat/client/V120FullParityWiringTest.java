package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Paridad que se paga en 1.20.1: <b>los shaders propios con atributos, la camara vieja del haz y
 * el cambio de stance de la alabarda</b>. (o_o)
 *
 * <p>Regla de la casa desde esta ronda: <b>toda funcion se verifica en las dos patas</b>, no solo
 * en la nueva. Las tres fallaron solo en 1.20.1 por APIs que cambiaron sin que los tests lo
 * vieran. (⌒‿⌒)</p>
 */
class V120FullParityWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("**los shaders propios declaran attributes**: en 1.20.1 sin esa llave no se atan al formato")
    void theShadersDeclareAttributes() {
        for (String name : new String[] { "astral.json", "trail.json", "astral_block.json" }) {
            Path file = Path.of("src", "main", "resources", "assets", "cortescombat", "shaders",
                    "core", name);
            assertTrue(Files.isRegularFile(file), "falta el shader " + name);
            String json = code(file.toString());
            assertTrue(json.contains("\"attributes\""),
                    name + ": falta `attributes`; en 1.20.1 ShaderInstance solo liga los atributos"
                            + " del VertexFormat si la llave existe, y sin eso uv y color se cruzan");
        }
    }

    @Test
    @DisplayName("**la camara de 1.20.1 mira a +Z**: el haz invierte X y Z del lente antes de rotar")
    void theBeamUsesTheOldCameraAxes() {
        String beam = code("src/v120/java/com/cortes/combat/client/ColimadorBeamRenderer.java");
        assertTrue(beam.contains("-viewLens.x") && beam.contains("-viewLens.z")
                        && beam.contains(".rotate(camera.rotation())"),
                "el haz de 1.20.1 tiene que pasar el lente por (-x, y, -z) antes de la rotacion"
                        + " de la camara vieja; si no, nace detras del jugador y no se ve");
    }

    @Test
    @DisplayName("**el boton derecho de la alabarda cambia de stance** tambien en 1.20.1")
    void theHalberdStanceToggleIsWiredInV120() {
        String handler = code("src/v120/java/com/cortes/combat/client/SpecialInputHandler.java");
        assertTrue(handler.contains("ItemStances.of(")
                        && handler.contains("StanceTogglePayload")
                        && handler.contains("StanceSwitch.TICKS"),
                "al gemelo 1.20.1 le falta la rama que manda el cambio de stance; la alabarda se"
                        + " quedaba sin rework (el packet y el handler existian, nadie los usaba)");
        assertTrue(handler.contains("DuelInput.offhandFoodHasPriority("),
                "y la guarda de comida en la offhand que la rama de la alabarda necesita");
    }
}
