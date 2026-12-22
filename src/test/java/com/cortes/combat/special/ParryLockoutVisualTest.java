package com.cortes.combat.special;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.viewmodel.Channel;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelMotion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The parry lockout reuses the guard's collapse, and the reuse is where it could break.
 *
 * <p>The idea is that the player already knows this motion -- it is what a shield does when it
 * gets knocked down -- and the sabre saying the same thing for a different reason needs no new
 * vocabulary. The length carries the time: the blade drops off line on the press and comes back
 * as the five seconds run out, which makes the weapon returning the recharge indicator.</p>
 *
 * <p>What can go wrong is the <b>edge</b>, and it is the same edge {@code observeStagger} got
 * wrong once. A bump driven off a descending counter restarts on every tick of that counter, and a
 * hundred tick bump held at its first hundredth is a weapon parked off line with no way back.</p>
 */
class ParryLockoutVisualTest {

private static final int COOLDOWN = 100;

private static ViewModelMotion pressed() {
        ViewModelMotion motion = new ViewModelMotion();
        // What the server sends on the press: the window opens and the full lockout starts.
        motion.observeParry(true, COOLDOWN);
        return motion;
    }

private static void advance(ViewModelMotion motion, int ticks) {
        for (int i = 0; i < ticks; i++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        }
    }

@Test
    @DisplayName("and it comes back over the guard's fall, on the tick the lockout ends")
    void endsWithTheLockout() {
        ViewModelMotion motion = pressed();
        advance(motion, COOLDOWN - ViewModelMotion.GUARD_FALL_TICKS);
        assertEquals(1.0F, motion.guardBreak(), 1.0E-6,
                "the return starts a fall before the end, which is what makes it readable as a "
                        + "countdown rather than as a switch");

        advance(motion, ViewModelMotion.GUARD_FALL_TICKS / 2);
        float halfway = motion.guardBreak();
        assertTrue(halfway > 0.0F && halfway < 1.0F,
                "and it is part way back halfway through the fall: " + halfway);

        advance(motion, ViewModelMotion.GUARD_FALL_TICKS);
        assertEquals(0.0F, motion.guardBreak(), 1.0E-6,
                "and on the tick the lockout runs out the weapon is back on line, which is the "
                        + "player learning they can parry again without reading a number");
    }

@Test
    @DisplayName("the sabre reads the same collapse the guard does")
    void theSabreHasTheTrack() {
        assertTrue(ViewModelDefaults.of(WeaponProfile.SABRE).tracks().stream()
                        .anyMatch(t -> t.channel() == Channel.BREAK),
                "without a BREAK track the sabre would have a lockout signal and no lockout "
                        + "motion: the component is in place and its consumer is missing, which "
                        + "is the failure the viewmodel had once with ropera() and dagger()");
    }

@Test
    @DisplayName("and the sword's collapse and the sabre's are the same numbers")
    void sameShapeAsTheSword() {
        var sword = ViewModelDefaults.of(WeaponProfile.SWORD).tracks().stream()
                .filter(t -> t.channel() == Channel.BREAK).findFirst().orElseThrow();
        var sabre = ViewModelDefaults.of(WeaponProfile.SABRE).tracks().stream()
                .filter(t -> t.channel() == Channel.BREAK).findFirst().orElseThrow();

        assertEquals(sword.amplitude(), sabre.amplitude(),
                "the same motion with different numbers is a second thing to learn, and a player "
                        + "holding a sabre and a shield should not have to work out that the two "
                        + "unavailable motions are the same unavailable motion");
    }
}
