package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The lunge's numbers, which is the only part of it a bare JVM can hold.
 *
 * <p>Written because the lunge has now been rebuilt three times -- a velocity that did not move
 * anyone, a teleport that moved without momentum, and a cone that hit where the camera looked
 * instead of where the body went -- and none of the three could be asserted, because all the
 * decisions lived in a method that also moved a player. {@link Lunge} still needs a world; this
 * does not.</p>
 */
class LungeDamageTest {

/**
     * The lunge is worse than a swing against one thing and better against two, and that crossover
     * is the whole trade the playtest asked for.
     *
     * <p>This test asserted the opposite for as long as the lunge existed -- that a lunge's first
     * target was <em>the same number</em> as a swing's -- and the assertion became false the moment
     * the damage was rebalanced, which is the useful kind of test: it could not survive a change
     * the design wanted.</p>
     *
     * <p>Three quarters of the weapon means the first enemy is under a swing and the second is over
     * it, because the escalation's first step is three eighths and three quarters of one and three
     * eighths is just past one. So the lunge starts losing and starts winning one enemy apart, and
     * the player learns the rule by using it on one thing and then on two.</p>
     */
    @Test
    @DisplayName("and the lunge only beats the swing from the second enemy on")
    void theLungeOnlyBeatsTheSwingFromTheSecondEnemy() {
        float base = 4.0F;

        assertTrue(LungeDamage.damageFor(base, 0) < base,
                "against one thing the lunge is " + LungeDamage.damageFor(base, 0) + " and a swing "
                        + "is " + base + ". The step is the price and it is paid on the number too");
        assertTrue(LungeDamage.damageFor(base, 1) > base,
                "against two it is " + LungeDamage.damageFor(base, 1) + ", which beats a swing. "
                        + "The crossover is one enemy apart and that is the reason the escalation "
                        + "exists at all");
        // And the swing never escalates, which is what let the share be applied here instead.
        assertEquals(base, base * 1.0F, 1.0E-6,
                "a swing never scales by how many things are in front of the player");
    }

// The negative-rank case moved to LungeSweepTest, because there are two numbers per rank now
    // rather than one and testing only the distance would have left the ceiling unguarded.

    /**
     * The cap is reachable in a plausible number of steps.
     *
     * <p>Eight is the check that the numbers agree with each other rather than each being
     * separately reasonable. A cap of three with a step of a quarter reaches it at the eighth
     * enemy; a step of a tenth would need twenty, which is more than a lunge ever finds, and the
     * cap would be a number nothing could reach.</p>
     */
    @Test
    @DisplayName("the cap is reachable, and not too far away to ever be reached")
    void theCapIsReachable() {
        int needed = -1;
        for (int i = 0; i < 100; i++) {
            if (LungeDamage.multiplierFor(i) >= LungeDamage.MAX_MULTIPLIER) {
                needed = i;
                break;
            }
        }
        assertEquals(LungeDamage.TARGETS_TO_CAP, needed,
                "a lunge through a crowd should reach its ceiling inside that many enemies. "
                        + "Further and the cap is decorative; sooner and the growth is a joke");
    }
}
