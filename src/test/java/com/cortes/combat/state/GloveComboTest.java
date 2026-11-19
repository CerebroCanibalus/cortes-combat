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
 * The gloves' two rules, in pure Java: the turn of the hands and the chain of four.
 *
 * <p><b>Why these are pure.</b> The whole point of the state living in its own record is that
 * the two clocks it keeps -- the hits that landed and the swings that were thrown -- can be
 * checked without a game. A bare JVM test can walk every combination; a playtest finds out
 * once per fight.</p>
 */
class GloveComboTest {

    @Test
    @DisplayName("the first swing is with the main hand, and then they take turns")
    void theHandsTakeTurns() {
        GloveCombo combo = GloveCombo.fresh();
        assertFalse(combo.isOffhandNext(), "the first swing is with the main hand");

        combo = combo.onSwing();
        assertTrue(combo.isOffhandNext(), "and the second one is with the off hand");

        combo = combo.onSwing();
        assertFalse(combo.isOffhandNext(), "and the third is with the main hand again");

        combo = combo.onSwing();
        assertTrue(combo.isOffhandNext(), "and the fourth with the off hand");
    }

    @Test
    @DisplayName("a swing that misses still takes the turn")
    void theTurnIsTakenByTheSwing() {
        // The chain counts hits that LANDED; the turn counts swings that were THROWN. They are
        // two different clocks and they cannot be fused: a whiff in the middle would otherwise
        // make the player hit twice with the same hand without having missed anything.
        GloveCombo combo = GloveCombo.fresh().onSwing();
        assertEquals(0, combo.hits(), "a swing that hit nobody does not count as a hit");
        assertTrue(combo.isOffhandNext(), "but it does take the turn");
    }

    @Test
    @DisplayName("the fourth hit is the remate, and it is the fourth and not the fifth")
    void theFourthHitIsTheFinisher() {
        GloveCombo combo = GloveCombo.fresh();
        assertFalse(combo.isFinisher(), "the first hit is not the remate");

        combo = combo.onHit();
        assertFalse(combo.isFinisher(), "nor the second");

        combo = combo.onHit();
        assertFalse(combo.isFinisher(), "nor the third");

        combo = combo.onHit();
        assertTrue(combo.isFinisher(), "the fourth is the remate");
    }

    @Test
    @DisplayName("after the remate the chain starts again and the turn does not")
    void theRemateClosesTheChainAndNotTheTurn() {
        GloveCombo combo = GloveCombo.fresh();
        for (int i = 0; i < 3; i++) {
            combo = combo.onHit();
        }
        combo = combo.onSwing();
        assertTrue(combo.isFinisher(), "the fourth hit is the remate");

        combo = combo.afterFinisher();
        assertEquals(0, combo.hits(), "the chain starts again");
        assertFalse(combo.isFinisher(), "and the next hit is not a remate");
        assertTrue(combo.isOffhandNext(),
                "**but the turn does not restart**: the fifth hit is the first of the next chain "
                        + "and it is with the other hand. A turn that restarted with the chain "
                        + "would make the remate always land with the same hand");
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

    @Test
    @DisplayName("the gloves are dual, they are not a duel, and they are the only ones that turn")
    void theHandsRules() {
        assertTrue(HandRules.isDual(WeaponProfile.GUANTES),
                "the gloves are fought with in either hand");
        assertFalse(HandRules.isDuel(WeaponProfile.GUANTES, WeaponProfile.GUANTES),
                "**a pair of gloves is not a duel**: the duel splits the buttons and the gloves "
                        + "split the hands");
        assertTrue(HandRules.glovePair(WeaponProfile.GUANTES, WeaponProfile.GUANTES),
                "two gloves are a pair");
        assertFalse(HandRules.glovePair(WeaponProfile.GUANTES, WeaponProfile.SWORD),
                "a glove and a sword are not a pair: the rule is symmetric on purpose");
        assertFalse(HandRules.glovePair(WeaponProfile.SWORD, WeaponProfile.GUANTES),
                "and it is symmetric the other way too");
        assertTrue(HandRules.cyclesHands(WeaponProfile.GUANTES),
                "the gloves are the only ones whose hand is decided by the weapon");
        assertFalse(HandRules.cyclesHands(WeaponProfile.SWORD),
                "the sword's hand comes from the button, like everybody else's");
        assertFalse(HandRules.cyclesHands(WeaponProfile.HALBERD),
                "and the halberd's comes from its policy");
    }

    @Test
    @DisplayName("the hand that strikes is the other one")
    void theOtherHand() {
        assertEquals(Hand.OFF, Hand.MAIN.other());
        assertEquals(Hand.MAIN, Hand.OFF.other());
    }
}
