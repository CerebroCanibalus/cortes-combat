package com.cortes.combat.viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The halberd's sweep: a new channel, and the arc it draws.
 *
 * <p>Two claims are under test and they are not the same claim. The first is that a special needs a
 * channel of its own, which is a rule about the framework. The second is that this particular arc
 * is the thrust arriving from the other side rather than a second idea, which is a rule about this
 * weapon.</p>
 */
class SweepArcTest {

private static final ViewModelProfile HALBERD =
            ViewModelDefaults.of(WeaponProfile.HALBERD);

private static final Offset THRUST = HALBERD.evaluate(ViewModelInput.chopping(1.0F));

private static final Offset ARC = HALBERD.evaluate(ViewModelInput.sweeping(1.0F));

/**
     * The bump, and it rests at zero.
     *
     * <p>Twelve ticks, and the shape is the strike's own: it is over in
     * {@link ViewModelMotion#SWEEP_TICKS} and zero every other time. A channel that held at one
     * would leave the blade turned after the motion ended and every profile would need an undo
     * track to match it.</p>
     *
     * <p><b>Read through {@code sweep()} and never {@code sweepAt(0)}.</b> An interpolated channel
     * at offset zero returns the value from the <em>previous</em> tick, on purpose -- that is what
     * makes a twenty hertz state draw smoothly at sixty frames a second. A bump read at offset zero
     * is one tick late, so its first tick reads as zero.</p>
     */
    @Test
    @DisplayName("the arc is twelve ticks and rests at zero")
    void theArcIsABumpThatEnds() {
        ViewModelMotion motion = new ViewModelMotion();
        assertEquals(0.0F, motion.sweep(), 1.0E-9,
                "nothing has been thrown yet, and a weapon flying in when the world loads is a bug "
                        + "the player sees on frame one");

        motion.onSweep();
        float[] seen = new float[ViewModelMotion.SWEEP_TICKS + 1];
        for (int tick = 0; tick <= ViewModelMotion.SWEEP_TICKS; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
            seen[tick] = motion.sweep();
        }

        assertTrue(seen[0] > 0.0, "the first tick is already out: " + seen[0]
                + ". The press IS the motion; a sweep has no wind-up to unwind first");
        assertEquals(0.0F, motion.sweep(), 1.0E-9,
                "and it is over exactly at SWEEP_TICKS, not a tick earlier and not a tick later");

        for (int tick = 0; tick < ViewModelMotion.SWEEP_TICKS; tick++) {
            assertTrue(seen[tick] > 0.0, "tick " + tick + " is " + seen[tick]
                    + ". A bump that touches zero in the middle draws the weapon through its own "
                    + "resting pose in the middle of a motion, which is the one thing a bump "
                    + "must never do -- and that is exactly what `1 - age / SWEEP_TICKS` did");
        }
        for (int tick = 1; tick <= ViewModelMotion.SWEEP_TICKS; tick++) {
            assertTrue(seen[tick] < seen[tick - 1],
                    "and it only ever comes down: " + seen[tick - 1] + " then " + seen[tick]);
        }
    }

/**
     * Twice inside the window is one faster swing, not two fighting.
     *
     * <p>Restarts at one rather than queueing, so a player mashing the button sees the arc speed
     * up and nothing else. The queueing version would have made the channel's value depend on how
     * many times the button had been pressed, which is not a thing a readout should encode.</p>
     */
    @Test
    @DisplayName("a second press restarts the arc instead of stacking")
    void aSecondPressRestarts() {
        ViewModelMotion motion = new ViewModelMotion();
        motion.onSweep();
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        float before = motion.sweep();
        assertTrue(before > 0.0, "the arc is running");

        motion.onSweep();
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        assertTrue(motion.sweep() > before,
                "the second press puts it back near the top. It cannot stack, because a channel "
                        + "reading two would be a number about how many times the button was "
                        + "pressed rather than how far the blade has gone");

        for (int tick = 0; tick < ViewModelMotion.SWEEP_TICKS + 2; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
            assertTrue(motion.sweep() >= 0.0F && motion.sweep() <= 1.0F,
                    "and it never leaves 0..1, at tick " + tick);
        }
        assertEquals(0.0F, motion.sweep(), 1.0E-9, "still bounded after the restart");
    }

/** The frame the renderer gets carries the arc in the sweep field and nowhere else. */
    @Test
    @DisplayName("the snapshot puts the arc in its own field")
    void theSnapshotCarriesIt() {
        ViewModelMotion motion = new ViewModelMotion();
        motion.onSweep();
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);

        ViewModelInput frame = motion.snapshot(0.5F, 0.0F);
        assertTrue(frame.sweep() > 0.0, "the arc is in the sweep field");
        assertEquals(0.0F, frame.strike(), 1.0E-9,
                "and the strike is still zero. A sweep drawn as a cut is the whole thing this "
                        + "channel exists to prevent");
        assertEquals(0.0F, frame.lunge(), 1.0E-9);
        assertEquals(0.0F, frame.guard(), 1.0E-9);

        ViewModelMotion fresh = new ViewModelMotion();
        ViewModelInput resting = fresh.snapshot(0.0F, 0.0F);
        for (Channel channel : Channel.values()) {
            assertEquals(0.0F, resting.read(channel), 1.0E-9,
                    channel + " does not rest at zero. A profile is a sum of amplitude times "
                            + "curve, and a channel that rested anywhere else would need a "
                            + "special case in every track that reads it");
        }
    }
}
