package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The chaotic weapon of a custom pack: an item that carries several archetypes at once.
 *
 * <p><b>This is not a weapon of the mod.</b> It is a tool for whoever writes a pack and wants
 * an item that is a dagger and a warhammer and a rapier at the same time, with the stats of
 * each one designed by hand. The mod's own catalogue has nothing to do with it.</p>
 *
 * <p><b>The rule is in one sentence: the first archetype says what it is, and every number is
 * the best of the ones it has.</b> The author of the pack still has the last word, because
 * anything written explicitly in the entry beats what the union computes.</p>
 */
class ChaoticArchetypeTest {

private static final String YAML = """
            version: 1
            weapons:
              - match: { id: "mymod:chaos_sword" }
                archetypes: [dagger, hammer, rapier]
            """;

@Test
    void anUnknownArchetypeIsAWarningAndNotAFailure() {
        String yaml = """
                version: 1
                weapons:
                  - match: { id: "mymod:chaos_sword" }
                    archetypes: [dagger, invented, rapier]
                """;
        WeaponPackLoader.Result result = WeaponPackLoader.fromYaml("caos.yaml", yaml);
        assertTrue(result.errors().isEmpty(), "the file does not load: " + result.errors());
        ResolvedWeapon resolved = resolve(yaml);
        assertTrue(resolved.warnings().stream().anyMatch(w -> w.contains("invented")),
                "an archetype nobody knows has to say so: " + resolved.warnings());
        assertEquals(WeaponProfile.DAGGER, resolved.profile());
        assertEquals(3.96F, resolved.reachDistance(), 1e-4F,
                "the two that do exist still count");
    }

@Test
    void theUnionAgreesWithTheTablesItReads() {
        // The union is computed from the tables, so a balance change has to show up here.
        ResolvedWeapon resolved = resolve(YAML);
        float bestReach = 0.0F;
        float bestKnock = 0.0F;
        for (WeaponProfile profile : List.of(WeaponProfile.DAGGER, WeaponProfile.WARHAMMER,
                WeaponProfile.ROPERA)) {
            bestReach = Math.max(bestReach, WeaponTables.reach(profile).distance());
            bestKnock = Math.max(bestKnock, WeaponTables.knockback(profile).horizontal());
        }
        assertEquals(bestReach, resolved.reachDistance(), 1e-4F);
        assertEquals(bestKnock, resolved.knockback().horizontal(), 1e-4F);
    }

private static ResolvedWeapon resolve(String yaml) {
        return resolve(yaml, "mymod:chaos_sword");
    }

private static ResolvedWeapon resolve(String yaml, String itemId) {
        WeaponPackLoader.Result result = WeaponPackLoader.fromYaml("caos.yaml", yaml);
        assertTrue(result.errors().isEmpty(), "the file does not load: " + result.errors());
        return PackResolver.resolve(itemId, tag -> false, result.packs());
    }
}
