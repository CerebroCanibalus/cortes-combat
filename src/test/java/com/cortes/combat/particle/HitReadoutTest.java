package com.cortes.combat.particle;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * El reparto de los puntos. Puro, así que corre en una JVM pelada.
 *
 * <p>Es la parte con aritmética de verdad de la lectura de daño, y la única que se puede testear:
 * {@link HitParticles} nombra un {@code ServerLevel} y {@link com.cortes.combat.attack.DamageSplit}
 * nombra {@code CombatRules}, así que ninguno de los dos arranca sin el juego.</p>
 */
class HitReadoutTest {

/**
     * <b>El invariante.</b>
     *
     * <p>La cantidad de puntos <em>es</em> el daño según la regla de vanilla, así que un reparto que
     * no sume exacto rompe lo único que el jugador puede contar. Es la aserción que hace que
     * redondear cada balde por su lado -- que daría 7, 2 y 1 donde había 5 -- muera.</p>
     */
    @Test
    void theTotalAlwaysClosesExactly() {
        float[][] cases = {
                {7.3F, 2.1F, 0.6F},
                {1.0F, 1.0F, 1.0F},
                {0.1F, 0.1F, 99.8F},
                {5.0F, 0.0F, 0.0F},
                {0.0F, 0.0F, 3.0F},
                {2.5F, 2.5F, 0.0F},
                {33.3F, 33.3F, 33.4F}
        };
        for (float[] amounts : cases) {
            for (int total = 1; total <= 40; total++) {
                int[] counts = HitReadout.distribute(amounts, total);
                assertEquals(total, HitReadout.sum(counts),
                        "con " + total + " puntos y " + java.util.Arrays.toString(amounts));
            }
        }
    }

/** Un solo color con peso se lleva todo, y los otros quedan en cero. */
    @Test
    void oneColourTakesEverything() {
        assertArrayEquals(new int[]{9, 0, 0}, HitReadout.distribute(new float[]{5.0F, 0.0F, 0.0F}, 9));
        assertArrayEquals(new int[]{0, 0, 9}, HitReadout.distribute(new float[]{0.0F, 0.0F, 5.0F}, 9));
    }
}
