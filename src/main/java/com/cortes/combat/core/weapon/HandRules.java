package com.cortes.combat.core.weapon;

import java.util.EnumMap;
import java.util.Map;

/**
 * The rules of the two hands, written once.
 *
 * <p><b>Why a table and not a question per call site.</b> There were three questions hiding
 * in "which hand does what", and each of them was going to be answered at a different place:
 * the guard asked whether the off hand may block, the swing asked which hand attacks, and the
 * animation asked whether the off hand is busy. Three copies of the same table is three
 * places where the answer can drift, and the shape of that drift is the worst kind: one
 * place says "the off hand is free" while the other says "it is occupied", and the player
 * sees a shield that does nothing.</p>
 *
 * <p><b>The table is keyed by profile, because the profile is the mould.</b> The halberd is
 * two handed whether it is wood or netherite, and a pack that wants a two handed weapon
 * declares the profile that is two handed. Nothing in here reads an item or a registry:
 * it is pure, and a bare JVM test can walk every rule.</p>
 */
public final class HandRules {

    private HandRules() {
    }

    /**
     * The speed both weapons lose while two of them are being fought at once.
     *
     * <p><b>A factor, and not a flat number of ticks.</b> The two weapons of a dual pair are
     * not the same weapon: a sword and a warhammer have different tempos, and a flat penalty
     * would be enormous on one and invisible on the other. A factor moves both of them by
     * the same proportion, which is what "both hands are busy" actually means.</p>
     *
     * <p><b>The number is a first guess and it is one number.</b> It is here, in one place,
     * so the playtest that tunes it changes one line and not three call sites.</p>
     */
    public static final float DUAL_SPEED_FACTOR = 0.75F;

    /**
     * The policy of a profile.
     *
     * <p><b>The table is explicit and it is complete on purpose.</b> An enum switch with a
     * default would be shorter, but then adding a profile would silently get the wrong
     * hands, and the wrong hands is invisible: a two handed weapon that does not take the
     * second hand still blocks with the off hand, and the player cannot tell why.</p>
     *
     * <p>The three lists are the General's, and they are not the obvious ones:</p>
     *
     * <ul>
     *   <li><b>Two handed:</b> the halberd, the arcabuz and the mace. The halberd is a
     *       polearm and the arcabuz is a firearm: both are handled with two hands.</li>
     *   <li><b>Dual:</b> the sword, the sabre, the warhammer and the axe. These are the ones
     *       that can be fought with in either hand.</li>
     *   <li><b>Everything else is single:</b> the bare fist, the dagger, the pickaxe, the
     *       shovel, the hoe and the trident. The dagger is the interesting one: it is fast
     *       and light, and it stays single because the dual mode is not "light weapons",
     *       it is "one weapon in each hand".</li>
     * </ul>
     */
    private static final Map<WeaponProfile, HandPolicy> POLICIES = policies();

    private static Map<WeaponProfile, HandPolicy> policies() {
        Map<WeaponProfile, HandPolicy> map = new EnumMap<>(WeaponProfile.class);
        map.put(WeaponProfile.HALBERD, HandPolicy.TWO_HANDED);
        map.put(WeaponProfile.ARCABUZ, HandPolicy.TWO_HANDED);
        map.put(WeaponProfile.MACE, HandPolicy.TWO_HANDED);

        map.put(WeaponProfile.SWORD, HandPolicy.DUAL);
        map.put(WeaponProfile.SABRE, HandPolicy.DUAL);
        map.put(WeaponProfile.WARHAMMER, HandPolicy.DUAL);
        map.put(WeaponProfile.AXE, HandPolicy.DUAL);

        map.put(WeaponProfile.NONE, HandPolicy.SINGLE);
        map.put(WeaponProfile.UNARMED, HandPolicy.SINGLE);
        map.put(WeaponProfile.PICKAXE, HandPolicy.SINGLE);
        map.put(WeaponProfile.SHOVEL, HandPolicy.SINGLE);
        map.put(WeaponProfile.HOE, HandPolicy.SINGLE);
        map.put(WeaponProfile.TRIDENT, HandPolicy.SINGLE);
        map.put(WeaponProfile.DAGGER, HandPolicy.SINGLE);
        return map;
    }

