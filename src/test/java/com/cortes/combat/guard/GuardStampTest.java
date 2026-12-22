package com.cortes.combat.guard;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That one swing spends one point, and that "one swing" is the tick and the two ends of it.
 *
 * <h2>Why the sabre is the case and not a mob</h2>
 *
 * <p>Because the sabre is the only weapon here that lands twice inside a single swing, and
 * because vanilla resolves the shield twenty six lines before it checks the invulnerability
 * window. A charged sabre against a raised shield took two points; the second report &mdash; a
 * shield that "sometimes" let a hit through &mdash; was the third point already gone by the time
 * the next swing arrived.</p>
 *
 * <p>So the question this has to answer is not "did something block a moment ago" but
 * <b>"is this the same strike"</b>, and a strike is a tick with an attacker and a target on it.</p>
 */
class GuardStampTest {

private static final int SABRE = 42;

private static final int ZOMBIE = 7;

private static final int OTHER = 8;

private static final long T0 = 1000L;

/** The first hit of anything always pays. */
    @Test
    @DisplayName("the first block of a swing pays")
    void theFirstBlockPays() {
        assertTrue(GuardStamp.NONE.shouldCharge(T0, SABRE, ZOMBIE),
                "a guard that has never blocked must not remember one. **The empty stamp is what "
                        + "makes the first hit of a fight cost its point** rather than being free "
                        + "because the key happens to line up");
    }

/**
     * The sabre, which is the whole bug.
     *
     * <p>Two {@code hurt()} calls, one swing, one tick, same attacker, same target. <b>One
     * point.</b></p>
     */
    @Test
    @DisplayName("a charged sabre's two cuts cost one point")
    void theTwoCutsOfOneSwingCostOnePoint() {
        GuardStamp spent = GuardStamp.NONE.charged(T0, SABRE, ZOMBIE);

        assertFalse(spent.shouldCharge(T0, SABRE, ZOMBIE),
                "**the second cut of the same swing is free.** This is the reported bug: vanilla "
                        + "checks the invulnerability window twenty six lines after it resolves "
                        + "the shield, and our loop clears that window before each cut on purpose, "
                        + "so both reached the guard");
    }
}
