package com.cortes.combat.attack;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That a refused press is remembered for exactly the window that makes it forgiveness and not
 * a second swing.
 */
class PressBufferTest {

private static final long PRESS = 1000L;

/** One tick inside the window is the whole point of the feature. */
    @Test
    @DisplayName("a press from the same tick and the next is still alive")
    void insideTheWindowItLives() {
        assertFalse(PressBuffer.expired(PRESS, PRESS), "same tick");
        assertFalse(PressBuffer.expired(PRESS, PRESS + PressBuffer.WINDOW_TICKS),
                "**the window's own edge is alive, not expired.** An explicit boundary: a press "
                        + "one tick before the cooldown ends must fire, which is the reported bug "
                        + "if the edge is written as >=");
    }

/** The sentinel is distinct from any real tick. */
    @Test
    @DisplayName("empty is negative, so tick zero cannot be confused with a parked press")
    void emptyIsNotATick() {
        assertTrue(PressBuffer.EMPTY < 0,
                "**a sentinel of zero would swallow the first tick of the world.** A press at "
                        + "tick zero that met EMPTY == 0 would read as pre-parked, and nothing "
                        + "would ever say so");
        assertFalse(PressBuffer.expired(PressBuffer.EMPTY, 0),
                "and the EMPTY sentinel itself must never be asked as a press");
    }
}
