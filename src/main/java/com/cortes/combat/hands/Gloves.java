package com.cortes.combat.hands;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.Hand;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.platform.CombatState;
import com.cortes.combat.state.GloveCombo;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The gloves: one weapon worn in two places, and the rules that come with that.
 *
 * <p><b>The pair, not the item.</b> A guante in one hand is a guante; a guante in <em>both</em>
 * hands is a pair, and the pair is a different weapon: the hands take turns, both buttons swing,
 * and there is one cooldown between them. The rule is symmetric on purpose -- it is not "the main
 * hand holds a glove", it is "both hands hold gloves", because what changes is how the work is
 * shared between the two hands.</p>
 *
 * <p><b>The server decides which hand strikes.</b> Every other weapon's hand comes from the
 * button (the duel) or from the policy (one hand or two). The gloves' hand comes from the turn:
 * main, off hand, main, off hand. The client predicts it to draw the arm; the server owns it.</p>
 */
public final class Gloves {

    /**
     * How much the fourth hit of the chain hits for.
     *
     * <p><b>Two.</b> The General's number, and it is on the resolved damage: the remate of a
     * charged glove is twice that swing, not twice a bare swing.</p>
     */
    public static final float FINISH_MULTIPLIER = 2.0F;

    /** How long the slowness of the remate lasts. Four seconds. */
    public static final int SLOWNESS_TICKS = 80;

    /** How long the weakness of the remate lasts. Four seconds. */
    public static final int WEAKNESS_TICKS = 80;

    private Gloves() {
    }

    /** The profile of whatever is in that hand. */
    private static WeaponProfile profile(ItemStack stack) {
        return WeaponStats.of(stack).profile();
    }

    /**
     * Whether both hands hold gloves.
     *
     * <p>Read from the items, not from a flag: the player can drop one, swap one, or pick one up
     * mid-fight, and the pair has to be true or false at the moment of the swing.</p>
     */
    public static boolean isPair(Player player) {
        if (player == null) {
            return false;
        }
        return HandRules.glovePair(
                profile(player.getMainHandItem()),
                profile(player.getOffhandItem()));
    }

    /**
     * The hand that strikes with this swing, and the turn advances.
     *
     * <p><b>Called once per resolved swing</b>, after the press gate: a swing that never opened
     * does not take a turn, or a refused press would eat the alternation.</p>
     */
    public static Hand strikeHand(Player player, Hand pressed) {
        if (!isPair(player)) {
            return pressed;
        }
        GloveCombo combo = CombatState.gloveCombo(player);
        Hand strike = combo.isOffhandNext() ? Hand.OFF : Hand.MAIN;
        CombatState.setGloveCombo(player, combo.onSwing());
        return strike;
    }

    /**
     * The hand whose cooldown the swing pays.
     *
     * <p><b>One cooldown for the pair, and it is the main's.</b> Each hand has its own cooldown
     * for the duel, because there the two weapons are two weapons with two tempos. The gloves are
     * one weapon in two hands: with a cooldown per hand, alternating would let the player swing
     * every three ticks instead of every six, and the fastest weapon in the game would be twice
     * as fast as written. The HUD shows the main's ring, which is the one that is really running.</p>
     */
    public static Hand cooldownHand(Player player, Hand strike) {
        return isPair(player) ? Hand.MAIN : strike;
    }

    /**
     * Whether the next hit of this player is the remate: the fourth of the chain.
     *
     * <p>Asked before the hit, because the remate <em>is</em> the fourth hit: asking after would
     * make the multiplier land one hit late, and the player would see the finisher on the
     * fifth.</p>
     */
    public static boolean isFinisher(Player player) {
        return isPair(player) && CombatState.gloveCombo(player).isFinisher();
    }

    /** The chain as it stands. */
    public static GloveCombo combo(Player player) {
        return CombatState.gloveCombo(player);
    }

    /**
     * A hit landed: the chain advances, and the remate closes it.
     *
     * <p>After the remate the chain starts again at zero and the turn keeps going: the fifth hit
     * is the first of the next chain, and it is with the other hand.</p>
     */
    public static void onHitLanded(Player player, boolean finisher) {
        GloveCombo combo = CombatState.gloveCombo(player);
        CombatState.setGloveCombo(player,
                finisher ? combo.afterFinisher() : combo.onHit());
    }
}
