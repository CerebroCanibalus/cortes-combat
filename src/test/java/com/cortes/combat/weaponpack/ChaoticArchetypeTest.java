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
    void theFirstArchetypeSaysWhatTheItemIs() {
        ResolvedWeapon resolved = resolve(YAML);
        assertEquals(WeaponProfile.DAGGER, resolved.profile(),
                "the identity is the first archetype: an item with two profiles has no answer "
                        + "to 'which table do I read'");
        assertEquals(SpecialType.NONE, resolved.special(),
                "the special is the first archetype's: an item with two specials has no answer "
                        + "to 'what does the right click do'");
    }

    @Test
    void everyNumberIsTheBestOfTheOnesItHas() {
        ResolvedWeapon resolved = resolve(YAML);

        // The reach is the longest of the three: the rapier's 3.96 (era 3.6; retune 1.7.1b
        // +10% rango) over the warhammer's 3.4 and the dagger's 3.335. (o_o)
        assertEquals(3.96F, resolved.reachDistance(), 1e-4F);
        // The cone is the widest: the dagger's 36.75 (era 49; retune 1.7.1b -25% radio) over
        // the warhammer's 36 and the rapier's 13.65. (o_o)
        assertEquals(36.75F, resolved.cone().horizontal(), 1e-4F);
        // And the vertical one is the warhammer's 36 over the dagger's 31.
        assertEquals(36.0F, resolved.cone().vertical(), 1e-4F);
        // The knockback is the warhammer's, the strongest of the three.
        assertEquals(0.55F, resolved.knockback().horizontal(), 1e-4F);
        assertEquals(0.30F, resolved.knockback().vertical(), 1e-4F);
    }

    @Test
    void itChargesIfAnyOfThemCharges() {
        ResolvedWeapon resolved = resolve(YAML);
        assertTrue(resolved.canCharge(),
                "the warhammer charges and the other two do not: the weapon charges");
        assertEquals(0.6F, resolved.chargeBonus(), 1e-4F);
        assertEquals(32, resolved.fullChargeTicks());
    }

    @Test
    void theAuthorHasTheLastWord() {
        String yaml = """
                version: 1
                weapons:
                  - match: { id: "mymod:chaos_sword" }
                    archetypes: [dagger, hammer, rapier]
                    reach: { distance: 1.5 }
                    cone: { horizontal: 10, vertical: 10 }
                    stats:
                      charge: { can_charge: true, bonus: 2.0, full_charge_ticks: 5 }
                """;
        ResolvedWeapon resolved = resolve(yaml);
        assertEquals(1.5F, resolved.reachDistance(), 1e-4F,
                "the author wrote the reach and the union did not get to have a say");
        assertEquals(10.0F, resolved.cone().horizontal(), 1e-4F);
        assertEquals(2.0F, resolved.chargeBonus(), 1e-4F);
        assertEquals(5, resolved.fullChargeTicks());
    }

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
    void oneArchetypeBehavesExactlyAsBefore() {
        // The union only applies when the entry declares a LIST. An entry with the old
        // `archetype:` key keeps the numbers it always had -- which are the ones of its
        // profile, read from the tables at runtime.
        String yaml = """
                version: 1
                weapons:
                  - match: { id: "mymod:knife" }
                    archetype: dagger
                """;
        ResolvedWeapon resolved = resolve(yaml, "mymod:knife");
        assertEquals(WeaponProfile.DAGGER, resolved.profile());
        assertNull(resolved.reachDistance(),
                "a single archetype does not carry numbers: they come from the table of its "
                        + "profile, as they always did");
        assertNull(resolved.chargeBonus());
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

    @Test
    void aListOfOneIsNotChaotic() {
        String yaml = """
                version: 1
                weapons:
                  - match: { id: "mymod:knife" }
                    archetypes: [dagger]
                """;
        ResolvedWeapon resolved = resolve(yaml, "mymod:knife");
        assertEquals(WeaponProfile.DAGGER, resolved.profile());
        assertFalse(resolved.warnings().stream().anyMatch(w -> w.contains("desconocido")),
                "a list of one is a list, not a typo: " + resolved.warnings());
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
