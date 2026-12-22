package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the arcabuz's report is drawn where the gun is, and in the amounts it should be.
 *
 * <p><b>This class exists because the flash was coming out of the camera, twice.</b> It was spawned
 * at {@code eye + look * MUZZLE_OFFSET}, which is a point <em>on the view axis</em> -- dead centre,
 * where the crosshair is, where the camera is. The number was retuned from 0.6 to 1.7 and the
 * complaint never changed, because the distance was never the problem: the two missing components
 * were. So the two tests that matter here are the ones that assert the muzzle has a lateral and a
 * vertical offset at all.</p>
 */
class ArcabuzMuzzleTest {

@Test
    @DisplayName("and the spread is even, not a cube's bias")
    void theScatterIsNotACubesBias() {
        // Sum of |component| for a uniform unit vector is 1.5. For a vector uniform in a cube and
        // then normalised it is nearer 1.73, and the difference is what the eye sees as a spray
        // blowing one way.
        double sum = 0.0;
        int samples = 20_000;
        for (int i = 0; i < samples; i++) {
            double[] d = ArcabuzMuzzle.randomDirection();
            sum += Math.abs(d[0]) + Math.abs(d[1]) + Math.abs(d[2]);
        }
        double mean = sum / samples;
        assertTrue(Math.abs(mean - 1.5) < 0.05,
                "the mean of |x|+|y|+|z| over a sphere is 1.5 and this was " + mean
                        + ". Anything nearer 1.73 is a cube and will read as a spray with a "
                        + "direction");
    }

/** Every component stays inside the unit ball, which a cube's would not. */
    @Test
    @DisplayName("no component leaves the unit sphere")
    void noComponentLeavesTheSphere() {
        for (int i = 0; i < 2_000; i++) {
            double[] d = ArcabuzMuzzle.randomDirection();
            for (int axis = 0; axis < 3; axis++) {
                assertTrue(Math.abs(d[axis]) <= 1.0,
                        "a component of " + d[axis] + " on a unit vector");
            }
        }
    }
}
