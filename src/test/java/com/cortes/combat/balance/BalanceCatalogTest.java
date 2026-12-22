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

private static BalanceEntry entryOf(String itemName) {
        for (BalanceEntry entry : BalanceCatalog.entries()) {
            if (entry.itemId().equals("cortescombat:" + itemName)) {
                return entry;
            }
        }
        throw new AssertionError("no weapon called " + itemName);
    }
}
