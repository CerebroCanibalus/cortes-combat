package com.cortes.combat.client;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That a state opened by a button cannot outlive it.
 *
 * <p>This is the bug a friend's playtest found, and it is the fourth bug in this project with the
 * same shape. The guard's {@code held} survived a stagger, a death and a login. A charge survived
 * a disconnect. A double click opened two swings inside one tick. And then: <b>GLFW delivers no
 * release event when the window is deactivated with a button held</b>, so a press opened a swing,
 * the release never came, and the flag stayed true for the rest of the session.</p>
 *
 * <p>From that moment the player could not attack, could not break blocks and could not interact.
 * Fifteen minutes of server trace showed the presses arriving normally and then stopping dead,
 * and the log had not one client line -- because the only line that says <em>which gate
 * refused</em> is behind a trace flag that session did not have.</p>
 *
 * <p>These tests are on {@link InputLiveness} and not on the handlers because that is the only
 * part that can be tested at all. The handlers do two things: ask GLFW, and apply the answer. The
 * first needs a window and the second is the interesting half being pinned here. A test that
 * pretended to cover the GLFW call would be a test of its own mock.</p>
 */
class InputLivenessTest {

@Test
    @DisplayName("an open swing with the button gone is closed")
    void lostReleaseClosesTheSwing() {
        assertTrue(InputLiveness.shouldCloseSwing(true, false),
                "a swing whose button is no longer down must close: the release never arrived");
    }

@Test
    @DisplayName("both questions agree on every combination")
    void theTwoAreTheSameQuestion() {
        // They are literally the same question on two buttons, and they were written twice. Pinning
        // that they agree means a future change to one cannot quietly drift from the other -- which
        // is how the swing got fixed and the guard was left broken, once already.
        for (boolean open : new boolean[]{false, true}) {
            for (boolean down : new boolean[]{false, true}) {
                assertTrue(InputLiveness.shouldCloseSwing(open, down)
                                == InputLiveness.shouldLowerGuard(open, down),
                        "the swing and the guard disagreed at open=" + open + " down=" + down);
            }
        }
    }
}
