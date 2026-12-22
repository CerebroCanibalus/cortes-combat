package com.cortes.combat.viewmodel;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sword, swept a whole swing, and the property that catches both broken hand-offs.
 *
 * <p>The individual pieces are already covered. What is left is the thing you can only see by
 * playing the whole motion, and that is the per-frame continuity: a swing that reads as one
 * motion cannot teleport between two positions. That single assertion fails on the naive
 * "charge snaps to zero on release" implementation, which is the bug the design is most likely to
 * regress into, and it does so with a number rather than with a playtest.</p>
 */
class SwordViewModelTest {

/**
     * The rate the motion is actually drawn at, which is the frame rate and not the tick rate.
     *
     * <p>Sampling per tick is a coarser question, and it would have passed even before the
     * viewmodel learned to interpolate, which is exactly the bug the hand-off test exists for.</p>
     */
    private static final float RENDER_STEP = 1.0F / 60.0F;

private static final int CHARGE_TICKS = 25;

private ViewModelProfile sword;

private ViewModelMotion motion;

@BeforeEach
    void setUp() {
        sword = ViewModelDefaults.of(WeaponProfile.SWORD);
        motion = new ViewModelMotion();
    }

/**
     * Every profile the mod ships is reachable and non-empty.
     *
     * <p>Names all five families explicitly rather than counting, because a count cannot say which
     * one is missing: "5 profiles" passes with the ropera absent and the daga listed twice.</p>
     */
    @Test
    @DisplayName("all five new families have a viewmodel, and four of them rest at the vanilla pose")
    void everyNewFamilyHasAViewModel() {
        for (WeaponProfile profile : List.of(WeaponProfile.ROPERA, WeaponProfile.DAGGER,
                WeaponProfile.SABRE, WeaponProfile.HALBERD, WeaponProfile.WARHAMMER)) {
            ViewModelProfile viewModel = ViewModelDefaults.of(profile);
            assertFalse(viewModel.isEmpty(), profile + " should have a viewmodel");

            // Four of the five contribute exactly nothing at rest, and that is the reason one
            // missing from the table is a correct outcome rather than a gap.
            //
            // The ropera is the exception and it is not one: its art is drawn with the blade
            // pointing up, so the vanilla grip is a lowered guard and every thrust had to spend
            // ninety degrees to become level, which the playtest called a dash. It is held level
            // at rest instead, which is a constant on the profile rather than a channel -- a
            // channel resting at one would have needed a special case in every track that reads
            // it. So "rests at the vanilla pose" is now a claim about four weapons, not five, and
            // saying so here is what stops somebody reading this and "fixing" the ropera.
            if (profile == WeaponProfile.ROPERA) {
                assertFalse(viewModel.evaluate(ViewModelInput.RESTING).isZero(),
                        "the ropera is held level at rest, so it is NOT at the vanilla pose. If "
                                + "this fails, something changed its resting pose and the thrust's "
                                + "rotation has to be re-derived with it");
                assertFalse(viewModel.idleFor(ViewModelInput.RESTING),
                        "a resting pose is a pose: skipping it puts the weapon back in the "
                                + "vanilla grip, which is the subtly-wrong viewmodel case");
            } else {
                assertTrue(viewModel.evaluate(ViewModelInput.RESTING).isZero(),
                        profile + " moves the item while the player stands still");
                assertTrue(viewModel.idleFor(ViewModelInput.RESTING),
                        profile + " is not idle at rest");
            }
        }
    }

@Test
    @DisplayName("the wind-up never loses more than a tick's worth in one frame")
    void windUpUnwindsWithoutAJump() {
        // The whole hand-off, and the only test of it.
        //
        // A first attempt asserted continuity on the *composed* offset, with a bound in item
        // units. It was wrong twice over and both errors are worth keeping. Folding degrees into
        // item units needs an arbitrary equivalence, and the number that came out was tight enough
        // to reject the strike's own fast first frames. Worse, the bound had to be derived from the
        // sword's current numbers, and those numbers are written rather than played, so the test
        // would have failed on every retune. A test coupled to provisional data is worse than no
        // test: it trains you to change the test.
        //
        // The invariant belongs on the channel instead. "The wind-up does not lose more than a
        // tick's worth in a frame" is exact, independent of the profile, and the naive hand-off
        // violates it by dropping the whole wind-up at once.
        float worst = 0.0F;
        for (int tick = 0; tick <= CHARGE_TICKS; tick++) {
            motion.tick(true, Math.min(1.0F, (tick + 1) / (float) (CHARGE_TICKS + 1)), Math.min(1.0F, (tick + 1) / (float) (CHARGE_TICKS + 1)), false, 1.0F, false, false);
        }
        motion.onStrike(1.0F, ViewModelMotion.STRIKE_TICKS);
        float previous = motion.windup();
        for (int tick = 0; tick < ViewModelMotion.STRIKE_TICKS + 1; tick++) {
            motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
            for (int sub = 0; sub < 4; sub++) {
                float value = motion.snapshot(sub / 4.0F, 0.0F).windup();
                worst = Math.max(worst, Math.abs(previous - value));
                previous = value;
            }
        }
        float perTick = 1.0F / ViewModelMotion.STRIKE_TICKS;
        assertTrue(worst <= perTick + 0.01F,
                "the wind-up dropped " + String.format("%.3f", worst)
                        + " in a single frame, which is the teleport at the release");
    }

@Test
    @DisplayName("the strike is felt in its first frames, not ramped in")
    void theStrikeLandsEarly() {
        // The design ask was "it hits hard". A strike that eases in reads as a slow camera move,
        // so most of the travel has to happen in the first couple of frames of the release.
        for (int i = 0; i < CHARGE_TICKS + 1; i++) {
            motion.tick(true, Math.min(1.0F, (i + 1) / (float) (CHARGE_TICKS + 1)), Math.min(1.0F, (i + 1) / (float) (CHARGE_TICKS + 1)), false, 1.0F, false, false);
        }
        motion.onStrike(1.0F, ViewModelMotion.STRIKE_TICKS);
        motion.tick(false, 0.0F, 0.0F, false, 1.0F, false, false);
        double atStart = depth(sword.evaluate(motion.snapshot(0.0F, 0.0F)));
        double afterTwo = depth(sword.evaluate(motion.snapshot(0.5F, 0.0F)));
        assertTrue(afterTwo > atStart * 2.0,
                "half a frame into the release the item should have moved most of the way, went "
                        + String.format("%.3f", atStart) + " to " + String.format("%.3f", afterTwo));
    }

@Test
    @DisplayName("the tremble is not there at rest and is unmistakable at full charge")
    void theTrembleIsAChargeTremble() {
        ViewModelInput atRest = new ViewModelInput(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,  0.0F, 0.0F, false, 0.0F, 1);
        assertTrue(sword.evaluate(atRest).isZero(), "a sheathed sword does not shake");

        // Sweep a second of shaking at render rate and measure how far the pitch wanders. The
        // range, not the magnitude: the wind-up parks the sword at minus thirty five degrees and
        // the tremble rides on top of that, so an absolute reading would be measuring the wind-up.
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int frame = 0; frame < 60; frame++) {
            Offset offset = sword.evaluate(
                    new ViewModelInput(1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,  0.0F, 0.0F, true, frame * RENDER_STEP, 3));
            min = Math.min(min, (float) offset.pitch());
            max = Math.max(max, (float) offset.pitch());
        }
        float spread = max - min;
        assertTrue(spread > 1.0F,
                "a fully charged sword should be visibly trembling, pitch spanned "
                        + String.format("%.2f", spread) + " degrees");
        assertTrue(spread < 12.0F,
                "and not vibrating itself out of the player's hands, pitch spanned "
                        + String.format("%.2f", spread) + " degrees");
    }

/** How far forward of the resting pose the item is. Negative means drawn back. */
    private static double depth(Offset offset) {
        return offset.z();
    }

private static double distance(Offset a, Offset b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double dz = b.z() - a.z();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
