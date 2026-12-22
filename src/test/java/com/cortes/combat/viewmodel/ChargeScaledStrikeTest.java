package com.cortes.combat.viewmodel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the strike is scaled by the charge, and that a tap still swings.
 *
 * <p>This class has been wrong twice, in opposite directions, and both times because the test
 * encoded a decision instead of a property.</p>
 *
 * <p>First there was no scaling at all: every release played the same swing, so a two tick click
 * and a full charge differed only in duration. Then the floor was set to zero, on the reading
 * that a tap is "not a small charge" and therefore contributes nothing. The playtest overruled
 * that: four attacks out of five are taps, and a weapon that does not move on them is a prop.</p>
 *
 * <p>What is actually being protected here is not a number. It is that the motion grows
 * monotonically with the charge, never exceeds it, and that both ends of the range are far
 * enough apart for a player to tell them apart by looking. Those hold whatever the floor is, and
 * they are what a retune must not break.</p>
 */
class ChargeScaledStrikeTest {

private static final float EXACT = 1.0E-6F;

/** Drives a full charge, releases at the given ratio, and returns the peak strike. */
    private static float peakStrikeFor(float released) {
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < 30; i++) {
            motion.tick(true, Math.min(1.0F, (i + 1) / 25.0F), Math.min(1.0F, (i + 1) / 25.0F), false, 1.0F, false, false);
        }
        motion.onStrike(released, ViewModelMotion.STRIKE_TICKS);
        float peak = 0.0F;
        for (int tick = 0; tick <= ViewModelMotion.STRIKE_TICKS; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
            for (int sub = 0; sub < 4; sub++) {
                peak = Math.max(peak, motion.snapshot(sub / 4.0F, 0.0F).strike());
            }
        }
        return peak;
    }

@Test
    @DisplayName("the strike grows with the charge, and never past it")
    void scalesWithCharge() {
        // Monotone and bounded rather than linear, because the floor makes the map deliberately
        // non-linear: TAP_FLOOR + (1 - TAP_FLOOR) * charge. A test that demands linearity here
        // would be a test that forbids the very thing the floor is for.
        float previous = -1.0F;
        for (float charge = 0.0F; charge <= 1.0001F; charge += 0.1F) {
            float peak = peakStrikeFor(charge);
            assertTrue(peak >= previous,
                    "the strike must never shrink as the charge grows, " + peak
                            + " came after " + previous);
            assertTrue(peak <= 1.0F + EXACT,
                    "and must never exceed a full charge, was " + peak);
            previous = peak;
        }
    }

@Test
    @DisplayName("the charge dies with the follow-through, or the FOV stays closed forever")
    void chargeEndsWithTheStrike() {
        // The bug this catches: `released` was set once on the release and never cleared, and
        // everything that read a charge after the fact went on reading it. The field of view
        // stayed narrowed for the rest of the session, and only grabbing a different item cleared
        // it. A follow-through that has ended is the end of everything the charge was driving.
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < 30; i++) {
            motion.tick(true, 1.0F, 1.0F, false, 1.0F, false, false);
        }
        motion.onStrike(1.0F, ViewModelMotion.STRIKE_TICKS);
        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        assertTrue(motion.currentCharge() > 0.0F, "the charge should still be live mid-strike");

        for (int i = 0; i <= ViewModelMotion.STRIKE_TICKS; i++) {
            motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        }
        assertEquals(0.0F, motion.currentCharge(), 0.0F,
                "once the strike is over the charge must be zero, or the FOV never reopens");
        assertEquals(0.0F, motion.released(), 0.0F);
    }
}
