package com.cortes.combat.weapon;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the maza's fall is worth what it says, and stops where it says.
 *
 * <h2>Why the cap is the whole point of this file</h2>
 *
 * <p>Vanilla's last segment is {@code 22 + fall - 8}. It is not capped, so forty blocks is about
 * fifty-four bonus damage and a player who finds a suitable tower can trivially exceed every number
 * in the game. The design says the maza's ceiling is {@link MaceFall#MAX_DAMAGE}.</p>
 *
 * <p><b>And the cap is asserted against the whole curve, not at one point.</b> A cap tested only at
 * forty blocks passes on a curve that is uncapped at ten and clamped from twelve, which is the shape
 * a {@code min()} bolted onto the wrong segment produces.</p>
 */
class MaceFallTest {

/**
     * The cap holds at every distance, which is the assertion the design turns on.
     *
     * <p>Swept rather than sampled at a few points, because a cap can be wrong in a narrow band
     * and still be right at every number somebody thought to write down.</p>
     */
    @Test
    @DisplayName("the cap holds at every distance, not just the big ones")
    void theCapHoldsEverywhere() {
        float worstAbove = 0.0F;
        float atWhat = 0.0F;
        for (float fall = 0.0F; fall <= 400.0F; fall += 0.25F) {
            float bonus = MaceFall.bonusFor(fall);
            assertTrue(bonus >= 0.0F, "a bonus cannot be negative, and it was " + bonus);
            assertTrue(bonus <= MaceFall.BONUS_CEILING + 0.0001F,
                    "the bonus passed the cap at " + fall + " blocks: " + bonus);
            if (bonus > worstAbove) {
                worstAbove = bonus;
                atWhat = fall;
            }
        }
        assertEquals(MaceFall.BONUS_CEILING, worstAbove, 0.0001F,
                "and it actually reaches the cap, at " + atWhat
                        + " blocks. A curve that merely stays under the cap is a curve where the "
                        + "ceiling is unreachable, which is a different weapon from the one the "
                        + "number describes");
        assertEquals(MaceFall.MAX_DAMAGE, MaceFall.damageFor(400.0F),
                "four hundred blocks of falling is still twenty two");
    }

/**
     * It only ever rises.
     *
     * <p>A drop in the curve would mean a fall can be worth less than a shorter one, and no player
     * could be told what the number means.</p>
     */
    @Test
    @DisplayName("more fall is never worth less")
    void itOnlyRises() {
        float previous = -1.0F;
        for (float fall = 0.0F; fall <= 400.0F; fall += 0.25F) {
            float bonus = MaceFall.bonusFor(fall);
            assertTrue(bonus >= previous - 0.0001F,
                    "the curve went backwards between " + (fall - 0.25F) + " and " + fall
                            + " blocks: " + previous + " then " + bonus);
            previous = bonus;
        }
    }
}
