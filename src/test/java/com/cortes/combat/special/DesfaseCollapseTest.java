package com.cortes.combat.special;

import com.cortes.combat.state.DesfaseCollapse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La deuda del Desfase Astral: lo amplificado se acumula y se cobra al final en una capa por
 * nivel, en sucesion. (o_o)
 */
class DesfaseCollapseTest {

    @ParameterizedTest
    @CsvSource({
            // dano, nivel, deuda, capas  (dano * 0.10 * nivel)
            "10,1,1.0,1", "10,3,3.0,3", "4,5,2.0,5", "0,3,0.0,0"
    })
    @DisplayName("cada golpe marcado suma diez por ciento por nivel a la deuda")
    void eachHitAccumulatesTenPercentPerLevel(float damage, int level, double expected,
                                              int layers) {
        DesfaseCollapse state = DesfaseCollapse.NONE.gain(damage, level);
        assertEquals(expected, state.bonus(), 1.0E-6D, "dano " + damage + " nivel " + level);
        assertEquals(0, state.hitsLeft(), "mientras el efecto vive no se cobra nada");
        assertEquals(layers, state.layers());
    }

    @Test
    @DisplayName("al apagarse se reparte en una capa por nivel y se entrega cada tres ticks")
    void theReleaseSplitsIntoOneHitPerLayer() {
        DesfaseCollapse state = DesfaseCollapse.NONE.gain(20.0F, 1).gain(20.0F, 1);
        // 2 golpes de 20 al nivel 1: 4.0 de deuda. (o_o)
        assertEquals(4.0D, state.bonus(), 1.0E-6D);
        DesfaseCollapse released = state.release();
        assertEquals(1, released.hitsLeft(), "nivel 1 es una capa");
        assertEquals(4.0F, released.perHit(), 1.0E-5F);
        assertEquals(0.0D, released.bonus(), 1.0E-6D, "la deuda ya esta repartida");

        DesfaseCollapse three = DesfaseCollapse.NONE.gain(30.0F, 3).release();
        assertEquals(3, three.hitsLeft(), "nivel 3 son tres capas");
        assertEquals(3.0F, three.perHit(), 1.0E-5F, "9.0 / 3");
        assertEquals(0, three.timer());
        DesfaseCollapse afterHit = three.hit();
        assertEquals(2, afterHit.hitsLeft());
        assertEquals(AstralRules.COLLAPSE_INTERVAL_TICKS, afterHit.timer());
        assertEquals(afterHit.timer() - 1, afterHit.tick().timer(),
                "el reloj entre capas corre de a un tick");
        assertEquals(DesfaseCollapse.NONE, DesfaseCollapse.NONE.release(),
                "sin deuda no hay colapso");
        assertTrue(AstralRules.MAX_LEVEL >= AstralRules.collapseLayers(99),
                "las capas nunca pasan del tope");
    }
}
