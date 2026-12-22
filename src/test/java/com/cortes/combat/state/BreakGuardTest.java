package com.cortes.combat.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The warhammer's charged hit reaches past a guard, and it empties the whole bar.
 *
 * <p>Two separate claims, tested separately, because they were once one confused one. "The axe
 * breaks a shield" is about whether the hit gets through. "The warhammer empties the guard" is
 * about what the defender is left with. Only the second one is a decision, and the first is
 * vanilla's.</p>
 */
class BreakGuardTest {

private static final int REGEN = 40;

@Test
    @DisplayName("it takes every point, whatever was left")
    void itTakesEveryPoint() {
        GuardState three = new GuardState(true, 3, 3, REGEN);
        GuardState one = new GuardState(true, 3, 1, REGEN);

        assertEquals(0, three.breakGuard(REGEN).stamina(),
                "a full shield is worth three blocked hits. That number belongs to the shield, and "
                        + "a warhammer is not three hits, it is one");
        assertEquals(0, one.breakGuard(REGEN).stamina(),
                "and a shield already down to one is emptied by exactly the same swing, which is "
                        + "the whole point: the cost does not depend on how much is left to take");
    }

/** The regen countdown is armed, so a broken guard costs the player real time to come back. */
    @Test
    @DisplayName("the regen countdown starts, it does not skip")
    void theRegenIsArmed() {
        int regen = new GuardState(true, 3, 3, REGEN).breakGuard(REGEN).regenTicks();
        assertEquals(REGEN, regen,
                "the same full interval spending the last point uses. A broken guard that "
                        + "regenerates early is a guard that was never broken");
        assertNotEquals(0, regen, "starting it at zero hands a point back on the next tick, which "
                + "is the bug that made every later point arrive a tick early");
    }
}
