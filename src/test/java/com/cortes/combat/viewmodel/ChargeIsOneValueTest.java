package com.cortes.combat.viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Properties the charge has to have for the wind-up, the animation and the field of view to be
 * one thing instead of three that happen to be near each other.
 *
 * <p>Each of these broke silently at some point: the tests were green while the fist was visibly
 * stuttering, while the world zoomed in and out on every tap, and while a two-tick click drew a
 * sliver of charge bar. None of the assertions below is a number somebody typed.</p>
 */
class ChargeIsOneValueTest {

private static final int TICKS = ViewModelMotion.STRIKE_TICKS;

/** Charges for a while, releases, and returns the motion. */
    private static ViewModelMotion releasedAt(float charge) {
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < 30; i++) {
            motion.tick(true, 1.0F, 1.0F, false, 1.0F, false, false);
        }
        motion.onStrike(charge, TICKS);
        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        return motion;
    }

@Test
    @DisplayName("a hold below the threshold moves the wind-up and not the charge")
    void theWindupIsRawAndTheChargeIsNot() {
        // The same hold at two resolutions, and they disagree on purpose.
        //
        // The wind-up is raw so the weapon starts moving on frame one: the playtest said the
        // cocking "starts very late, only in the last part of the charge", and a wind-up that
        // sits at zero for four ticks does exactly that.
        //
        // The charge is thresholded so the camera stays still during a tap: a two tick click is
        // one twenty-fourth of a charge and the camera used to close on it. That is what "any
        // attack starts the charge" turned out to be, on both sides. One number cannot answer
        // both questions, and reading the raw one where the thresholded one belongs is exactly
        // the mistake worth pinning down.
        ViewModelMotion motion = new ViewModelMotion();
        motion.tick(true, 0.08F, 0.0F, false, 1.0F, false, false);

        assertTrue(motion.snapshot(0.0F, 0.0F).windup() > 0.0F,
                "the wind-up has to move on a hold this short, or the press gets no feedback");
        assertEquals(0.0F, motion.currentCharge(), 0.0F,
                "and that same hold must not register as a charge, or the camera closes on every "
                        + "ordinary click");
    }

@Test
    @DisplayName("the draw-back never jumps up on the frame the swing starts")
    void theHandOffNeverJumpsUp() {
        // Continuity, without a tolerance. A jump *up* at the hand-off is the bug: the swing used
        // to unwind from the floored amplitude, so a two tick click went from nothing to most of
        // the draw-back in one frame. A hair of downward discontinuity is invisible, so asserting
        // the direction is enough and no number is needed.
        ViewModelMotion motion = new ViewModelMotion();
        for (int i = 0; i < 30; i++) {
            motion.tick(true, 1.0F, 1.0F, false, 1.0F, false, false);
        }
        float endOfHold = motion.snapshot(0.99F, 0.0F).windup();

        motion.onStrike(1.0F, TICKS);
        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        float startOfStrike = motion.snapshot(0.0F, 0.0F).windup();

        assertTrue(startOfStrike <= endOfHold + 1.0E-5F,
                "the strike has to unwind from where the hold got to, so it went up from "
                        + endOfHold + " to " + startOfStrike);
    }
}
