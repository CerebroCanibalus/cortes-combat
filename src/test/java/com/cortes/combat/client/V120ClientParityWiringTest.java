package com.cortes.combat.client;

import com.cortes.combat.support.SourceCode;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Paridad visual de la pata 1.20.1: <b>el lente del Colimador en primera persona</b> y <b>las
 * capas de la ballesta que no tienen modulo ni plantilla</b>. (o_o)
 *
 * <p>Las dos eran diferencias de API entre patas: en 1.21.1 el poseStack de la mano trae la
 * rotacion de camara y el tinte de item lleva alfa; en 1.20.1 ninguna de las dos cosas existe.
 * (⌒‿⌒)</p>
 */
class V120ClientParityWiringTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path)).replaceAll("\\s+", "");
    }

    @Test
    @DisplayName("**el lente 1.20.1 no cancela la rotacion de camara** y su gemelo reemplaza al compartido")
    void theV120LensDoesNotCancelTheCamera() {
        Path twin = Path.of("src", "v120", "java", "com", "cortes", "combat", "client",
                "ColimadorLens.java");
        assertTrue(Files.isRegularFile(twin), "falta el gemelo v120 de ColimadorLens");
        String source = code(twin.toString());
        assertTrue(source.contains("local.last().pose().set(pose.last().pose())"),
                "el lente 1.20.1 tiene que copiar el poseStack tal cual (ya es espacio de camara)");
        assertFalse(source.contains("camera.rotation().conjugate"),
                "**en 1.20.1 el PoseStack de la mano no trae la rotacion de camara**: cancelarla"
                        + " rota el lente dos veces y el haz sale de la pantalla");
        String build = code("build.gradle");
        assertTrue(build.contains("com/cortes/combat/client/ColimadorLens.java"),
                "el gemelo v120 no esta en v120Replaces: compilarian las dos copias o la de 1.21.1");
    }

    @Test
    @DisplayName("**la ballesta salta sus capas sin modulo ni nivel** en 1.20.1 por mixin propio")
    void theV120CrossbowHidesEmptyLayers() {
        String mixin = code("src/v120/java/com/cortes/combat/mixin/"
                + "CrossbowLayerVisibilityMixin.java");
        assertTrue(mixin.contains("@Mixin(ItemRenderer.class)"),
                "el mixin tiene que entrar en el renderer del item");
        assertTrue(mixin.contains("quad.getTintIndex()"),
                "sin tintindex no se distingue la punta (1) del nivel (2)");
        assertTrue(mixin.contains("WeaponData.crossbowModule(stack)")
                        && mixin.contains("CrossbowModule.NONE")
                        && mixin.contains("WeaponData.crossbowLevel(stack)"),
                "el mixin no consulta si hay modulo ni si hay nivel");
        assertTrue(mixin.contains("putBulkData"),
                "el mixin no intercepta la emision del quad");
        String config = code("src/v120/resources/cortescombat.mixins.json");
        assertTrue(config.contains("\"CrossbowLayerVisibilityMixin\""),
                "el mixin no esta registrado en la config de 1.20.1");
        String mainConfig = code("src/main/resources/cortescombat.mixins.json");
        assertFalse(mainConfig.contains("CrossbowLayerVisibilityMixin"),
                "1.21.1 ya apaga las capas con alfa en el tinte; el mixin es solo de 1.20.1");
    }
}
