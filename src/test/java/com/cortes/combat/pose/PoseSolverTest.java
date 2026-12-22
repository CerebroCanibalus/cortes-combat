package com.cortes.combat.pose;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.thirdperson.BodyPose;
import com.cortes.combat.viewmodel.Offset;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelInput;
import com.cortes.combat.viewmodel.ViewModelProfile;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That {@link PoseSolver} is a pure function of its state, and that each of its four gates is a
 * question about the profile rather than a name.
 *
 * <h2>Why this can run with nothing else loaded</h2>
 *
 * <p>Everything {@link PoseSolver} touches is a project record -- {@link PoseState},
 * {@link ViewModelInput}, {@link BodyPose}, {@link WeaponProfile}, {@link GuardProfile} -- and
 * {@code ChargeProfile} only reaches for {@code Mth} inside {@code multiplierFor}, which this never
 * calls. The old version read an {@code AbstractClientPlayer} and a static viewmodel singleton, so
 * <b>none of the logic below had a test at all</b>: it was a hundred lines of gating decided by
 * playtests, and the one time a gate was wrong -- the sabre's parry, present in the viewmodel and
 * absent from the body -- it was a playtest that reported it, which is the slowest possible
 * verification loop.</p>
 */
class PoseSolverTest {

/** A charge profile that can charge, so the charging gate is open. */
    private static final ChargeProfile CHARGES = new ChargeProfile(true, 1.0F, 40);

private static PoseState holding(WeaponProfile weapon, ViewModelInput frame) {
        ViewModelProfile profile = ViewModelDefaults.of(weapon);
        return new PoseState(weapon, CHARGES, GuardProfile.NONE, false, frame, profile);
    }

// ---------------------------------------------------------------- the four gates

    /**
     * The chop has to take the arm <em>away</em> from the wind-up, not sit on top of it.
     *
     * <p><b>The guard has to bite, and this is how it bites.</b> A wind-up at -104 under a chop at
     * -85 is -189, which is past vertical: the somersault this project already shipped once, in the
     * arm rather than in the item. If someone changes the chop from a replacement to an addition,
     * this goes red.</p>
     */
    @Test
    @DisplayName("the chop replaces the wind-up instead of adding to it")
    void theChopReplacesTheWindup() {
        WeaponProfile axe = WeaponProfile.AXE;

        // **Both channels open at once, and that is the whole reason this frame exists.**
        //
        // The first version of this test asked for `chopping(1.0F)`, which opens CHOP and leaves
        // WINDUP at zero, and then I sabotaged the solver into always applying the wind-up and
        // *the build stayed green*. Not because the sabotage was invisible: because the frame never
        // had a wind-up to see. `charging` returns NONE below the first step, so both branches of
        // the ternary answered the same thing.
        //
        // The state this is copied from is the one the game is actually in: the player is holding
        // the attack button *and* the chop has come down. Both are open, the arm writes its pitch
        // twice, and that is the only frame where replacing and adding differ.
        ViewModelInput bothAtOnce = new ViewModelInput(
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, false, 0.0F, 1);

        float alone = Math.abs(PoseSolver.body(holding(axe, ViewModelInput.of(1.0F, 0.0F)))
                .rightArmPitch());
        float underChop = Math.abs(PoseSolver.body(holding(axe, bothAtOnce)).rightArmPitch());

        // **The sum, stated as a sum, because that is what would break.**
        //
        // CHOP_ARM_PITCH is -140 and CHARGE_ARM_PITCH is -104, both read out of BodyPoses. Added,
        // that is -244: past vertical, over the player's own head. So the assertion is not "the
        // chop is under some ceiling" -- a ceiling of 120 is a number I made up and the chop is
        // legitimately at 140 -- it is that the chop's pitch IS the chop, with the wind-up's 104
        // nowhere in it.
        assertEquals(140.0F, underChop, 0.0F,
                "mid-chop the arm is at exactly CHOP_ARM_PITCH. This is not a ceiling check: the "
                        + "chop is legitimately at 140, and what is illegitimate is 140 plus the "
                        + "104 of CHARGE_ARM_PITCH = 244, which is past vertical and is the "
                        + "somersault this project shipped once. If this number is " + (alone + 140)
                        + " the replacement became an addition");

        // And the direct statement: with the chop running there is no charge arm at all.
        assertEquals(0.0F, PoseSolver.body(holding(axe, bothAtOnce)).leftArmPitch(),
                "the off arm must be untouched by a chop. A chop is the weapon arm's fall, and the "
                        + "off arm coming up with it is the 'converged on the chest' shape the "
                        + "guard pose had once");
    }

/**
     * A weapon with no CHOP track swings as a thrust; one with a CHOP track falls.
     *
     * <p><b>Two profiles with the same strike input and different arms.</b> The dagger has no CHOP
     * and the warhammer has one, and the playtest called the dagger's bump excellent and reported
     * the axe "starting from below and going up" twice -- once for the normal hit and once for the
     * release. That difference is this gate.</p>
     */
    @Test
    @DisplayName("the chop track decides whether the swing falls or thrusts")
    void theChopTrackDecidesTheSwingShape() {
        ViewModelInput strike = ViewModelInput.of(0.0F, 1.0F);

        BodyPose dagger = PoseSolver.body(holding(WeaponProfile.DAGGER, strike));
        BodyPose hammer = PoseSolver.body(holding(WeaponProfile.WARHAMMER, strike));

        assertNotEquals(dagger.rightArmPitch(), hammer.rightArmPitch(),
                "the dagger has no CHOP track and the warhammer has one, so with the same strike "
                        + "input the two have to hold the arm at different heights. Equal pitches "
                        + "means the gate is dead and every weapon is doing the same swing, which "
                        + "is the bug the channel was written for");
    }

/**
     * The shield is vanilla's and this does not touch it.
     *
     * <p><b>Same state, one flag.</b> A raised shield already has an arm and an animation, so a
     * pose on top moves the arm the shield is held in -- which is the same mistake as moving the
     * shield during a sword charge.</p>
     */
    @Test
    @DisplayName("a vanilla shield in the main hand gets no guard pose of ours")
    void theShieldIsVanillas() {
        GuardProfile shield = new GuardProfile(3, 90.0F, 40, 20);
        ViewModelInput guarding = ViewModelInput.guarding(1.0F);

        ViewModelProfile sword = ViewModelDefaults.of(WeaponProfile.SWORD);
        BodyPose withSword = PoseSolver.body(
                new PoseState(WeaponProfile.SWORD, CHARGES, shield, false, guarding, sword));
        BodyPose withShield = PoseSolver.body(
                new PoseState(WeaponProfile.SWORD, CHARGES, shield, true, guarding, sword));

        assertNotEquals(BodyPose.NONE, withSword,
                "a sword with a guard profile and the guard channel open has to raise the arm");
        assertEquals(BodyPose.NONE, withShield,
                "and a vanilla shield in the same state has to be left entirely to vanilla. This "
                        + "is the flag's whole job: a raised shield has an arm already and ours "
                        + "would move the arm it is held in");
    }
}
