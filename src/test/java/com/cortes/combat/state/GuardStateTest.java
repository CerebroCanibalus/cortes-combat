package com.cortes.combat.state;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The guard's own arithmetic, in a bare JVM.
 *
 * <p>Two of these exist because the playtest caught the bug they describe. A fixed maximum made
 * every weapon worth three points, which turned a sword into a shield. And the regen counter was
 * missing entirely, so a point came back every single tick.</p>
 *
 * <p>There is deliberately no stun test here. The stagger is a vanilla item cooldown now, so
 * testing it would be testing Minecraft.</p>
 */
class GuardStateTest {

private static final int REGEN = 40;

/** Vanilla's own shield stagger length. */
    private static final int STAGGER = 100;

private static GuardState state(int max) {
        return new GuardState(false, max, max, REGEN);
    }

private static GuardState raised(int max) {
        return new GuardState(true, max, max, REGEN);
    }

@Test
    @DisplayName("a fresh guard item starts with nothing charged")
    void freshItemIsEmpty() {
        // Picking a shield up must not be worth three free blocks. The cost of a new item is
        // a few seconds of not being ready, and the orbs show that countdown.
        assertEquals(0, GuardState.EMPTY.stamina());
        assertFalse(GuardState.EMPTY.isActive());
        // And it is not stuck there: it refills on the normal interval, not the stagger's.
        GuardState ticked = GuardState.EMPTY.withMax(3);
        for (int i = 0; i < REGEN * 3; i++) {
            ticked = ticked.tick(REGEN, false);
        }
        assertEquals(3, ticked.stamina());
    }

@Test
    @DisplayName("a fresh item refills at the normal rate, not the stagger's")
    void freshItemUsesNormalRate() {
        GuardState ticked = GuardState.EMPTY.withMax(3);
        for (int i = 0; i < REGEN - 1; i++) {
            ticked = ticked.tick(REGEN, false);
        }
        assertEquals(0, ticked.stamina(), "a fresh shield is not a staggered one");
    }

@Test
    @DisplayName("a fresh item refills on the normal clock, not the stagger's")
    void freshItemIsNotStaggered() {
        // The distinguishing number. Over a 100 tick window the stagger pace would hand out
        // three points on a 3 point guard; the normal pace hands out two. Getting two here is
        // what proves an item that was never staggered is not being paid as if it had.
        GuardState ticked = GuardState.EMPTY.withMax(3);
        for (int i = 0; i < STAGGER; i++) {
            ticked = ticked.tick(REGEN, false);
        }
        assertEquals(2, ticked.stamina());
    }

@Test
    @DisplayName("blocking does not hand back a point on the very next tick")
    void blockStartsTheCountdownFull() {
        // The countdown begins full. Starting it at zero made the first point free.
        // Lowered, because a guard that is still raised never regenerates by design and that
        // would be testing the other rule instead of this one.
        GuardState after = raised(3).block(REGEN).lower();
        assertEquals(2, after.stamina());
        GuardState ticked = after;
        for (int i = 0; i < REGEN - 1; i++) {
            ticked = ticked.tick(REGEN, false);
        }
        assertEquals(2, ticked.stamina(), "still nothing back one tick before the interval");
        ticked = ticked.tick(REGEN, false);
        assertEquals(3, ticked.stamina());
    }

@Test
    @DisplayName("a guard with points left recovers even if it was never raised this fight")
    void regenWorksAfterLowering() {
        GuardState lowered = new GuardState(false, 3, 1, 0);
        GuardState ticked = lowered;
        for (int i = 0; i < REGEN; i++) {
            ticked = ticked.tick(REGEN, false);
        }
        assertEquals(2, ticked.stamina());
    }
}
