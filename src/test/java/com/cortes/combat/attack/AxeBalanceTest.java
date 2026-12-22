package com.cortes.combat.attack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The axe: a weak base, a brutal charge, and armour that comes apart twice as fast.
 *
 * <p>Every number here is one of the seven the design asked for, and each is held against the
 * thing it has to be better or worse <em>than</em>. A weapon described in adjectives is a weapon
 * nobody can tune, because "brutal" and "not so good" do not compare to anything.</p>
 */
class AxeBalanceTest {

private static final ChargeProfile AXE = WeaponTables.charge(WeaponProfile.AXE);

private static final ReachProfile REACH = WeaponTables.reach(WeaponProfile.AXE);

/** The axe after the rebalance: five and a half damage at attack speed 1.0. */
    private static final float VANILLA_AXE_DAMAGE = 5.5F;

private static final float VANILLA_AXE_SPEED = 1.0F;

/**
     * The slowest charge in the game, and the bare hands do not count.
     *
     * <p><b>The max, not the min.</b> The first version of this loop took the minimum and asserted
     * it was seventy, and it read twelve -- which is the bare hands, because punching has a
     * twelve tick charge. Bare hands are trivially fast at everything and are not a weapon.</p>
     */
    @Test
    @DisplayName("the charge is the slowest of any weapon in the game")
    void theChargeIsTheSlowest() {
        int slowest = 0;
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (profile == WeaponProfile.UNARMED) {
                continue;
            }
            ChargeProfile charge = WeaponTables.charge(profile);
            if (!charge.canCharge()) {
                continue;
            }
            assertTrue(charge.fullChargeTicks() <= AXE.fullChargeTicks(),
                    profile + " charges in " + charge.fullChargeTicks()
                            + " ticks, which is slower than the axe's " + AXE.fullChargeTicks()
                            + ". The axe is meant to be the slowest charge in the game");
            slowest = Math.max(slowest, charge.fullChargeTicks());
        }
        assertEquals(60, slowest,
                "retune 1.7.1b: +10% velocidad de carga (66 / 1.10 = 60), y sigue siendo la carga "
                        + "mas lenta del juego");
    }

/**
     * And the biggest thing the charge buys: exactly three uncharged swings.
     *
     * <p>A bonus of two is the largest in the game -- the sabre, the other commitment weapon, is
     * one -- and it turns seven damage into twenty one.</p>
     *
     * <p><b>And that number was found the hard way.</b> At a bonus of 1.2 the charged swing was
     * fifteen and a half damage over a ninety four tick cycle: 3.3 a second against the 5.8 of
     * tapping. A 44% loss, so the right play was never to charge, and the most distinctive thing
     * the weapon did would have been dead on arrival with the build green.</p>
     *
     * <p>A slow single hit always loses to tapping unless the multiplier is enormous. That is
     * arithmetic, so it is asserted rather than discovered in a playtest.</p>
     */
    @Test
    @DisplayName("the charge is the biggest, and worth three taps")
    void theChargeIsTheBiggest() {
        float biggest = 0.0F;
        for (WeaponProfile profile : WeaponProfile.values()) {
            ChargeProfile charge = WeaponTables.charge(profile);
            if (charge.canCharge()) {
                assertTrue(charge.bonus() <= AXE.bonus(),
                        profile + " has a bonus of " + charge.bonus() + ", over the axe's "
                                + AXE.bonus());
                biggest = Math.max(biggest, charge.bonus());
            }
        }
        assertEquals(2.0F, biggest, 1.0E-6,
                "and it is the largest. The sabre, which is the other commitment weapon, is 1.0");

        float charged = VANILLA_AXE_DAMAGE * AttackTiming.chargeMultiplier(AXE.bonus(), 1.0F);
        assertEquals(16.5F, charged, 1.0E-4,
                "five and a half base times three. The base is the rebalanced one");
        assertEquals(3.0F, charged / VANILLA_AXE_DAMAGE, 1.0E-4,
                "exactly three uncharged swings out of one charged one, which is the number the "
                        + "bonus exists to produce");
    }
}
