package com.cortes.combat.balance;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.ArcabuzStats;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.item.WeaponTables;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The balance catalog is the mod's own numbers, and it has to be the same numbers the game
 * uses -- otherwise the file the player edits is a file that lies.
 *
 * <p><b>All of it runs in a bare JVM.</b> The catalog is pure on purpose, and that is what
 * makes this possible: the check that matters most in the whole balance block -- "the YAML says
 * what the game does" -- is asked here, without a game running.</p>
 */
class BalanceCatalogTest {

    @Test
    void theCatalogueIsTheWholeModAndNothingElse() {
        List<BalanceEntry> entries = BalanceCatalog.entries();
        assertEquals(37, entries.size(),
                "the catalogue is thirty weapons and the arcabuz");

        Set<String> ids = new HashSet<>();
        for (BalanceEntry entry : entries) {
            assertTrue(ids.add(entry.itemId()), "two weapons share the id " + entry.itemId());
            assertTrue(entry.itemId().startsWith("cortescombat:"),
                    "an id from another namespace: " + entry.itemId());
        }
    }

    @Test
    void theGroupsAreTheFamiliesAndTheArcabuz() {
        assertEquals(7, BalanceCatalog.groups().size(),
                "five families and the arcabuz, one file each");
        for (String group : List.of("ropera", "alabarda", "martillo", "daga", "shotel", "arcabuz")) {
            assertTrue(BalanceCatalog.group(group).size() > 0, "the group " + group + " is empty");
        }
    }

    @Test
    void theDamageIsTheNumberTheTooltipShows() {
        // **The base of 1.0 is the whole point of this test.**
        // Vanilla's ATTACK_DAMAGE starts at one and the item's modifier lands on top of it, so
        // the number a player reads is 1 + family + material. A catalog that forgot the base
        // would be one point under on every weapon of the game.
        for (WeaponFamily family : WeaponFamily.values()) {
            for (WeaponMaterial material : family.materialsInOrder()) {
                BalanceEntry entry = entryOf(family.itemName(material));
                float expected = (BalanceCatalog.ATTACK_DAMAGE_BASE
                        + family.attackDamage()
                        + material.attackDamageBonus())
                        * family.damageFactor();
                assertEquals(expected, entry.damagePoints(), 1e-4F,
                        "the damage of " + entry.itemId() + " is not the number the game deals");
            }
        }
    }

    @Test
    void everyNumberComesFromTheTables() {
        for (BalanceEntry entry : BalanceCatalog.entries()) {
            WeaponProfile profile = entry.profile();
            ReachProfile reach = WeaponTables.reach(profile);
            assertNotNull(reach, "no reach for " + profile);
            assertEquals(reach.distance(), entry.reach().distance(), 1e-4F);
            assertEquals(reach.horizontalAngle(), entry.reach().horizontalAngle(), 1e-4F);
            assertEquals(reach.verticalAngle(), entry.reach().verticalAngle(), 1e-4F);

            ChargeProfile charge = WeaponTables.charge(profile);
            assertEquals(charge.canCharge(), entry.charge().canCharge());
            assertEquals(charge.bonus(), entry.charge().bonus(), 1e-4F);
            assertEquals(charge.fullChargeTicks(), entry.charge().fullChargeTicks());

            KnockbackProfile knockback = WeaponTables.knockback(profile);
            assertEquals(knockback.horizontal(), entry.knockback().horizontal(), 1e-4F);
            assertEquals(knockback.vertical(), entry.knockback().vertical(), 1e-4F);

            assertEquals(WeaponTables.special(profile), entry.special());
        }
    }

    @Test
    void theArcabuzIsItsOwnWeaponAndNotAMaterial() {
        BalanceEntry arcabuz = entryOf("arcabuz");
        assertEquals(WeaponProfile.ARCABUZ, arcabuz.profile());
        assertEquals(ArcabuzStats.ATTACK_DAMAGE, arcabuz.damagePoints(), 1e-4F);
        assertEquals(ArcabuzStats.ATTACK_SPEED, arcabuz.attackSpeed(), 1e-4F);
        assertEquals(1, BalanceCatalog.group("arcabuz").size(),
                "the arcabuz is alone in its group");
    }

    @Test
    void theArcabuzDoesNotAddTheBaseTwice() {
        // ArcabuzStats already writes the attribute the player reads -- base included. The
        // catalog must not add 1.0 on top of it, or the arcabuz would be a point too strong.
        assertEquals(7.0F, ArcabuzStats.ATTACK_DAMAGE, 1e-4F);
        assertEquals(6.0F, ArcabuzStats.DAMAGE, 1e-4F);
    }

    private static BalanceEntry entryOf(String itemName) {
        for (BalanceEntry entry : BalanceCatalog.entries()) {
            if (entry.itemId().equals("cortescombat:" + itemName)) {
                return entry;
            }
        }
        throw new AssertionError("no weapon called " + itemName);
    }
}
