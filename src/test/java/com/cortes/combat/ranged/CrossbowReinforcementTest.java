package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Las plantillas de refuerzo, en JVM pelada: tabla de drops, niveles, capitán y colores.
 */
class CrossbowReinforcementTest {

@Test
    @DisplayName("the kind is read by id and the four levels have their own color")
    void theKindAndTheColors() {
        assertEquals(CrossbowReinforcement.IllagerKind.EVOKER,
                CrossbowReinforcement.kindOf("evoker"));
        assertEquals(CrossbowReinforcement.IllagerKind.RAVAGER,
                CrossbowReinforcement.kindOf("ravager"));
        assertNull(CrossbowReinforcement.kindOf("zombie"));
        for (int level = 1; level <= CrossbowReinforcement.MAX_LEVEL; level++) {
            int color = CrossbowReinforcement.color(level);
            assertNotEquals(0xFFFFFF, color, "un nivel sin color se tinta blanco");
            for (int other = level + 1; other <= CrossbowReinforcement.MAX_LEVEL; other++) {
                assertNotEquals(color, CrossbowReinforcement.color(other),
                        "dos niveles comparten color");
            }
        }
    }

@ParameterizedTest(name = "{0} tiene su fila en la tabla")
    @EnumSource(CrossbowReinforcement.IllagerKind.class)
    @DisplayName("every illager has weights that add up to a hundred")
    void everyIllagerHasWeights(CrossbowReinforcement.IllagerKind kind) {
        int[] weights = kind.weights();
        assertEquals(4, weights.length, "son cuatro niveles");
        int total = 0;
        for (int w : weights) {
            total += w;
        }
        assertEquals(100, total, kind.id() + " tiene que repartir cien puntos");
        assertEquals(kind.chance() > 0.0F, true);
    }
}
