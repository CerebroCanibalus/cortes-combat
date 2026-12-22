package com.cortes.combat.particle;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sabre's double, as numbers.
 *
 * <p>The player reported being able to tell the damage was doubled and unable to see why, which is
 * the exact failure of a number without a picture. The fix is a second cut a beat after the first,
 * and this pins the three properties that make it read as <em>twice</em> rather than as one cut
 * with extra brightness.</p>
 *
 * <p><b>These live on {@link SlashTiming} and not on the particle's options</b>, because the
 * options record implements {@code ParticleOptions} and a bare JVM cannot load it. The first
 * version of this test touched the options directly and died with {@code error: cannot access
 * ParticleOptions} -- which is the game being absent, not a value being wrong, and a test that
 * cannot run teaches nobody anything.</p>
 */
class SlashTimingTest {

/**
     * The second cut goes to the side, because two of the same sprite in the same place are one
     * shape drawn twice -- however far apart in time.
     *
     * <p>The gap alone cannot carry this. The player reads the silhouette, and the silhouette of
     * the second cut is identical to the first one's, so no amount of waiting turns one shape into
     * two. Moving it across is what does.</p>
     */
    @Test
    @DisplayName("and it is drawn beside the first, not on top of it")
    void theSecondCutIsBesideTheFirst() {
        double[] forward = {0.0, 1.0};
        double[] sideways = SlashTiming.secondCutOffset(forward);

        assertEquals(0.5, Math.hypot(sideways[0], sideways[1]), 1.0E-6,
                "half a block, which puts the pair across the body of the thing that was cut");
        assertEquals(0.0, sideways[1], 1.0E-6,
                "and NOT along the swing: a cut further down the same line is indistinguishable "
                        + "from the same cut drawn twice, because the player has no frame of "
                        + "reference for where the blade already went");
        assertTrue(sideways[0] != 0.0,
                "so it really is across, and not a no-op offset that leaves the two stacked");

        // Unit length in, half a block out, whatever the aim.
        for (int degrees = 0; degrees <= 360; degrees += 15) {
            double rad = Math.toRadians(degrees);
            double[] aim = {Math.sin(rad), Math.cos(rad)};
            double[] offset = SlashTiming.secondCutOffset(aim);
            assertEquals(0.5, Math.hypot(offset[0], offset[1]), 1.0E-6,
                    "at " + degrees + " degrees the offset came out "
                            + Math.hypot(offset[0], offset[1]));
        }

        // And a degenerate aim is survivable rather than a NaN reaching the spawn call.
        double[] broken = SlashTiming.secondCutOffset(new double[]{0.0, 0.0});
        assertEquals(0.0, Math.hypot(broken[0], broken[1]), 1.0E-6);
    }

/**
     * The wait is added to the strip, never taken out of it.
     *
     * <p>This is the one that is easy to get backwards and impossible to see. Measuring a delayed
     * slash's animation against its full lifetime starts it a third of the way through the strip,
     * so the second cut appears pre-faded and cuts out -- which reads as a second, <em>weaker</em>
     * hit. That is worse than showing one hit at all, because it tells the player the weapon has a
     * light swing and a heavy one rather than that it swung twice.</p>
     */
    @Test
    @DisplayName("a delayed slash still lives long enough to play its whole strip")
    void theWaitIsAddedNotSubtracted() {
        for (int delay : new int[]{0, SlashTiming.DOUBLE_GAP_TICKS, 5}) {
            int total = SlashTiming.totalTicks(delay);
            assertEquals(SlashTiming.STRIP_TICKS, total - delay,
                    "delay=" + delay + ": the strip gets its full " + SlashTiming.STRIP_TICKS
                            + " ticks on top of the wait, not " + (SlashTiming.STRIP_TICKS - delay)
                            + " ticks squeezed into it");
            assertTrue(total > delay,
                    "delay=" + delay + ": and it has to still be alive once the wait is over, or "
                            + "the second cut never appears at all");
        }
    }
}
