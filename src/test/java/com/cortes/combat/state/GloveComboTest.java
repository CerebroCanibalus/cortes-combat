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
    @DisplayName("holding the left button alternates main, off, main, off")
    void theLeftHoldAlternates() {
        GloveCombo combo = GloveCombo.fresh();
        assertEquals(Hand.MAIN, combo.handFor(Hand.MAIN), "primero la main");
        combo = combo.onSwing(Hand.MAIN);
        assertEquals(Hand.OFF, combo.handFor(Hand.MAIN), "despues la offhand");
        combo = combo.onSwing(Hand.MAIN);
        assertEquals(Hand.MAIN, combo.handFor(Hand.MAIN), "y la main otra vez");
        combo = combo.onSwing(Hand.MAIN);
        assertEquals(Hand.OFF, combo.handFor(Hand.MAIN), "y la offhand");
    }

    @Test
    @DisplayName("holding the right button alternates off, main, off, main")
    void theRightHoldAlternates() {
        GloveCombo combo = GloveCombo.fresh();
        assertEquals(Hand.OFF, combo.handFor(Hand.OFF), "primero la offhand");
        combo = combo.onSwing(Hand.OFF);
        assertEquals(Hand.MAIN, combo.handFor(Hand.OFF), "despues la main");
        combo = combo.onSwing(Hand.OFF);
        assertEquals(Hand.OFF, combo.handFor(Hand.OFF), "y la offhand otra vez");
        combo = combo.onSwing(Hand.OFF);
        assertEquals(Hand.MAIN, combo.handFor(Hand.OFF), "y la main");
    }

    @Test
    @DisplayName("the two buttons do not share their cycle")
    void theButtonsDoNotShareTheCycle() {
        // Dos ciclos y no uno: compartiendo contador, alternar botones daba dos veces la misma
        // mano (izquierda M, derecha O, izquierda O...). (^_^)
        GloveCombo combo = GloveCombo.fresh()
                .onSwing(Hand.MAIN)
                .onSwing(Hand.OFF);
        assertEquals(Hand.OFF, combo.handFor(Hand.MAIN), "la izquierda sigue por la offhand");
        assertEquals(Hand.MAIN, combo.handFor(Hand.OFF), "y la derecha por la main");
    }

    @Test
    @DisplayName("a swing that misses still takes the turn")
    void theTurnIsTakenByTheSwing() {
        // The chain counts hits that LANDED; the turn counts swings that were THROWN. They are
        // two different clocks and they cannot be fused: a whiff in the middle would otherwise
        // make the player hit twice with the same hand without having missed anything.
        GloveCombo combo = GloveCombo.fresh().onSwing(Hand.MAIN);
        assertEquals(0, combo.hits(), "a swing that hit nobody does not count as a hit");
        assertEquals(Hand.OFF, combo.handFor(Hand.MAIN), "but it does take the turn");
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

    @Test
    @DisplayName("an old save still opens: the off hand's counter has a default")
    void theCodecHasADefaultForTheNewCounter() {
        // Un guardado de antes del ciclo por boton no puede tirar el attachment entero: el
        // campo nuevo es opcional y arranca en cero, que es "el derecho empieza con la offhand".
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var json = new com.google.gson.JsonObject();
        json.addProperty("hits", 2);
        json.addProperty("ticks_since_last_hit", 5);
        json.addProperty("swings", 3);
        GloveCombo read = GloveCombo.CODEC.parse(ops, json).getOrThrow();
        assertEquals(2, read.hits());
        assertEquals(5, read.ticksSinceLastHit());
        assertEquals(3, read.swings());
        assertEquals(0, read.offSwings(), "el contador de la derecha arranca en cero");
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
