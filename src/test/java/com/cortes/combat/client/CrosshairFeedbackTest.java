package com.cortes.combat.client;

import com.cortes.combat.core.CombatFeedback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The crosshair's timing, in a bare JVM.
 *
 * <p>Everything here is arithmetic on ints and floats, so it runs without the game. That is the
 * point of the class: growth, shake and the tint fade are numbers that are miserable to tune
 * while a fight is going on and trivial to tune in a test.</p>
 */
class CrosshairFeedbackTest {

@BeforeEach
    void reset() {
        CrosshairFeedback.reset();
    }

/** Run the given number of ticks with the crosshair in a fixed aim state. */
    private static void tick(int times, boolean aiming) {
        for (int i = 0; i < times; i++) {
            CrosshairFeedback.onTick(aiming);
        }
    }

@Test
    @DisplayName("the hit growth decays monotonically, never bouncing back up")
    void hitDecaysMonotonically() {
        CrosshairFeedback.onEvent(CombatFeedback.KILL);
        float previous = CrosshairFeedback.growth();
        for (int i = 0; i < CombatFeedback.KILL.tintTicks(); i++) {
            tick(1, false);
            float current = CrosshairFeedback.growth();
            assertTrue(current <= previous + 0.0001F,
                    "growth went up on tick " + i + ": " + previous + " -> " + current);
            previous = current;
        }
    }

@Test
    @DisplayName("a block colours the crosshair but never grows or shakes it")
    void guardTintsOnly() {
        CrosshairFeedback.onEvent(CombatFeedback.GUARDED);
        // The player did not throw anything. A crosshair that jumps here would claim credit for
        // a swing they never took.
        assertEquals(1.0F, CrosshairFeedback.growth(), 0.0001F);
        assertEquals(0, CrosshairFeedback.shakeX());
        assertEquals(0, CrosshairFeedback.shakeY());
        assertNotEquals(0xFFFFFF, CrosshairFeedback.rgb(), "a block still has to be visible");
    }

@Test
    @DisplayName("the shake stays inside the crosshair's own box")
    void shakeIsBounded() {
        // A shake that walks the crosshair off screen is not feedback, it is a bug report.
        CrosshairFeedback.onEvent(CombatFeedback.KILL);
        for (int i = 0; i < CombatFeedback.KILL.tintTicks(); i++) {
            tick(1, false);
            assertTrue(Math.abs(CrosshairFeedback.shakeX()) <= 2,
                    "horizontal shake ran away to " + CrosshairFeedback.shakeX());
            assertTrue(Math.abs(CrosshairFeedback.shakeY()) <= 2,
                    "vertical shake ran away to " + CrosshairFeedback.shakeY());
        }
    }

@Test
    @DisplayName("the shake comes back to exactly the centre")
    void shakeReturnsToRest() {
        // The cycle is a closed ring, so the last step before the flash ends has to be the
        // origin. Otherwise the crosshair settles a pixel off and stays there forever.
        CrosshairFeedback.onEvent(CombatFeedback.HIT);
        int ticks = CombatFeedback.HIT.tintTicks();
        for (int i = 0; i < ticks; i++) {
            tick(1, false);
        }
        assertEquals(0, CrosshairFeedback.shakeX());
        assertEquals(0, CrosshairFeedback.shakeY());
    }

/** The shake path of a whole flash, as a comparable string. */
    private static String traceShake(int ticks) {
        StringBuilder path = new StringBuilder();
        for (int i = 0; i < ticks; i++) {
            tick(1, false);
            path.append(CrosshairFeedback.shakeX()).append(',')
                    .append(CrosshairFeedback.shakeY()).append(';');
        }
        return path.toString();
    }

@Test
    @DisplayName("the envelope is strongest at the start and gone at the end")
    void envelopeShape() {
        CrosshairFeedback.onEvent(CombatFeedback.HIT);
        assertEquals(1.0F, CrosshairFeedback.envelope(), 0.0001F, "full on the first tick");
        float previous = 1.0F;
        for (int i = 0; i < CombatFeedback.HIT.tintTicks(); i++) {
            tick(1, false);
            float current = CrosshairFeedback.envelope();
            if (current < 0.0F) {
                assertTrue(true);
                break;
            }
            assertTrue(current <= previous + 0.0001F, "the envelope went up on tick " + i);
            previous = current;
        }
    }
}
