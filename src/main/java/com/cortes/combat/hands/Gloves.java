package com.cortes.combat.hands;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.Hand;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.GloveItem;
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
     * Si el par es del Guardian, que es el unico que tiene el golpe sonico. (o_o)
     *
     * <p><b>Se pregunta por el MATERIAL y no por el item</b>: el tier del Guardian comparte clase
     * con los otros cinco, y una lista de ids seria una segunda verdad que hay que mantener al dia
     * cada vez que se agregue un tier. El material ya es esa verdad.</p>
     */
    public static boolean isWardenPair(Player player) {
        if (player == null) {
            return false;
        }
        return isWarden(player.getMainHandItem()) && isWarden(player.getOffhandItem());
    }

    private static boolean isWarden(ItemStack stack) {
        return stack != null
                && stack.getItem() instanceof GloveItem glove
                && glove.material() == WeaponMaterial.WARDEN;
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
        // **La mano sale del ciclo DEL BOTON que golpeo.** El izquierdo empieza con la main y el
        // derecho con la offhand; despues cada uno alterna (ver `GloveCombo#handFor`). El turno
        // del cliente predice lo mismo con el mismo numero, asi que el brazo que se dibuja y la
        // mano que cobra son la misma. (^_^)
        Hand strike = combo.handFor(pressed);
        CombatState.setGloveCombo(player, combo.onSwing(pressed));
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
     * La mano cuya CARGA abre este boton.
     *
     * <p><b>El par tiene UNA carga, la de la main</b>, igual que tiene un solo cooldown: es un
     * arma en dos manos. El boton decide que brazo golpea (el turno), no que carga se abre. Si el
     * derecho abriera la carga de la offhand, el par dejaria una carga viva en la mano que no
     * paga y el `consume` del cooldown de la main no la cerraria nunca: la barra mostraria una
     * carga fantasma. (^_^)</p>
     */
    public static Hand chargeHand(Player player, Hand pressed) {
        return isPair(player) ? Hand.MAIN : pressed;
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

    /**
     * Que mano golpearia este boton AHORA, sin gastar el turno.
     *
     * <p><b>Para el anuncio en tercera persona.</b> El server tiene que decirle a los que miran
     * <em>que brazo</em> se movio, y eso es lo mismo que decide {@link #strikeHand} -- pero
     * preguntarlo con {@code strikeHand} avanzaria el turno dos veces. Esta es la misma pregunta
     * sin el efecto. (^_^)</p>
     */
    public static Hand nextHand(Player player, Hand pressed) {
        if (!isPair(player)) {
            return pressed;
        }
        return CombatState.gloveCombo(player).handFor(pressed);
    }

    /** The chain as it stands. */
    public static GloveCombo combo(Player player) {
        return CombatState.gloveCombo(player);
    }

    /**
     * El pitch del golpe que ACABA de pegar, segun cuantos golpes encadenados lleva.
     *
     * <p><b>El escalon es la unica senal del contador.</b> El remate pega el doble y tiene su
     * propio arte y su propio sonido; lo que el jugador no tenia era forma de saber que estaba a
     * un golpe del remate sin contar. Cuatro escalones de un 8% son audibles sin sonar desafinados,
     * y el cuarto (el remate) vuelve a 1.0 porque ahi ya no hay nada que anunciar. (o_o)</p>
     *
     * @param hits el contador DESPUES de este golpe: 1 para el primero de la cadena
     */
    public static float hitPitch(int hits) {
        int step = Math.max(0, Math.min(FINISH_SOUND_STEPS - 1, hits - 1));
        return 1.0F + PITCH_STEP * step;
    }

    /** Cuantos golpes tienen escalon propio antes de que el remate tome el sonido. */
    private static final int FINISH_SOUND_STEPS = 3;

    /** Cuanto sube cada golpe de la cadena. */
    public static final float PITCH_STEP = 0.08F;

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
