package com.cortes.combat.viewmodel;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The ropera's two thrusts, and the difference between them.
 *
 * <p><b>Which axis is which, read out of the vanilla first person transform:</b> the main hand
 * is drawn at {@code translate(0.51, -0.08, -0.75)} so <b>−z is into the screen</b>, and vanilla's
 * verified blocking pose is {@code translate(-0.4786 * side, -0.0944, +0.0573)} which moves half a
 * unit sideways and a twentieth of one in depth, so <b>x is lateral</b>.</p>
 *
 * <p>And the ropera's art is drawn with the <b>blade pointing up</b>, which is the half of the
 * motion that a pure translation cannot supply. A rapier at rest is a lowered guard: the tip is
 * over the player's head. A thrust is therefore ninety degrees of rotation <em>and then</em> a
 * push, and the rotation is the bigger half.</p>
 *
 * <p>These tests exist because the first two versions of this profile were wrong in ways no
 * magnitude assertion could have caught: the travel was on the lateral axis ("se hace de lado"),
 * and then the push was there without the rotation. A number is retunable; an axis and a resting
 * pose are the thing being wrong.</p>
 */
class RoperaThrustTest {

private static Offset strike(WeaponProfile profile) {
        // STRIKE is a bump, so it has to be sampled where the bump is at its peak.
        return ViewModelDefaults.of(profile).evaluate(ViewModelInput.of(0.0F, 1.0F));
    }

@Test
    @DisplayName("it is the straightest thing in the set, by the only measure that means anything")
    void theStraightestWeaponInTheGame() {
        Offset mine = strike(WeaponProfile.ROPERA);
        double mineArc = Math.abs(mine.x()) + Math.abs(mine.yaw()) + Math.abs(mine.roll());

        for (WeaponProfile profile : WeaponProfile.values()) {
            Offset other = strike(profile);
            double arc = Math.abs(other.x()) + Math.abs(other.yaw()) + Math.abs(other.roll());
            assertTrue(arc >= mineArc - 1.0E-6,
                    profile + " sweeps " + arc + " and the ropera " + mineArc
                            + ". The ropera is the precision weapon; if something else is straighter "
                            + "then the ropera's identity is being taken by another item");
        }
    }

@Test
    @DisplayName("the lunge is the only thing in the game that reads its channel")
    void onlyTheRoperaLunges() {
        for (WeaponProfile profile : WeaponProfile.values()) {
            assertEquals(profile == WeaponProfile.ROPERA,
                    ViewModelDefaults.of(profile).reads(Channel.LUNGE),
                    profile + " reads the lunge channel. It is the gate that keeps a ropera's step "
                            + "from drawing on whatever comes next, and a second weapon reading it "
                            + "means the channel is no longer the ropera's identity");
        }
    }

/**
     * The strike's rotation, measured from the resting pose.
     *
     * <p><b>This asserts a range and not a number, on purpose, and it is worth saying why.</b> The
     * first version of the thrust pinned thirty degrees, and the playtest answered "more intensity,
     * more forward" -- so sixty. A test that pins the exact figure cannot survive the player asking
     * for a stronger swing, and the response to that request is not to delete the assertion: it is
     * to assert what the number is <em>for</em>.</p>
     *
     * <p>Two failures are being ruled out at once. Too little and a point that barely moves is a
     * stab with no follow-through, which is not a thrust. Too much and it is back to being the
     * ninety-degree dash the resting pose was introduced to kill -- so the ceiling is the number
     * that must not come back, and it is a ceiling rather than a target for a reason.</p>
     */
    @Test
    @DisplayName("the strike rotates hard, and never far enough to be the dash again")
    void theStrikeRotatesHardButNotLikeADash() {
        ViewModelProfile ropera = ViewModelDefaults.of(WeaponProfile.ROPERA);
        double travel = Math.abs(strike(WeaponProfile.ROPERA).pitch() - ropera.rest().pitch());

        assertTrue(travel > 40.0,
                "the strike rotates " + travel + " degrees from the rest. The playtest asked for "
                        + "more intensity than thirty, and this is the number that answers it. "
                        + "Below forty the blade creeps and a thrust reads as a poke");
        assertTrue(travel < 90.0,
                "and " + travel + " degrees is under the ninety that read as a dash. That figure "
                        + "was the bug: it came from the blade starting vertical, and the resting "
                        + "pose is what took it away. Coming back to it means the thrust has "
                        + "become an arm movement again");
    }

@Test
    @DisplayName("the resting pose is a field on the profile and not a channel")
    void theRestIsNotAChannel() {
        // The reason it cannot be a channel: every channel rests at zero, and one that rested at
        // one would need a special case in every track that reads it. This is a property of the
        // weapon, the same on every frame, read once in the sum.
        assertTrue(ViewModelDefaults.of(WeaponProfile.ROPERA).rest().pitch() < -30.0,
                "the ropera rests held near level, not at the vanilla vertical grip: "
                        + ViewModelDefaults.of(WeaponProfile.ROPERA).rest().pitch());
        for (Channel channel : Channel.values()) {
            assertEquals(0.0F, channel.read(ViewModelInput.RESTING), 1.0E-6,
                    channel + " must still rest at zero. The resting pose lives on the profile "
                            + "precisely so that this stays true for all of them at once");
        }
    }
}
