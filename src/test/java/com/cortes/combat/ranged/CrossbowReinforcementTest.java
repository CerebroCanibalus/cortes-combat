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

    @ParameterizedTest(name = "{0}: chance {1} y capitan {2}")
    @CsvSource({
            "PILLAGER, 0.015, 0.030",
            "VINDICATOR, 0.015, 0.030",
            "WITCH, 0.020, 0.040",
            "ILLUSIONER, 0.025, 0.050",
            "EVOKER, 0.030, 0.060",
            "RAVAGER, 0.050, 0.100",
    })
    @DisplayName("the chance of each illager and the captain doubling")
    void theChanceOfEachIllager(CrossbowReinforcement.IllagerKind kind, float chance,
                                float captain) {
        assertEquals(chance, CrossbowReinforcement.chance(kind, false), 1.0E-6F);
        assertEquals(captain, CrossbowReinforcement.chance(kind, true), 1.0E-6F);
    }

    @ParameterizedTest(name = "{0} con roll {1} y capitan {2} -> nivel {3}")
    @CsvSource({
            "PILLAGER, 0.00, false, 1",
            "PILLAGER, 0.69, false, 1",
            "PILLAGER, 0.70, false, 2",
            "PILLAGER, 0.94, false, 2",
            "PILLAGER, 0.95, false, 3",
            "PILLAGER, 0.99, false, 3",
            "RAVAGER, 0.20, false, 1",
            "RAVAGER, 0.30, false, 2",
            "RAVAGER, 0.60, false, 3",
            "RAVAGER, 0.90, false, 4",
            "PILLAGER, 0.00, true, 2",
            "RAVAGER, 0.95, true, 4",
    })
    @DisplayName("the level is rolled by weights and the captain adds one")
    void theLevelIsRolledByWeights(CrossbowReinforcement.IllagerKind kind, float roll,
                                   boolean captain, int expected) {
        assertEquals(expected, CrossbowReinforcement.rollLevel(kind, roll, captain));
    }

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
