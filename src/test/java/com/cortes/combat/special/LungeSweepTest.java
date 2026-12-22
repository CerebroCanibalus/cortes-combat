package com.cortes.combat.special;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The lunge's authority model and its hit volume.
 *
 * <p>This file was rewritten twice in one session, and both rewrites were caused by the same thing:
 * <b>a number that was invented instead of measured.</b></p>
 *
 * <p>The first version derived an impulse's distance as {@code impulse / friction} with a friction of
 * 0.6. There is no such friction. {@code Entity#move} ends by multiplying the velocity by
 * {@code getBlockSpeedFactor()}, and {@code BlockBehaviour}'s default {@code speedFactor} is 1.0. So
 * the relation was made up, and it was made up in the direction that made lunges look <em>longer</em>
 * than the ceiling derived from the same made-up number, and thirteen lunges in a row were rejected
 * as illegal before they could hit anything.</p>
 *
 * <p>The second version had the corridor inflated by the weapon's whole reach, to fix "it does not
 * damage", and that fixed the width and broke the design: the blade points where the lunge points, so
 * a mob off to the side that the dash never approaches should not be cut.</p>
 *
 * <p>What is left is a cube of half the weapon's reach around the player, and a ceiling derived from a
 * distance measured in the log.</p>
 */
class LungeSweepTest {

/**
     * The ropera's reach, read from the table rather than written down here.
     *
     * <p>An earlier version hardcoded 3.4 and got it right by luck, and the two failures that came out
     * of the edit around it were both the test's arithmetic rather than the code's. A number that
     * lives in two places is a number one of them will get wrong.</p>
     */
    private static final double ROPERA_REACH =
            WeaponTables.reach(WeaponProfile.ROPERA).distance();

// ------------------------------------------------------------------ the ceiling --

    /**
     * The bound is a cheating bound, and the property that matters is that no honest lunge reaches it.
     *
     * <p>This is the test that should have existed before the ceiling did. Thirteen lunges in a row
     * were refused by a bound derived from the same invented friction, and every one of them ended
     * before its damage code ran, which is why the playtest reported a lunge that neither dealt
     * damage nor went invulnerable.</p>
     */
    @Test
    @DisplayName("no honest lunge reaches the ceiling")
    void theCeilingIsWellAboveTheLunge() {
        for (int rank = 0; rank <= 6; rank++) {
            double real = LungeDamage.estimatedDistance(rank);
            double ceiling = LungeDamage.ceilingFor(rank);
            assertTrue(ceiling > real * 2.0,
                    "rank " + rank + " covers about " + round(real) + " blocks and the bound is "
                            + round(ceiling) + ". The margin has to survive a lunge taken at a run, "
                            + "since push is additive, and the /cc speed harness, which multiplies "
                            + "the player's own movement");
        }
    }

/**
     * The bound is derived from the impulse, and this is the test for why.
     *
     * <p>The ceiling used to be its own pair of constants beside the impulse's: four numbers
     * describing two curves, and retuning one left the other behind. It was then derived from a
     * friction that does not exist, which is the same failure wearing a better disguise.</p>
     */
    @Test
    @DisplayName("the ceiling moves with the impulse, because it is computed from it")
    void theCeilingCannotDriftAwayFromTheImpulse() {
        for (int rank = 0; rank <= 6; rank++) {
            assertEquals(LungeDamage.estimatedDistance(rank) * LungeDamage.CEILING_MARGIN,
                    LungeDamage.ceilingFor(rank), 1.0E-9,
                    "rank " + rank + ": the bound is a second description of the same curve as the "
                            + "impulse. There is one number to retune now and this fails if that "
                            + "stops being true");
        }
        assertEquals(18.0, LungeDamage.ceilingFor(0), 1.0E-6,
                "a wooden ropera covers about six and is allowed eighteen. The margin has to clear a "
                        + "lunge taken at a run and the /cc speed harness, which roughly doubles it");
    }

private static String round(double value) {
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
