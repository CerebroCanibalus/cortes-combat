package com.cortes.combat.viewmodel;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hand-off, which is the part of the swing that is easy to get wrong and hard to see in code.
 *
 * <p>Two implementations both look plausible and both look broken on screen. A charge that snaps
 * to zero on release teleports the item to rest and then lunges, so the fastest point of the
 * swing has a visible hitch. A charge that stays at one and adds the strike on top sends the item
 * twice as far as it should and never brings it back. These tests pin down the property that
 * rules out both.</p>
 */
class ViewModelMotionTest {

private ViewModelMotion motion;

@BeforeEach
    void setUp() {
        motion = new ViewModelMotion();
    }

/** Drive the clock the way the client tick does. */
    private void tick(boolean holding, float charge) {
        motion.tick(holding, charge, charge, false, 1.0F, false, false);
    }

@Test
    @DisplayName("at rest both channels are zero")
    void restIsRest() {
        tick(false, 0.0F);
        assertEquals(0.0F, motion.windup(), 0.0F);
        assertEquals(0.0F, motion.strike(), 0.0F);
        // **And the reload, which is the third of the three.** Added after shipping the arcabuz
        // with the reload channel stuck at one in every idle frame -- which is exactly the bug this
        // line would have caught, had the test existed. A channel that is correct only while the
        // thing it draws is happening has no rest state, and the rest state is what every other
        // frame reads.
        motion.observeReloading(0.0F);
        assertEquals(0.0F, motion.reload(), 0.0F, "an idle reload channel must be zero, not one");
    }

@Test
    @DisplayName("the wind-up unwinds monotonically across the strike")
    void windUpUnwindsMonotonically() {
        tick(true, 1.0F);
        motion.onStrike(1.0F, ViewModelMotion.STRIKE_TICKS);
        float previous = Float.POSITIVE_INFINITY;
        // One more tick than the strike is long: the release frame is itself a frame of the
        // motion, and the strike is only over once its age has run past the end.
        for (int i = 0; i <= ViewModelMotion.STRIKE_TICKS; i++) {
            tick(false, 0.0F);
            float windup = motion.windup();
            assertTrue(windup <= previous + 1.0E-6F,
                    "the wind-up went back up at tick " + i + ": " + windup + " after " + previous);
            assertTrue(windup >= 0.0F, "the wind-up went negative at tick " + i);
            previous = windup;
        }
        assertEquals(0.0F, motion.windup(), 1.0E-6F, "the wind-up should be gone by the end");
    }

@Test
    @DisplayName("the strike is a bump: it rises, peaks, and comes back to nothing")
    void strikeIsABump() {
        motion.onStrike(1.0F, ViewModelMotion.STRIKE_TICKS);
        float peak = 0.0F;
        for (int i = 0; i <= ViewModelMotion.STRIKE_TICKS; i++) {
            tick(false, 0.0F);
            float value = motion.strike();
            assertTrue(value >= 0.0F && value <= 1.0F, "the strike left 0..1 at tick " + i);
            peak = Math.max(peak, value);
        }
        assertTrue(peak > 0.9F, "the strike should reach its peak, peaked at " + peak);
        assertEquals(0.0F, motion.strike(), 0.0F,
                "the strike must end at zero, or the item stays displaced forever");
    }

/**
     * The whole reload channel, in one place, because it has now been wrong in three distinct ways
     * and a future one would not have been caught by any of the other tests in this file.
     */
    @Test
    @DisplayName("the reload channel is the progress itself: zero at rest, one at the end")
    void theReloadChannelIsTheProgressAndNotItsMirror() {
        motion.observeReloading(0.0F);
        assertEquals(0.0F, motion.reload(), 0.0F, "at rest");

        motion.observeReloading(0.25F);
        assertEquals(0.25F, motion.reload(), 1.0E-6F, "a quarter in");

        motion.observeReloading(0.5F);
        assertEquals(0.5F, motion.reload(), 1.0E-6F,
                "halfway is half, not one -- the shipped version read one here and zero at the ends,"
                        + " which is the inverse of a lean and a weapon that unfolds as it loads");

        motion.observeReloading(1.0F);
        assertEquals(1.0F, motion.reload(), 1.0E-6F, "loaded");
    }
}
