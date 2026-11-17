package com.cortes.combat.weaponpack;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponTables;

import java.util.List;

/**
 * What an item is when it carries more than one archetype.
 *
 * <p><b>This is the chaotic weapon of a custom pack, and it is not a weapon of the mod.</b> It
 * is a tool for whoever writes a pack and wants an item that is a dagger and a warhammer and a
 * rapier at the same time, with the stats of each one designed by hand.</p>
 *
 * <p><b>The first archetype is the one that says what the item <em>is</em>.</b> It gives the
 * profile and the special, because an item with two specials has no answer to "what does the
 * right click do", and an item with two profiles has no answer to "which table do I read".</p>
 *
 * <p><b>Every number is the best of the ones it has.</b> The reach is the longest, the cone the
 * widest, the knockback the strongest, the charge bonus the biggest and its window the
 * shortest. That is what makes the hybrid worth designing: it is a third thing, not one of the
 * three. And the author of the pack still has the last word, because anything written
 * explicitly in the entry beats what this computes.</p>
 *
 * @param profile the identity: the profile of the first archetype
 * @param special the right click: the special of the first archetype
 * @param canCharge whether it charges at all
 * @param reachDistance the longest reach of the ones it has
 * @param coneHorizontal the widest horizontal cone
 * @param coneVertical the widest vertical cone
 * @param chargeBonus the biggest charge bonus
 * @param chargeTicks the shortest charge window
 * @param knockbackHorizontal the strongest horizontal push
 * @param knockbackVertical the strongest vertical push
 * @param shotDistance the longest second cone, zero when none of them has one
 * @param shotHorizontal the widest second cone, horizontal
 * @param shotVertical the widest second cone, vertical
 */
public record ArchetypeUnion(WeaponProfile profile,
                              SpecialType special,
                              Boolean canCharge,
                              Float reachDistance,
                              Float coneHorizontal,
                              Float coneVertical,
                              Float chargeBonus,
                              Integer chargeTicks,
                              Float knockbackHorizontal,
                              Float knockbackVertical,
                              Float shotDistance,
                              Float shotHorizontal,
                              Float shotVertical) {

    /**
     * The union of the archetypes given, in the order they were declared.
     *
     * <p><b>An empty list has no union</b>, and that is not an error: an entry without
     * archetypes keeps the behavior it always had, which is the one of a single archetype.</p>
     */
    public static ArchetypeUnion of(List<ArchetypeSpec> archetypes) {
        if (archetypes.isEmpty()) {
            return new ArchetypeUnion(null, null, null, null, null, null, null, null,
                    null, null, null, null, null);
        }
        ArchetypeSpec primary = archetypes.get(0);

        float reach = 0.0F;
        float coneH = 0.0F;
        float coneV = 0.0F;
        float knockH = 0.0F;
        float knockV = 0.0F;
        float shot = 0.0F;
        float shotH = 0.0F;
        float shotV = 0.0F;
        float bonus = 0.0F;
        int ticks = Integer.MAX_VALUE;
        boolean anyCharge = false;

        for (ArchetypeSpec archetype : archetypes) {
            WeaponProfile profile = archetype.profile();
            if (profile == null) {
                continue;
            }
            ReachProfile reachOf = WeaponTables.reach(profile);
            if (reachOf != null) {
                reach = Math.max(reach, reachOf.distance());
                coneH = Math.max(coneH, reachOf.horizontalAngle());
                coneV = Math.max(coneV, reachOf.verticalAngle());
            }
            KnockbackProfile knockback = WeaponTables.knockback(profile);
            if (knockback != null) {
                knockH = Math.max(knockH, knockback.horizontal());
                knockV = Math.max(knockV, knockback.vertical());
            }
            ReachProfile shotOf = WeaponTables.shotReach(profile);
            if (shotOf != null) {
                shot = Math.max(shot, shotOf.distance());
                shotH = Math.max(shotH, shotOf.horizontalAngle());
                shotV = Math.max(shotV, shotOf.verticalAngle());
            }
            ChargeProfile charge = WeaponTables.charge(profile);
            if (charge != null && charge.canCharge()) {
                anyCharge = true;
                bonus = Math.max(bonus, charge.bonus());
                ticks = Math.min(ticks, charge.fullChargeTicks());
            }
        }

        return new ArchetypeUnion(
                primary.profile(),
                primary.special(),
                anyCharge,
                reach,
                coneH,
                coneV,
                anyCharge ? bonus : null,
                anyCharge ? ticks : null,
                knockH,
                knockV,
                shot > 0.0F ? shot : null,
                shot > 0.0F ? shotH : null,
                shot > 0.0F ? shotV : null);
    }
}
