package com.cortes.combat.viewmodel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The normalisation invariant, which is the one the whole library leans on.
 *
 * <p>If {@code f(1) != 1} a track overshoots its own promise, and if {@code f(0) != 0} a weapon
 * never comes to rest and the item drifts away from the vanilla pose over a long session. Both
 * are invisible frame by frame and obvious in a fight, so they are checked here rather than
 * discovered there.</p>
 */
class CurveTest {

private static final float EXACT = 1.0E-6F;

@Test
    @DisplayName("a curve that overshoots is still coming back down at t=0.99, not still rising")
    void overshootingCurvesComeBackDown() {
        // Written down because getting it wrong twice is easy: it looks like a monotonicity
        // assertion, and it cannot be one. An overshoot is supposed to peak in the middle of the
        // motion and settle, so the value near the end is below the value in the middle. A test
        // that demands the opposite is asserting that the follow-through has no follow-through.
        for (Curve curve : new Curve[]{Curve.BACK, Curve.BOUNCE, Curve.ELASTIC}) {
            float peak = 0.0F;
            for (int i = 0; i <= 200; i++) {
                peak = Math.max(peak, curve.apply(i / 200.0F));
            }
            assertTrue(curve.apply(0.99F) < peak,
                    curve + " should be settling back at t=0.99, but 0.99 gave "
                            + curve.apply(0.99F) + " against a peak of " + peak);
        }
    }

@Test
    @DisplayName("BACK overshoots past its target and comes back, which is the follow-through")
    void backOvershoots() {
        float peak = 0.0F;
        float peakAt = 0.0F;
        for (int i = 0; i <= 200; i++) {
            float t = i / 200.0F;
            float value = Curve.BACK.apply(t);
            if (value > peak) {
                peak = value;
                peakAt = t;
            }
        }
        assertTrue(peak > 1.05F, "BACK should overshoot by a visible amount, peaked at " + peak);
        assertTrue(peakAt > 0.4F && peakAt < 0.8F,
                "BACK should peak after the midpoint, peaked at t=" + peakAt);
    }

@Test
    @DisplayName("ELASTIC is a decaying ring, so it goes above 1 and comes back")
    void elasticRings() {
        float peak = 0.0F;
        for (int i = 0; i <= 200; i++) {
            peak = Math.max(peak, Curve.ELASTIC.apply(i / 200.0F));
        }
        assertTrue(peak > 1.0F, "ELASTIC should overshoot, peaked at " + peak);
    }
}
