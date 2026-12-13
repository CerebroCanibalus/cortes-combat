package com.cortes.combat.special;

import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.enchant.CombatEnchantRules;

import net.minecraft.world.item.ItemStack;

/**
 * The halberd's sweep, as numbers.
 *
 * <p>Pure for the same reason {@link LungeDamage} is: this is the formula that decides what the
 * weapon's special is worth, and a formula that can only be checked by launching a client is a
 * formula that is wrong until a playtest finds it.</p>
 *
 * <p><b>And it is a class rather than four constants beside the handler</b> because the four
 * numbers are one decision, not four. The sweep reached further, shoved harder and hit everything
 * in the arc for <em>exactly what one swing costs</em>, which is the playtest's "it is literally a
 * better version of the normal attack". There was no single number that was too high: the cooldown
 * was the one that was wrong, because a special that costs the same as the attack it replaces is
 * not a special, it is the attack with a wider hitbox.</p>
 */
public final class HalberdSweep {

    /**
     * Swings the sweep is worth.
     *
     * <p>Four, not one. At one the sweep was strictly better than the click it competes with --
     * more targets, more reach, more shove, same price -- and the only honest answer to that is
     * that the button should be removed. At four the choice is real: a sweep is 72 ticks, four
     * halberd swings are 72 ticks, and the sweep only wins from <b>five</b> mobs up. One mob, three
     * and a half times less damage per second.</p>
     *
     * <p>Below the lunge's eight, on purpose. The lunge is the ropera's whole identity and the
     * sweep is one of the halberd's two buttons; making the halberd's alternative as expensive as
     * the ropera's signature move would make the halberd's cheaper button the interesting one.</p>
     */
    public static final float COOLDOWN_FACTOR = 4.0F;

    /**
     * How hard the arc shoves, against the tap's 0.55 and a full charge's 1.0.
     *
     * <p>Four fifths, so it is more than a tap and less than a hit that was charged for. A sweep
     * that shoved as hard as a charged swing would be paying for reach, spread and four swings of
     * cooldown with one extra thing, which is how a special ends up strictly better than an
     * attack again.</p>
     */
    public static final float PUSH = 0.8F;

    /**
     * How much further the arc reaches than the thrust.
     *
     * <p>A sweep is the same weapon used differently: the blade is swung, and a swung blade covers
     * more ground than a stab. Scaling the weapon's own reach instead of writing a second number
     * is what keeps a halberd at a different tier being a halberd at a different length.</p>
     */
    public static final float RANGE_SCALE = 1.35F;

    /**
     * How much wider the arc opens, as a fraction of the weapon's own horizontal angle.
     *
     * <p>Same reasoning as the distance, and the vertical angle is left alone: the halberd's 35
     * degrees is already the tallest thing in the game and widening it as well would make the
     * special a cone and not a sweep.</p>
     */
    public static final float WIDTH_SCALE = 1.35F;

    /**
     * Where the arc particle sits, as a fraction of the reach it belongs to.
     *
     * <p>A share rather than the fixed 1.2 blocks it used, because a longer arc drawn at the old
     * distance reads as a particle floating next to the player rather than at the edge of the
     * thing that just happened.</p>
     */
    public static final float ARC_OFFSET_SHARE = 0.3F;

    /**
     * A partir de esta carga, el release del modo corte es un barrido y no un golpe. (o_o)
     *
     * <p><b>Ochenta por ciento, y no cien.</b> El barrido dejo de ser un boton aparte: ahora su
     * precio es la carga lenta del modo corte, y pedir el cien exacto convertiria una especial en
     * un quick-time event de un tick. Desde ochenta el jugador que ya decidio cargar cobra el
     * arco, y el tramo 0.80..1.00 es donde crecen el dano y la debilidad.</p>
     */
    public static final float SWEEP_THRESHOLD = 0.80F;

    /** La debilidad del barrido arranca en cuatro segundos. (o_o) */
    public static final int WEAKNESS_MIN_TICKS = 80;

    /** Y llega a seis si el golpe fue a carga plena. (o_o) */
    public static final int WEAKNESS_MAX_TICKS = 120;

    /** Debilidad I: un solo nivel, que ya es un mordisco al dano del enemigo. (o_o) */
    public static final int WEAKNESS_AMPLIFIER = 0;

