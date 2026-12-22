package com.cortes.combat.special;

import com.cortes.combat.state.ParryState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Five seconds, walked through the code the game actually calls.
 *
 * <p>This exists because the first version of it did not, and the bug it would have caught took
 * one minute of playtesting to find: the ticker asked "is the window open?" and returned early
 * when it was not, which is a reasonable question to ask about a <em>packet</em> and silently
 * also answered it for the <em>countdown</em>. The cooldown froze at one hundred and the sabre
 * could be parried once per session.</p>
 *
 * <p>{@code ParryState#tick} was never wrong, and a test on it was green the whole time. The
 * wrong thing was the question being asked of it, which is why the question now lives inside the
 * record and this test drives the same entry point the ticker does.</p>
 */
class ParryCooldownCountdownTest {

/** A hundred ticks, walked the way the server walks them. */
    private static ParryState walk(ParryState start, int ticks, java.util.List<Integer> tells) {
        ParryState state = start;
        for (int i = 0; i < ticks; i++) {
            ParryState.Step step = state.step();
            state = step.state();
            if (step.tellClient()) {
                tells.add(i);
            }
        }
        return state;
    }

@Test
    @DisplayName("the lockout actually runs down, and the sabre can parry again")
    void cooldownFinishes() {
        var tells = new java.util.ArrayList<Integer>();
        ParryState state = ParryState.READY.activate(0);

        assertFalse(state.canActivate(), "straight after the press it is not ready");
        state = walk(state, ParryState.COOLDOWN_TICKS - 1, tells);

        assertFalse(state.canActivate(),
                "one tick short of five seconds the sabre is still locked, which is what the "
                        + "blade off line is telling the player");
        assertEquals(1, state.cooldownTicks(), "and the server's own number says so");

        state = walk(state, 1, tells);
        assertTrue(state.canActivate(),
                "five seconds later it can parry again. This is the assertion that was false in "
                        + "the game and true in every test, because the tests ticked the record "
                        + "and the game ticked the record through a guard that stopped it");
    }

@Test
    @DisplayName("a parry sitting ready and idle does nothing at all")
    void idleIsQuiet() {
        var tells = new java.util.ArrayList<Integer>();
        ParryState state = walk(ParryState.READY, 1000, tells);

        assertEquals(ParryState.READY, state);
        assertTrue(tells.isEmpty(),
                "a player who has never parried gets a hundred ticks of silence, which is the "
                        + "cost of getting this wrong in the other direction");
    }
}