    /**
     * The hands of a profile. Unknown profiles are single, which is the answer that does not
     * take a hand away from anybody.
     */
    public static HandPolicy policyOf(WeaponProfile profile) {
        if (profile == null) {
            return HandPolicy.SINGLE;
        }
        return POLICIES.getOrDefault(profile, HandPolicy.SINGLE);
    }

    /**
     * Whether the profile is fought with in either hand.
     *
     * <p><b>The question the call sites ask, so they do not name the constants.</b> "Is this a
     * dual weapon" is a rule of this class; a call site that answers it by comparing against
     * {@code HandPolicy.DUAL} is a second opinion about the table, and the guard that says
     * the table lives in one place exists exactly to catch that.</p>
     */
    public static boolean isDual(WeaponProfile profile) {
        return policyOf(profile) == HandPolicy.DUAL;
    }

    /**
     * Whether the off hand is busy because of what the main hand holds.
     *
     * <p><b>The question the indicator asks and the duel asks.</b> A two handed weapon in the
     * main hand means the off hand is holding the other half of it, and nothing else can be
     * there: it does not guard and it does not fight.</p>
     */
    public static boolean offhandOccupied(HandPolicy mainPolicy) {
        return mainPolicy != null && mainPolicy.occupiesOffhand();
    }

    /**
     * Whether the off hand may be the source of the block.
     *
     * <p><b>The rule the General asked for: the off hand's block is disabled when the main
     * hand is not blockable.</b> Three facts in, one answer out, and each of them is a
     * different reason:</p>
     *
     * <ul>
     *   <li>A two handed weapon <b>occupies</b> the off hand. There is no second hand
     *       free, so a shield there is a shield that does nothing.</li>
     *   <li>A main hand that is <b>not fighting</b> (empty, a block, a piece of bread) does
     *       not stand in the way. The classic kit -- shield in the off hand, nothing in the
     *       main -- still covers, because the rule is about the two hands disagreeing, not
     *       about the main hand being empty.</li>
     *   <li>A main hand that is <b>fighting but cannot block itself</b> does not vouch for
     *       a block. The guard is one posture with one cost, and a player holding an axe and
     *       a shield would get a full three point cover that the axe cannot even take part
     *       in -- which is exactly the free block the unified guard was built to prevent.</li>
     * </ul>
     *
     * @param mainPolicy   the hands of the main hand's weapon
     * @param mainFights   whether the main hand's weapon is a weapon at all
     * @param mainCanGuard whether the main hand's item is worth a guard of its own
     */
    public static boolean offhandMayBlock(HandPolicy mainPolicy, boolean mainFights,
                                           boolean mainCanGuard) {
        if (offhandOccupied(mainPolicy)) {
            return false;
        }
        if (!mainFights) {
            return true;
        }
        return mainCanGuard;
    }

    /**
     * Whether the player is fighting with two weapons at once.
     *
     * <p><b>Both hands have to be dual.</b> A dual weapon in one hand and a shield in the
     * other is the ordinary kit, and it is not a duel: the off hand is covering, which is a
     * posture that stops you from swinging.</p>
     */
    public static boolean dualMode(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return mainPolicy == HandPolicy.DUAL && offPolicy == HandPolicy.DUAL;
    }

    /**
     * The speed factor that applies to the weapons in these hands.
     *
     * <p><b>One while there is one weapon, less while there are two.</b> The factor is the
     * same for both hands: the cost of a duel is that both weapons are slower, and it is
     * the same cost because the hands are busy in the same way.</p>
     */
    public static float speedFactor(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return dualMode(mainPolicy, offPolicy) ? DUAL_SPEED_FACTOR : 1.0F;
    }

    /**
     * Whether the off hand's weapon can attack.
     *
     * <p><b>The gate of the off hand attack, and it asks two questions.</b> The weapon has
     * to be a dual one, and the main hand has to have left the off hand alone.</p>
     */
    public static boolean offhandCanAttack(HandPolicy mainPolicy, HandPolicy offPolicy) {
        return !offhandOccupied(mainPolicy) && offPolicy != null && offPolicy.canFightInOffhand();
    }
}
