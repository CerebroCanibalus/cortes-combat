package com.cortes.combat.balance;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;

/**
 * One weapon's balance, as the numbers the game actually uses.
 *
 * <p><b>Pure on purpose.</b> Nothing here touches Minecraft, which is what lets the balance
 * catalog be read by a bare-JVM test: the exporter writes the YAML and the test asserts that the
 * YAML says the same thing the tables say, without a game running.</p>
 *
 * <p><b>The damage is in points, and that is the number the player reads.</b> Vanilla's
 * {@code ATTACK_DAMAGE} starts at 1.0 and the item's modifier is added on top, so the value a
 * tooltip shows is {@code 1.0 + family damage + material bonus} -- the same arithmetic
 * {@code ArcabuzStats} already does for the arcabuz. Writing the modifier instead would make the
 * YAML say 8.5 where the game deals 9.5, and a balance file that under-promises by one is a
 * balance file nobody trusts.</p>
 *
 * @param itemId the registry id, {@code cortescombat:iron_ropera}
 * @param group the file this entry belongs to, {@code ropera}
 * @param profile the archetype the weapon fights as
 * @param damagePoints the damage the player reads, points, base included
 * @param attackSpeed attacks per second, the same unit vanilla's tooltip uses
 * @param charge the charge window
 * @param knockback the push
 * @param reach the distance and the cone
 * @param special the right click
 * @param shot the second cone, for the weapons that have one
 */
public record BalanceEntry(String itemId,
                            String group,
                            WeaponProfile profile,
                            float damagePoints,
                            float attackSpeed,
                            ChargeProfile charge,
                            KnockbackProfile knockback,
                            ReachProfile reach,
                            SpecialType special,
                            ReachProfile shot) {
}
