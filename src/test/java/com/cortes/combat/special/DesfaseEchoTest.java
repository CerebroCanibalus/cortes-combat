package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Las copias del modelo del Desfase: una por nivel, a los lados, mas oscuras y tenues. (o_o) */
class DesfaseEchoTest {

    @ParameterizedTest
    @CsvSource({
            // nivel, copias, capa, lado, offset
            "1,1,1,1,0.30", "3,3,2,-1,-0.30", "3,3,3,1,0.60", "5,5,4,-1,-0.60",
            "5,5,5,1,0.90", "9,5,6,1,0.90"
    })
    @DisplayName("una copia por nivel, alternando de lado y alejandose con la capa")
    void theEchoesAlternateSidesAndGrowWithTheLayer(int level, int count, int layer, int side,
                                                     double offset) {
        assertEquals(count, DesfaseEcho.count(level));
        assertEquals(side, DesfaseEcho.side(layer), "capa " + layer);
        assertEquals(offset, DesfaseEcho.offset(layer), 1.0E-9D, "capa " + layer);
    }

    @ParameterizedTest
    @CsvSource({
            "1,0.32", "2,0.2575", "3,0.195", "4,0.1325", "5,0.07"
    })
    @DisplayName("cada capa es mas transparente y mas oscura que la anterior")
    void eachLayerIsDarkerAndMoreTransparent(int layer, float alpha) {
        assertEquals(alpha, DesfaseEcho.alpha(layer), 1.0E-4F, "alpha de la capa " + layer);
        if (layer > 1) {
            assertTrue(DesfaseEcho.alpha(layer) < DesfaseEcho.alpha(layer - 1),
                    "la capa " + layer + " tiene que ser mas transparente que la anterior");
            assertTrue(DesfaseEcho.red(layer) < DesfaseEcho.red(layer - 1),
                    "la capa " + layer + " tiene que ser mas oscura que la anterior");
        }
        int argb = DesfaseEcho.argb(layer);
        assertEquals(Math.round(alpha * 255.0F), (argb >>> 24) & 0xFF, "alpha ARGB de la capa "
                + layer);
        assertEquals(Math.round(DesfaseEcho.red(layer) * 255.0F), (argb >>> 16) & 0xFF);
        assertEquals(Math.round(DesfaseEcho.green(layer) * 255.0F), (argb >>> 8) & 0xFF);
        assertEquals(Math.round(DesfaseEcho.blue(layer) * 255.0F), argb & 0xFF);
    }
}
