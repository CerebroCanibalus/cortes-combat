package com.cortes.combat.viewmodel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The dagger's pick: it goes <em>up</em>, and the ropera is still the reference it is measured
 * against.
 *
 * <p><b>This test file asserted the opposite of the weapon twice, and both times the playtest was
 * right.</b> It required more than a third of an item of forward depth, on the reasoning that "the
 * blade goes further forward than it turns" is the shape of a thrust -- which is true, and is the
 * <em>ropera's</em> shape. The dagger was modelled on it as "a third of the ropera's travel" and
 * came out stabbing with the flat of the blade. The report was "it hits with the edge and it should
 * be an upward pick".</p>
 *
 * <p>So the depth assertions are gone and the direction is inverted: the travel is on {@code y}, the
 * depth is small, and the cock drops the <em>hand</em> rather than the point. The ropera's numbers
 * are still here, because "a pick is not a small rapier" is a claim that only means something
 * against the rapier.</p>
 */
class DaggerStabTest {

private static final ViewModelProfile DAGGER =
            ViewModelDefaults.of(WeaponProfile.DAGGER);

private static final ViewModelProfile ROPERA =
            ViewModelDefaults.of(WeaponProfile.ROPERA);

/** The wind-up on its own: every other channel rests at zero, so the sum is this track. */
    private static Offset cocked() {
        return DAGGER.evaluate(ViewModelInput.of(1.0F, 0.0F));
    }

/** The strike on its own. */
    private static Offset driven() {
        return DAGGER.evaluate(ViewModelInput.of(0.0F, 1.0F));
    }

/**
     * It is the ropera's thrust, and its normal strike is not the comparison.
     *
     * <p><b>The ropera's evaluated lunge reads 84 degrees of pitch and that number is a trap.</b>
     * Fifty eight of it is the weapon's rest pose -- its art is drawn with the blade vertical, so it
     * holds that offset permanently -- and only twenty six is movement. Reading the total as
     * rotation is exactly how the first version of the dagger ended up a spin: it counted a pose
     * the weapon was already in as motion.</p>
     */
    @Test
    @DisplayName("it is not a small rapier, and the ropera's own numbers are the reference")
    void itIsNotTheRoperaAtADifferentLength() {
        Offset rapierCut = ROPERA.evaluate(ViewModelInput.of(0.0F, 1.0F));
        assertTrue(Math.abs(rapierCut.pitch()) > 30.0,
                "the ropera's NORMAL strike is " + Math.abs(rapierCut.pitch()) + " degrees of pitch "
                        + "for half an item of depth. It is a cut, and matching a pick against it is "
                        + "how the dagger came out as a spin");

        Offset rapierThrust = ROPERA.evaluate(ViewModelInput.lunging(1.0F));
        assertEquals(84.0, Math.abs(rapierThrust.pitch()), 1.0E-6,
                "and its committed thrust evaluates to 84: fifty eight of rest plus twenty six of "
                        + "actual movement");
        assertEquals(-0.72, rapierThrust.z(), 1.0E-9,
                "with 0.72 of travel, and none of that travel is rest");

        Offset dagger = driven();
        assertTrue(Math.abs(rapierThrust.z()) > Math.abs(dagger.z()) * 2.0,
                "so the dagger covers far less ground forward than the rapier: "
                        + Math.abs(dagger.z()) + " against " + Math.abs(rapierThrust.z())
                        + ". It is not a small rapier, it goes somewhere else");
        assertTrue(dagger.y() > 0.2,
                "and the travel it does have is upward, which is the whole difference");
    }

/** And the whole profile rests at zero, like every other one. */
    @Test
    @DisplayName("the dagger rests at zero")
    void itRestsAtZero() {
        assertTrue(DAGGER.evaluate(ViewModelInput.RESTING).isZero(),
                "a resting dagger is offset " + DAGGER.evaluate(ViewModelInput.RESTING)
                        + ". Every channel rests at zero, so a non-zero rest is a weapon that is "
                        + "never in its pose");
        assertTrue(DAGGER.ownsSwing());
    }
}
