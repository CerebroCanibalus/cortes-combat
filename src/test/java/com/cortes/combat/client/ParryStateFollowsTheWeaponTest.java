package com.cortes.combat.client;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.viewmodel.Channel;
import com.cortes.combat.viewmodel.ViewModelDefaults;
import com.cortes.combat.viewmodel.ViewModelMotion;
import com.cortes.combat.viewmodel.ViewModelProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The parry's channels are global; the state that drives them is the player's, not the item's.
 *
 * <p>That mismatch is the whole of the playtest report: parry with the sabre, pick up a sword,
 * and the sword plays the sabre's lockout for the five seconds it had left. The lockout rides
 * {@code BREAK}, and the sword reads {@code BREAK} for its guard -- so the sword collapsed for
 * five seconds and the player read it as a guard stuck down and switched weapons twice more.</p>
 *
 * <p>The fix is a gate on "does this profile have anything to do with the parry", and these are
 * the tests that hold it there.</p>
 */
class ParryStateFollowsTheWeaponTest {

private static final int LOCKOUT = 100;

private static ViewModelProfile profile(WeaponProfile p) {
        return ViewModelDefaults.of(p);
    }

@Test
    @DisplayName("only the sabre reads the parry, and it is the gate")
    void theGateIsTheParryTrack() {
        for (WeaponProfile p : WeaponProfile.values()) {
            boolean reads = profile(p).reads(Channel.PARRY);
            assertEquals(p == WeaponProfile.SABRE, reads,
                    p + " reads the parry channel: " + reads
                            + ". This is the gate, so getting it wrong here is the bug");
        }
    }

@Test
    @DisplayName("and the sabre's own lockout still works after a round trip through another weapon")
    void theSabreSurvivesTheRoundTrip() {
        ViewModelMotion motion = new ViewModelMotion();
        motion.observeParry(true, LOCKOUT);
        for (int i = 0; i < 10; i++) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, true, false);
        }
        motion.clearParry();
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, false, false);
        assertEquals(0.0F, motion.guardBreak(), 1.0E-6);

        // Back to the sabre, and the lockout runs its full length again.
        motion.observeParry(true, LOCKOUT);
        int ticks = 0;
        // Ticked once before the loop, because on the tick the window opens the bump is at age 0
        // and the rise is still at zero -- which is the snap working, not a lockout that never
        // started.
        motion.tick(false, 0.0F, 0.0F, false, 0.0F, true, false);
        // Counted from the press, so the tick above is inside the total and not next to it.
        // Ninety-nine was this test's own off-by-one, not the motion's.
        ticks = 1;
        while (motion.guardBreak() > 0.0F && ticks < LOCKOUT * 2) {
            motion.tick(false, 0.0F, 0.0F, false, 0.0F, true, false);
            ticks++;
        }
        assertEquals(LOCKOUT, ticks,
                "clearing it was not a state change that leaked into the next parry");
    }
}
