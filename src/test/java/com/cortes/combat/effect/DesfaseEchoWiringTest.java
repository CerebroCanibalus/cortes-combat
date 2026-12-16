package com.cortes.combat.effect;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El efecto visual del Desfase: el modelo replicado por nivel a los lados y el estallido de
 * particulas del rayo en cada golpe acumulado. (o_o)
 */
class DesfaseEchoWiringTest {

    @ParameterizedTest
    @CsvSource({
            "src/main/java, DesfaseEcho.argb(layer)",
            "src/v120/java, DesfaseEcho.alpha(layer)",
    })
    @DisplayName("el renderer replica el modelo por nivel con translucidez y color propio")
    void theModelHasOneEchoPerLevel(String leg, String colorCall) {
        String mixin = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "mixin",
                "LivingEntityRenderMixin.java"));
        assertTrue(mixin.contains("ClientDesfase.level(living)"),
                leg + ": el renderer no pregunta por el Desfase del cuerpo en el espejo del cliente");
        assertTrue(mixin.contains("RenderType.entityTranslucent(texture)"),
                leg + ": las copias se dibujan opacas y la transparencia no se veria");
        assertTrue(mixin.contains("DesfaseEcho.count(echoLevel)"),
                leg + ": no se dibuja una copia por nivel");
        assertTrue(mixin.contains("DesfaseEcho.offset(layer)")
                        && mixin.contains("poseStack.translate("),
                leg + ": la copia no se desplaza a los lados del modelo");
        assertTrue(mixin.contains(colorCall),
                leg + ": la copia no lleva su color/alpha (" + colorCall + ")");
        assertTrue(mixin.contains("getTextureLocation(living)"),
                leg + ": la copia no reutiliza la textura del modelo original");
        for (String json : new String[]{"src/main/resources/cortescombat.mixins.json",
                "src/v120/resources/cortescombat.mixins.json"}) {
            try {
                assertTrue(Files.readString(Path.of(json)).contains("\"LivingEntityRenderMixin\""),
                        json + " no registra el mixin del renderer");
            } catch (java.io.IOException broken) {
                throw new AssertionError("unreadable: " + json, broken);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "src/main/java",
            "src/v120/java",
    })
    @DisplayName("cada golpe acumulado estalla con las particulas del rayo")
    void everyAccumulatedHitBursts(String leg) {
        String handler = SourceCode.strip(Path.of(leg, "com", "cortes", "combat", "effect",
                "DesfaseAstralHandler.java"));
        assertTrue(handler.contains("impactBurst(level_, victim, level)"),
                leg + ": el golpe marcado no dispara el estallido");
        int impact = handler.indexOf("impactBurst(ServerLevel level");
        assertTrue(impact > 0, leg + ": falta el cuerpo de impactBurst");
        String body = handler.substring(impact);
        assertTrue(body.contains("COLIMADOR_SPARK") && body.contains("END_ROD")
                        && body.contains("ELECTRIC_SPARK"),
                leg + ": el estallido no reutiliza las particulas del rayo");
        assertTrue(body.contains("10 + 6 * layers"),
                leg + ": el estallido no crece con el nivel");
    }
}
