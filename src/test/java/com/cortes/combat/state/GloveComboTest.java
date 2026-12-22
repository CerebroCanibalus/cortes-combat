package com.cortes.combat.state;

import com.cortes.combat.core.weapon.Hand;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The gloves' rules, in pure Java: one turn per BUTTON and the chain of four.
 *
 * <p><b>Why these are pure.</b> The whole point of the state living in its own record is that
 * the clocks it keeps -- the hits that landed and the swings that were thrown -- can be checked
 * without a game. A bare JVM test can walk every combination; a playtest finds out once per
 * fight.</p>
 *
 * <p><b>Y por que hay un ciclo POR BOTON.</b> El izquierdo empieza con la main y el derecho con
 * la offhand (pedido del General). Con un solo contador, el derecho caia en la mano equivocada la
 * mitad de las veces y "el click derecho pega con la main" era el reporte.</p>
 */
class GloveComboTest {

@Test
    @DisplayName("the left button starts with the main hand, the right with the off hand")
    void eachButtonStartsWithItsOwnHand() {
        assertEquals(Hand.MAIN, GloveCombo.fresh().handFor(Hand.MAIN),
                "el click izquierdo empieza con la main");
        assertEquals(Hand.OFF, GloveCombo.fresh().handFor(Hand.OFF),
                "y el derecho con la offhand: el mismo ciclo mirado desde el otro lado");
    }

@Test
    @DisplayName("after the remate the chain starts again and the turn does not")
    void theRemateClosesTheChainAndNotTheTurn() {
        GloveCombo combo = GloveCombo.fresh();
        for (int i = 0; i < 3; i++) {
            combo = combo.onHit();
        }
        combo = combo.onSwing(Hand.MAIN);
        assertTrue(combo.isFinisher(), "the fourth hit is the remate");

        combo = combo.afterFinisher();
        assertEquals(0, combo.hits(), "the chain starts again");
        assertFalse(combo.isFinisher(), "and the next hit is not a remate");
        assertEquals(1, combo.swings(),
                "**but the turn does not restart**: el ciclo del boton sobrevive al remate, o el "
                        + "quinto golpe volveria a caer con la misma mano");
        assertEquals(Hand.OFF, combo.handFor(Hand.MAIN),
                "y el quinto golpe es con la otra mano");
    }

@Test
    @DisplayName("three seconds without a hit and the chain is gone")
    void theWindowRunsOut() {
        GloveCombo combo = GloveCombo.fresh().onHit().onHit();
        for (int i = 0; i < GloveCombo.WINDOW_TICKS - 1; i++) {
            combo = combo.tick();
            assertTrue(combo.hits() > 0, "the chain is still there at tick " + i);
        }
        combo = combo.tick();
        assertEquals(0, combo.hits(), "and it is gone on the last tick of the window");
    }
}
