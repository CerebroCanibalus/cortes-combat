package com.cortes.combat.attack;

import com.cortes.combat.platform.CombatState;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.Hand;
import com.cortes.combat.guard.GuardHandler;
import com.cortes.combat.state.ChargeState;
import com.cortes.combat.state.CooldownState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The hard attack speed: the gate that decides whether a swing is allowed at all.
 *
 * <p>This is the permission, not the damage. The old vanilla behaviour multiplied damage by
 * how well timed the click was, which meant spamming paid more. Here a swing is either
 * allowed or it is not, and the damage is flat.</p>
 */
public final class AttackCooldown {

    private AttackCooldown() {
    }

    public static boolean isReady(Player player) {
        return isReady(player, Hand.MAIN);
    }

    /**
     * Whether the hand's weapon may swing.
     *
     * <p><b>Un cooldown por mano.</b> Las dos armas del duelo tienen su tempo, y el estado de
     * una no puede frenar a la otra: con un solo cooldown, golpear con la offhand frenaria a la
     * main, y el jugador sentiria que el juego le come los clicks.</p>
     */
    public static boolean isReady(Player player, Hand hand) {
        return cooldownOf(player, hand).isReady();
    }

    /** The cooldown of one hand. One place, so the two hands cannot drift. */
    private static CooldownState cooldownOf(Player player, Hand hand) {
        return hand == Hand.OFF
                ? CombatState.cooldownOffhand(player)
                : CombatState.cooldown(player);
    }

    private static void setCooldownOf(Player player, Hand hand, CooldownState state) {
        if (hand == Hand.OFF) {
            CombatState.setCooldownOffhand(player, state);
        } else {
            CombatState.setCooldown(player, state);
        }
    }

    private static ChargeState chargeOf(Player player, Hand hand) {
        return hand == Hand.OFF
                ? CombatState.chargeOffhand(player)
                : CombatState.charge(player);
    }

    private static void setChargeOf(Player player, Hand hand, ChargeState state) {
        if (hand == Hand.OFF) {
            CombatState.setChargeOffhand(player, state);
        } else {
            CombatState.setCharge(player, state);
        }
    }

    /**
     * Consume one swing: starts the cooldown and spends the accumulated charge.
     * Callers must check {@link #isReady} first; this does not.
     */
    public static void consume(Player player, int attackInterval) {
        consume(player, attackInterval, Hand.MAIN);
    }

    /**
     * Consume one swing of one hand: starts that hand's cooldown and spends its charge.
     *
     * <p><b>El gasto es de la mano que golpeo.</b> Un golpe de la offhand no puede vaciar la
     * carga de la main ni pagar su cooldown: son dos armas con dos tempos, y el duelo ya paga
     * su costo con el factor de velocidad.</p>
     */
    public static void consume(Player player, int attackInterval, Hand hand) {
        setCooldownOf(player, hand, new CooldownState(attackInterval));
        setChargeOf(player, hand, ChargeState.EMPTY);
    }

    /**
     * Open a swing, which is also what starts the charge counting.
     *
     * <p>Refused on a cooldown that is not ready, and refused silently for the same reason the
     * client refuses it: a press that visibly starts something and then does nothing reads as
     * dropped input.</p>
     *
     * <p>Ignored while a swing is already open, which is not a formality. A client that spams
     * presses must not accumulate charge faster than holding the button honestly would, and the
     * charge is the only thing a long hold is actually buying.</p>
     *
     * <p>The client checks the same condition before it ever sends this, from a value that is up
     * to one round trip old. That is why the check is repeated here rather than trusted: the
     * repeat is the rule and the client's copy is only the prediction.</p>
     *
     * <p><b>It now answers.</b> The press buffer needs to know whether the click was refused
     * here -- the one place "this press died" is true -- and a `void` made the call site guess
     * by asking the same gates a second time. The answer is the whole truth of one call and
     * nothing else.</p>
     */
    public static boolean beginCharge(Player player) {
        return beginCharge(player, Hand.MAIN);
    }

    /**
     * Open a swing of one hand.
     *
     * <p><b>La misma puerta para las dos manos, con la mano como dato.</b> El duelo no es un
     * sistema aparte: es esta puerta con {@link Hand#OFF}, y por eso las reglas (cooldown, carga,
     * cobertura) son exactamente las mismas y no hay una segunda opinion.</p>
     */
    public static boolean beginCharge(Player player, Hand hand) {
        if (!isReady(player, hand)) {
            return false;
        }
        // Covering and swinging are mutually exclusive, and the server is where that is decided.
        //
        // The client's copy of this gate reads its own prediction, which is at most one round trip
        // behind, so a player who covers and clicks in the same tick gets through it. Repeating
        // the check here is the same reason the readiness check is repeated: the repeat is the
        // rule and the client's copy is only the prediction.
        if (GuardHandler.isGuarding(player)) {
            return false;
        }
        // **Solo UNA carga a la vez, y la de esta mano se queda con el boton.**
        //
        // <p>El General lo pidio asi: no hace falta una segunda barra de carga para el arma
        // del lado izquierdo si <b>solo un arma puede cargar el golpe a la vez</b>, porque la
        // barra de siempre muestra la carga que esta pasando, sea de la main o de la
        // offhand.</p>
        //
        // <p>Y lo mismo para las habilidades cargadas (la pala antimaterial): la especial
        // entra en la misma exclusividad, asi que nunca hay dos barras con vida al mismo
        // tiempo.</p>
        cancelOtherCharges(player, hand);
        ChargeState current = chargeOf(player, hand);
        if (!current.holding()) {
            setChargeOf(player, hand, new ChargeState(0, true));
        }
        return true;
    }

