package com.cortes.combat.attack;

import com.cortes.combat.core.weapon.KnockbackProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The clamp on a knockback profile.
 *
 * <p>The profile is data, and data can be wrong: a datapack, a config override, a number typed
 * into the wrong field. The clamp is what stops a typo from launching a mob into the void, and
 * the reason it exists here rather than at the call site is that there are three call sites and
 * remembering to clamp at each one is how one of them ends up not clamping.</p>
 */
class KnockbackProfileTest {

@Test
    @DisplayName("the vertical cap is far below the horizontal one, on purpose")
    void verticalIsMuchLowerThanHorizontal() {
        // The report that produced this was "the knockback is too vertical". The two numbers are
        // separate so they can be different, and the caps are the enforcement of that: a lift
        // that is a quarter of a block is already a lot for a sword, let alone a block.
        assertTrue(KnockbackProfile.MAX_VERTICAL < KnockbackProfile.MAX_HORIZONTAL / 2.0F,
                "the vertical cap should be well under half the horizontal one, was "
                        + KnockbackProfile.MAX_VERTICAL + " against " + KnockbackProfile.MAX_HORIZONTAL);
    }

@Test
    @DisplayName("a zero vertical is a reachable, meaningful setting")
    void zeroVerticalIsMeaningful() {
        // A weapon that never lifts anyone. It has to be expressible exactly, because a very
        // small number still lifts a little and "nearly none" is not "none".
        assertEquals(0.0F, new KnockbackProfile(0.3F, 0.0F).clampedVertical(), 0.0F);
    }
}