    private HalberdSweep() {
    }

    /**
     * Si este release es un barrido. (o_o)
     *
     * <p>El mismo umbral que pregunta el server para cobrar el arco, para que el cliente no
     * prometa un barrido que el motor va a resolver como golpe simple.</p>
     */
    public static boolean isSweep(float chargeRatio) {
        return chargeRatio >= SWEEP_THRESHOLD;
    }

    /**
     * Cuanto dura la debilidad del barrido, en ticks; cero si no fue barrido. (o_o)
     *
     * <p><b>Escala con la carga</b> entre el umbral y el cien: cuatro segundos justo al 0.80 y
     * seis al 1.00. Es el unico tramo de la formula que premia cargar de mas en vez de castigar
     * no haber llegado, y es lo que hace del barrido un controlador y no solo un multiplicador
     * de dano.</p>
     */
    public static int weaknessTicks(float chargeRatio) {
        if (!isSweep(chargeRatio)) {
            return 0;
        }
        float span = Math.max(1.0E-6F, 1.0F - SWEEP_THRESHOLD);
        float over = Math.min(1.0F, (chargeRatio - SWEEP_THRESHOLD) / span);
        return Math.round(WEAKNESS_MIN_TICKS + over * (WEAKNESS_MAX_TICKS - WEAKNESS_MIN_TICKS));
    }

    /**
     * Si el arma en la mano <b>dibuja</b> el cono del barrido: solo si su boton derecho es un
     * barrido. (o_o)
     *
     * <p><b>El marcador tiene que decir lo que el boton hace, y en la alabarda eso depende de la
     * postura.</b> El corte lleva {@code sweep_on_charge}: su click derecho carga y barre, y el
     * cono que se muestra es el del barrido (x1.35, y x1.35 mas con Barredor). La lanza lleva
     * {@code thrust}: su click derecho es una estocada comun y su alcance es el suyo, seis
     * bloques. Escalar el marcador en las dos posturas le dibujaba a la lanza ocho bloques que no
     * alcanza, que es exactamente la mentira del veto C4 con el signo cambiado: ahi el marcador se
     * quedaba corto, aca se pasa.</p>
     *
     * <p>La pregunta es el <b>verbo de la postura activa</b> y no el perfil del arma, porque las
     * dos posturas son la misma arma con dos botones derechos distintos.</p>
     */
    public static boolean shows(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return com.cortes.combat.platform.ItemStances.verb(stack)
                == com.cortes.combat.stance.StanceVerb.SWEEP_ON_CHARGE;
    }

    /** The cone the sweep actually sweeps.
     *
     * <p>Its own method rather than a call site scaling two of the three numbers, because the
     * vertical angle is deliberately <em>not</em> scaled and a caller doing arithmetic on a
     * {@code ReachProfile} has no way to know that.</p>
     */
    public static ReachProfile reachFor(ReachProfile weapon) {
        return reachFor(weapon, 0);
    }

    /**
     * The same, with Barredor's level folded in.
     *
     * <p><b>The level is an argument rather than something this class looks up</b>, and the reason is
     * the same one that puts every other number here: this file is the formula, the stack is the
     * world, and a formula that reads the world cannot be checked without one. The call site reads the
     * enchantment; this multiplies.</p>
     *
     * <p>Both scales move together, and that is the decision rather than a convenience. A sweep that
     * grew longer without growing wider would be a thrust with a longer reach -- and the halberd
     * already has a thrust. What Barredor sells is <em>more of the arc</em>, so the arc is what
     * grows.</p>
     */
    public static ReachProfile reachFor(ReachProfile weapon, int level) {
        return new ReachProfile(
                weapon.distance() * CombatEnchantRules.sweepScale(level, RANGE_SCALE),
                weapon.horizontalAngle() * CombatEnchantRules.sweepScale(level, WIDTH_SCALE),
                weapon.verticalAngle());
    }

    /** What the sweep costs, in ticks, off the weapon's own swing interval. */
    public static int cooldownFor(int attackInterval) {
        return Math.max(1, Math.round(attackInterval * COOLDOWN_FACTOR));
    }

    /** How far ahead of the player the arc is drawn. */
    public static double arcOffset(ReachProfile sweep) {
        return sweep.distance() * ARC_OFFSET_SHARE;
    }
}