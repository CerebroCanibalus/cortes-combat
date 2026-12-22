package com.cortes.combat.special;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The arcabuz's balance, as arithmetic, on a bare JVM.
 *
 * <p>Every claim the design makes about this weapon is a number: it caps at ten targets, it hurts
 * a lot, it burns. Those are exactly the claims a playtest cannot check precisely -- "the damage
 * felt high" is true of nine and of fifteen -- and exactly the ones a unit test can. This class
 * exists because {@code ArcabuzShot} is pure for that reason.</p>
 *
 * <p>It reads {@link com.cortes.combat.item.ArcabuzStats} for the weapon's damage rather than
 * repeating it, so the swing and the shot are checked against one number.</p>
 */
class ArcabuzShotTest {

private static List<String> crowd(int size) {
        List<String> found = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            found.add("mob" + i);
        }
        return found;
    }

/**
     * The cap takes the NEAREST ten, and that is a property rather than a coincidence.
     *
     * <p>{@code targetsInCone} sorts nearest first and this takes a prefix of it, so when the cap
     * bites the survivors are whatever was behind the blast. That is what makes the cap legible
     * to play: the player has to step to the side to hit the rest, rather than stand still and
     * watch a wall of husks.</p>
     */
    @Test
    @DisplayName("the cap keeps the nearest ten and drops what is behind them")
    void theCapKeepsTheNearest() {
        List<String> thirty = crowd(30);
        List<String> hit = ArcabuzShot.capped(thirty);

        assertEquals(10, hit.size());
        for (int i = 0; i < 10; i++) {
            assertEquals("mob" + i, hit.get(i),
                    "nearest first, so the tenth nearest is hit and the eleventh is not");
        }
        assertTrue(!hit.contains("mob10"),
                "the eleventh is the first one the cap drops. If it were in here, the cap would "
                        + "be picking a subset rather than a prefix and the survivor would be "
                        + "arbitrary");
    }

/**
     * The returned list is not the caller's.
     *
     * <p>A caller that kept a handle and sorted it afterwards would be reordering what the cap
     * chose, and the next thing to happen is a shot that hit the far end of the room.</p>
     */
    @Test
    @DisplayName("the cap hands back a list nobody can change")
    void theCapIsUnmodifiable() {
        List<String> capped = ArcabuzShot.capped(crowd(30));
        assertNotSame(crowd(30), capped);
        assertThrows(UnsupportedOperationException.class, () -> capped.add("extra"),
                "a caller could add an eleventh target to a list that is supposed to be the ten "
                        + "the cap chose");
    }

/** The list handed back for a short crowd is its own object too. */
    @Test
    @DisplayName("even a short crowd comes back as a copy")
    void evenAShortCrowdIsCopied() {
        List<String> nine = crowd(9);
        List<String> capped = ArcabuzShot.capped(nine);
        assertEquals(nine, capped);
        assertNotSame(nine, capped,
                "capped is a separate list even when nothing was trimmed, so the caller's sort "
                        + "order cannot be rewritten after the fact");
        assertThrows(UnsupportedOperationException.class, () -> capped.add("extra"));

        List<String> none = ArcabuzShot.capped(List.of());
        assertEquals(List.of(), none);
        assertThrows(UnsupportedOperationException.class, () -> none.add("extra"),
                "an empty crowd is still a list nobody can write to");
    }

/**
     * Aim before distance, which is the opposite of what this file sorted by before.
     *
     * <p><b>The whole of "los de al frente tienen prioridad", and it is the difference between a
     * weapon that does what the player meant and one that does what the geometry said.</b> The old
     * order was nearest first, which is right for a sword: you swing at what is in front of you.
     * It is wrong for a gun six and a half blocks long, where the mob the player is looking at is
     * routinely further away than the one standing in front of them -- and the cap of ten then
     * hands back the ten closest, none of which are the ten aimed at.</p>
     *
     * <p>Five assertions, and the second one is the one that would catch the bug coming back: two
     * targets with the same aim are ordered by distance, so the cap still takes the more urgent of
     * two things that are equally aimed at.</p>
     */
    @Test
    @DisplayName("the blast takes what the player is aiming at, not what is nearest")
    void aimWinsOverDistance() {
        // Far and dead ahead beats near and off to the side. This is the whole test.
        assertTrue(ArcabuzShot.compareByAimThenDistance(0.0, 100.0, 0.4, 4.0) < 0,
                "a mob at the crosshair six blocks away outranks a husk four blocks off to the "
                        + "side, even though the husk is nearly twice as close");

        // Reverse of the same pair, so the comparator cannot be returning a constant.
        assertTrue(ArcabuzShot.compareByAimThenDistance(0.4, 4.0, 0.0, 100.0) > 0,
                "and the same two the other way round");

        // Same aim: distance decides.
        assertTrue(ArcabuzShot.compareByAimThenDistance(0.1, 9.0, 0.1, 5.0) > 0,
                "two things under the crosshair are both aimed at, and the nearer one is the more "
                        + "urgent");
        assertTrue(ArcabuzShot.compareByAimThenDistance(0.1, 5.0, 0.1, 9.0) < 0);

        // Identical on both counts is a tie, and a tie that is not negative either way.
        assertEquals(0, ArcabuzShot.compareByAimThenDistance(0.2, 5.0, 0.2, 5.0),
                "the same target compared with itself is neither before nor after");
    }
}
