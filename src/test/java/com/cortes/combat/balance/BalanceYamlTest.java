package com.cortes.combat.balance;

import com.cortes.combat.weaponpack.PackResolver;
import com.cortes.combat.weaponpack.ResolvedWeapon;
import com.cortes.combat.weaponpack.WeaponPackLoader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The file the mod writes is a file the mod reads.
 *
 * <p><b>This is the test that catches the whole class of bug the balance block could have.</b>
 * The exporter writes YAML by hand; the loader reads YAML with a schema. If the two disagree
 * about a key, or about the units of a number, the file the player edits is a file the game
 * ignores -- and the symptom is "I changed the number and nothing happened", which is the
 * hardest kind of bug to notice and the easiest to ship.</p>
 *
 * <p>So the document is rendered here and read back with the real loader, and the numbers that
 * come out are compared with the numbers that went in.</p>
 */
class BalanceYamlTest {

@Test
    void theDocumentLoadsWithTheRealLoaderAndWithoutWarnings() {
        for (String group : BalanceCatalog.groups().keySet()) {
            String document = BalanceYaml.document(group, BalanceCatalog.group(group));
            WeaponPackLoader.Result result =
                    WeaponPackLoader.fromYaml("balance_" + group + ".yaml", document);
            assertTrue(result.warnings().isEmpty(),
                    "the generated file warns the player about itself: " + result.warnings());
            assertTrue(result.errors().isEmpty(),
                    "the generated file does not load: " + result.errors());
        }
    }

@Test
    void everyNumberSurvivesTheRoundTrip() {
        String group = "ropera";
        String document = BalanceYaml.document(group, BalanceCatalog.group(group));
        WeaponPackLoader.Result result = WeaponPackLoader.fromYaml("balance.yaml", document);
        List<com.cortes.combat.weaponpack.WeaponPackSpec> packs = result.packs();

        for (BalanceEntry entry : BalanceCatalog.group(group)) {
            ResolvedWeapon resolved = PackResolver.resolve(entry.itemId(), tag -> false, packs);
            assertNotNull(resolved, "the generated file does not match " + entry.itemId());
            assertEquals(entry.profile(), resolved.profile());
            assertEquals(entry.damagePoints(), resolved.damagePoints(), 1e-4F,
                    "the damage of " + entry.itemId() + " changed on the way through the file");
            assertEquals(entry.attackSpeed(), resolved.attackSpeed(), 1e-4F);
            assertEquals(entry.reach().distance(), resolved.reachDistance(), 1e-4F);
            assertEquals(entry.charge().canCharge(), resolved.canCharge());
            if (entry.charge().canCharge()) {
                // A weapon that cannot charge declares no bonus and no window, so there is
                // nothing to compare: the absence is the value.
                assertEquals(entry.charge().bonus(), resolved.chargeBonus(), 1e-4F);
                assertEquals(entry.charge().fullChargeTicks(), resolved.fullChargeTicks());
            } else {
                assertNull(resolved.chargeBonus(),
                        "a weapon that cannot charge should not carry a bonus");
            }
            assertEquals(entry.knockback().horizontal(),
                    resolved.knockback().horizontal(), 1e-4F);
            assertEquals(entry.knockback().vertical(),
                    resolved.knockback().vertical(), 1e-4F);
            assertEquals(entry.special(), resolved.special());
        }
    }
}
