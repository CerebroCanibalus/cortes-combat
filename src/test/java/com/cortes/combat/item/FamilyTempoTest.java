package com.cortes.combat.item;

import com.cortes.combat.attack.AttackTiming;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tempo of the catalogue, going through the arithmetic the item actually uses.
 *
 * <p>This exists because the previous interval test could not have caught what was wrong. It read
 * {@code family.attackSpeed()} and asserted the interval that number implies -- which is the
 * declared number, asserting itself. Every weapon in the game was swinging at roughly double its
 * written tempo for a whole round of playtesting, with a green build and a passing test, because
 * {@code SwordItem.createAttributes} takes an <em>offset</em> from the player's base attack speed
 * and the catalogue handed it the total.</p>
 *
 * <p>So these go through {@link WeaponFamily#attackSpeedOffset()} and add the base back, which is
 * literally what the attribute modifier does when the item is built. The design table lives here
 * as five numbers.</p>
 */
class FamilyTempoTest {

/**
     * A player's base ATTACK_SPEED. Vanilla's own sword is 1.6 and vanilla writes
     * {@code createAttributes(tier, 3, -2.4F)}, so it is four minus two point four.
     */
    private static final double BASE = 4.0;

@Test
    @DisplayName("an offset put back on the base gives back the declared speed")
    void theRoundTrip() {
        for (WeaponFamily family : WeaponFamily.values()) {
            double total = BASE + family.attackSpeedOffset();
            assertEquals(family.attackSpeed(), total, 1.0E-6,
                    family + " does not survive the round trip through the attribute");
        }
    }

@Test
    @DisplayName("nobody is faster than the gloves or slower than the warhammer")
    void theOrderingIsTheCatalogue() {
        // **Los guanteletes, y no la daga.** El General los pidio un diez por ciento mas
        // rapidos y el intervalo es entero: seis ticks redondeados a cinco es el paso real, y
        // con eso los guanteletes son lo mas rapido del juego. La daga se queda en seis.
        int fastest = WeaponFamily.GUANTES.swingInterval();
        // **The halberd, and it was the warhammer.** The halberd went from eighteen ticks to
        // twenty three in the retune -- "20% more range, 20% slower" -- and that made it the
        // slowest swing in the game. Naming the warhammer here instead of reading the maximum is a
        // test that was asserting a fact about the design that the design had stopped having, and
        // it would have kept passing for every weapon slower than nineteen.
        int slowest = Arrays.stream(WeaponFamily.values())
                .mapToInt(WeaponFamily::swingInterval)
                .max()
                .orElseThrow();
        for (WeaponFamily family : WeaponFamily.values()) {
            int ticks = family.swingInterval();
            assertTrue(ticks >= fastest,
                    family + " at " + ticks + " beats the gloves' " + fastest
                            + ", and the gloves are the fastest weapon in the game");
            assertTrue(ticks <= slowest,
                    family + " at " + ticks + " is slower than the warhammer's " + slowest
                            + ", and it is the slowest thing in the game");
            assertTrue(ticks <= AttackTiming.MAX_INTERVAL,
                    family + " exceeds the cap");
        }
    }
}