    /**
     * Drops every charge that is not this hand's.
     *
     * <p><b>La otra mano y la especial.</b> La carga abandonada no se cobra: el swing que la
     * estaba contando se queda sin nada que resolver, y el server lo ve como un release sin
     * press abierto, que no cuesta nada.</p>
     */
    private static void cancelOtherCharges(Player player, Hand hand) {
        if (hand != Hand.OFF && CombatState.chargeOffhand(player).holding()) {
            CombatState.setChargeOffhand(player, CombatState.chargeOffhand(player).reset());
        }
        if (hand != Hand.MAIN && CombatState.charge(player).holding()) {
            CombatState.setCharge(player, CombatState.charge(player).reset());
        }
        if (CombatState.specialCharge(player).holding()) {
            CombatState.setSpecialCharge(player, CombatState.specialCharge(player).reset());
        }
    }

    /**
     * Drops both hit charges, whoever is holding them.
     *
     * <p><b>La puerta de la especial.</b> Cuando una habilidad cargada (la pala
     * antimaterial) arranca a cargar, los golpes se quedan sin carga: la exclusividad es de
     * una carga a la vez, y la de la especial es una carga mas.</p>
     */
    public static void cancelHitCharges(Player player) {
        if (CombatState.chargeOffhand(player).holding()) {
            CombatState.setChargeOffhand(player, CombatState.chargeOffhand(player).reset());
        }
        if (CombatState.charge(player).holding()) {
            CombatState.setCharge(player, CombatState.charge(player).reset());
        }
    }

    /**
     * Which hand is charging right now, or {@code null} if none is.
     *
     * <p><b>La pregunta de la barra unica.</b> El server manda el ratio de <em>quien</em> este
     * cargando, y la barra de siempre lo dibuja: por eso no hace falta una segunda barra para
     * el arma del lado izquierdo.</p>
     */
    public static Hand chargingHand(Player player) {
        if (CombatState.chargeOffhand(player).holding()) {
            return Hand.OFF;
        }
        if (CombatState.charge(player).holding()) {
            return Hand.MAIN;
        }
        return null;
    }

    /** Stop accumulating without spending anything, for a press that was abandoned. */
    public static void endCharge(Player player) {
        endCharge(player, Hand.MAIN);
    }

    /** Stop accumulating of one hand, for a press that was abandoned. */
    public static void endCharge(Player player, Hand hand) {
        setChargeOf(player, hand, chargeOf(player, hand).reset());
    }

    /** Drop the cooldown to zero without touching the charge, for a fresh session. */
    public static void resetCooldown(Player player) {
        CombatState.setCooldown(player, CooldownState.READY);
    }

    /** Lo mismo para una mano: la sesion nueva abre con las dos listas. (^_^) */
    public static void resetCooldown(Player player, Hand hand) {
        setCooldownOf(player, hand, CooldownState.READY);
    }

    /**
     * How charged the held weapon is, as a 0..1 ratio, classified.
     *
     * <p>The same {@link AttackTiming#chargeRatioFor} the damage is paid with, and deliberately
     * the only function that turns a tick count into a charge anywhere in the mod. This used to
     * hand out a raw {@code ticks / window} instead, which is the whole reason a two-tick click
     * used to draw a sliver of charge bar and twitch the camera: the damage was thresholded and
     * the readout was not, so the two disagreed about whether a click was a charge, and the
     * readout is the one a player looks at.</p>
     */
    public static float chargeRatio(Player player, ChargeProfile profile) {
        return chargeRatio(player, profile, Hand.MAIN);
    }

    /**
     * The charge of one hand, in the same units the damage is paid with.
     *
     * <p><b>La cuenta es una sola para las dos manos</b> ({@code AttackTiming#chargeRatioFor});
     * lo que cambia es de que estado se lee. Un duel que cobrara la carga con otra formula
     * seria un segundo criterio de "que es una carga cargada".</p>
     */
    public static float chargeRatio(Player player, ChargeProfile profile, Hand hand) {
        // Haste acelera la carga: la misma ventana efectiva que el server cobra en el swing
        // (CombatEngine#effectiveHasteWindow llama a esta funcion hermana).
        return AttackTiming.chargeRatioFor(
                chargeOf(player, hand).ticks(),
                AttackTiming.effectiveFullChargeTicks(profile.fullChargeTicks(),
                        WeaponStats.hasteLevelOf(player)),
                profile.canCharge());
    }

    /**
     * Drop the cooldown to zero. Used when the held item changes, because swapping weapons
     * should not carry a stale cooldown: the new weapon's interval applies from the swap.
     */
    public static void resetOnItemChange(Player player) {
        CombatState.setCooldown(player, CooldownState.READY);
    }

    public static int intervalFor(LivingEntity holder) {
        return intervalFor(holder, Hand.MAIN);
    }

    /**
     * The tempo of one hand's weapon, in ticks.
     *
     * <p><b>La offhand se mide contra el item, no contra el atributo del jugador.</b> El
     * atributo {@code ATTACK_SPEED} de un jugador lleva el modificador del item de la MAIN
     * (es lo que vanilla hace al equipar): el item de la offhand nunca entra en el atributo, asi
     * que leerlo de ahi daria el tempo de la otra arma. El item de la offhand se lee del item,
     * que es donde estan sus numeros.</p>
     */
    public static int intervalFor(LivingEntity holder, Hand hand) {
        if (hand == Hand.OFF) {
            return WeaponStats.offhandAttackInterval(holder);
        }
        return WeaponStats.attackInterval(holder);
    }

    public static ItemStack heldItem(Player player) {
        return player.getMainHandItem();
    }

    /** The item in one hand: the main hand's, or the off hand's. */
    public static ItemStack heldItem(Player player, Hand hand) {
        return hand == Hand.OFF ? player.getOffhandItem() : player.getMainHandItem();
    }
}
