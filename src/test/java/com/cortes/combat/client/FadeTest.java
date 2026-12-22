package com.cortes.combat.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The damage overlay's fade, and the one property the broken version did not have.
 *
 * <p>The playtest reported two symptoms as separate -- the vignette strobes, and it feels laggy --
 * and they are one bug. The fade was {@code alpha + (target - alpha) * dt * SPEED}: correct at
 * sixty frames a second, and wrong the moment a frame takes longer than a sixth of a second, because
 * the factor passes one and the alpha <b>overshoots its target</b>. It corrects on the next frame
 * and overshoots again after that, and because the oscillation only happens during a hitch, a
 * stutter causes the strobe and the strobe reads as more stutter.</p>
 *
 * <p>No speed constant fixes that, because the fault is the shape of the interpolation rather than
 * its rate. Three rounds of tuning the rate would have moved it without ever removing it.</p>
 */
class FadeTest {

/** The bound that matters: the result stays between the two inputs, for ANY delta. */
    @Test
    @DisplayName("never passes the target, however long the frame was")
    void neverOvershoots() {
        float[][] pairs = {{0.0F, 1.0F}, {1.0F, 0.0F}, {0.3F, 0.9F}, {0.9F, 0.1F}};
        // From a sixty frame hitch all the way to a tab that was in the background for a minute.
        double[] deltas = {1.0 / 60.0, 1.0 / 30.0, 0.2, 0.5, 1.0, 5.0, 60.0};

        for (float[] pair : pairs) {
            for (double dt : deltas) {
                float result = Fade.toward(pair[0], pair[1], 6.0F, dt);
                float low = Math.min(pair[0], pair[1]) - 1.0E-4F;
                float high = Math.max(pair[0], pair[1]) + 1.0E-4F;
                assertTrue(result >= low && result <= high,
                        "from " + pair[0] + " toward " + pair[1] + " with a " + dt
                                + " second frame gave " + result + ", which is outside the "
                                + "interval. That is the strobe");
            }
        }
    }

@Test
    @DisplayName("decays to zero without ever going negative")
    void neverGoesNegative() {
        for (double dt : new double[]{1.0 / 60.0, 0.5, 3.0, 30.0}) {
            float result = Fade.decay(0.8F, 5.0F, dt);
            assertTrue(result >= 0.0F && result <= 0.8F,
                    "0.8 decayed by " + dt + " gave " + result);
        }
        // A value that is already zero stays zero rather than going negative and being clamped
        // back, which is what a subtraction based fade does.
        assertEquals(0.0F, Fade.decay(0.0F, 5.0F, 1.0 / 60.0));
        assertEquals(0.0F, Fade.decay(-1.0F, 5.0F, 1.0 / 60.0));
    }
}
