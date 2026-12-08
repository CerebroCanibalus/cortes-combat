package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La tabla de "que arma a distancia esta apuntando", en JVM pelada.
 *
 * <p>La decision de esconder la mira no depende de nada de Minecraft: tres hechos entran, un
 * estado sale, y el toggle decide si ese estado apaga la crosshair. Eso es lo que se fija aca.
 * (o_o)</p>
 */
class RangedStateTest {

    @Test
    @DisplayName("each weapon has its own fact, and none of them means the crosshair stays")
    void eachWeaponHasItsOwnFact() {
        assertEquals(RangedState.Kind.BOW, RangedState.classify(true, false, false));
        assertEquals(RangedState.Kind.CROSSBOW, RangedState.classify(false, true, false));
        assertEquals(RangedState.Kind.GUN, RangedState.classify(false, false, true));
        assertEquals(RangedState.Kind.NONE, RangedState.classify(false, false, false));
    }

    @Test
    @DisplayName("the order is priority, and it only matters for the diagnostic")
    void theOrderIsPriority() {
        assertEquals(RangedState.Kind.GUN, RangedState.classify(true, true, true));
        assertEquals(RangedState.Kind.CROSSBOW, RangedState.classify(true, true, false));
    }

    @Test
    @DisplayName("only NONE and the toggle keep the crosshair")
    void onlyNoneAndTheToggleKeepTheCrosshair() {
        for (RangedState.Kind kind : new RangedState.Kind[]{
                RangedState.Kind.BOW, RangedState.Kind.CROSSBOW, RangedState.Kind.GUN}) {
            assertTrue(RangedState.hidesCrosshair(kind, true), kind + " no apaga la mira");
            assertFalse(RangedState.hidesCrosshair(kind, false),
                    kind + " la apaga con el toggle en contra");
        }
        assertFalse(RangedState.hidesCrosshair(RangedState.Kind.NONE, true),
                "sin arma a distancia la mira se queda");
        assertFalse(RangedState.hidesCrosshair(null, true), "un estado nulo no puede tirar");
    }
}
