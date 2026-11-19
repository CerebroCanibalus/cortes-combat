package com.cortes.combat.balance;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.ArcabuzStats;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.item.WeaponTables;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The mod's own catalogue, as data: every weapon we register and the numbers it fights with.
 *
 * <p><b>Pure.</b> The whole class reads enums and tables and nothing else, so a test can assert
 * that the exported YAML says the same thing the game does -- the check that a balance file
 * cannot drift away from the balance.</p>
 *
 * <p><b>The groups are the families, because that is how a player thinks about them.</b> One YAML
 * per family: five files for the five new families plus one for the arcabuz, which is a weapon
 * of its own and not a (family, material) pair.</p>
 *
 * <p><b>The damage is the number the player reads.</b> Vanilla's attribute starts at 1.0 and the
 * item's modifier lands on top of it, so the damage is {@code 1.0 + family + material}. The
 * family numbers were written before this rule was checked against the sources, and they are
 * modifiers: the tooltip has always read the real modifier off the stack, so it was right, and
 * only the arithmetic here has to add the base.</p>
 */
public final class BalanceCatalog {

    /** The mod's namespace. Every id in the catalogue starts with it. */
    public static final String MOD_ID = "cortescombat";

    /** The base of vanilla's attack damage attribute. See the class comment. */
    public static final float ATTACK_DAMAGE_BASE = 1.0F;

    private BalanceCatalog() {
    }

    /**
     * Every weapon of the catalogue, in family order then material order.
     *
     * <p>The order is the catalogue's, not a hash map's: the files come out in the order a
     * player reads them in the creative tab.</p>
     */
    public static List<BalanceEntry> entries() {
        List<BalanceEntry> out = new ArrayList<>();
        for (WeaponFamily family : WeaponFamily.values()) {
            for (WeaponMaterial material : family.materialsInOrder()) {
                out.add(entry(family, material));
            }
        }
        out.add(arcabuz());
        return List.copyOf(out);
    }

    /** The entries of one group, in catalogue order. */
    public static List<BalanceEntry> group(String group) {
        return entries().stream().filter(e -> e.group().equals(group)).toList();
    }

    /** The groups, in catalogue order, each with its entries. */
    public static Map<String, List<BalanceEntry>> groups() {
        Map<String, List<BalanceEntry>> out = new LinkedHashMap<>();
        for (BalanceEntry entry : entries()) {
            out.computeIfAbsent(entry.group(), k -> new ArrayList<>()).add(entry);
        }
        Map<String, List<BalanceEntry>> frozen = new LinkedHashMap<>();
        out.forEach((k, v) -> frozen.put(k, List.copyOf(v)));
        return Map.copyOf(frozen);
    }

    private static BalanceEntry entry(WeaponFamily family, WeaponMaterial material) {
        WeaponProfile profile = family.profile();
        // **El factor de la familia va sobre el TOTAL**, no sobre la parte de familia: el
        // numero que el jugador lee es el total (la base 1.0 mas la familia mas el material) y
        // "un 20% menos de dano en todos los tiers" tiene que ser cierto de ese numero. El
        // item calcula lo mismo (ver `GloveItem#attributesFor`), y los dos tienen que decir lo
        // mismo o el tooltip miente.
        float damage = (ATTACK_DAMAGE_BASE + family.attackDamage() + material.attackDamageBonus())
                * family.damageFactor();
        return new BalanceEntry(
                MOD_ID + ":" + family.itemName(material),
                family.id(),
                profile,
                damage,
                family.attackSpeed(),
                WeaponTables.charge(profile),
                WeaponTables.knockback(profile),
                WeaponTables.reach(profile),
                WeaponTables.special(profile),
                WeaponTables.shotReach(profile));
    }

    /**
     * The arcabuz: not a (family, material) pair, but a weapon with its own numbers.
     *
     * <p>Its damage and tempo come from {@link ArcabuzStats}, which already writes the attribute
     * the player reads -- including the base of 1.0 -- so this does not add it a second time.</p>
     */
    private static BalanceEntry arcabuz() {
        WeaponProfile profile = WeaponProfile.ARCABUZ;
        return new BalanceEntry(
                MOD_ID + ":arcabuz",
                "arcabuz",
                profile,
                ArcabuzStats.ATTACK_DAMAGE,
                ArcabuzStats.ATTACK_SPEED,
                WeaponTables.charge(profile),
                WeaponTables.knockback(profile),
                WeaponTables.reach(profile),
                WeaponTables.special(profile),
                WeaponTables.shotReach(profile));
    }
}
