package com.cortes.combat.thirdperson;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.WeaponProfile;

/**
 * What a weapon does to the body holding it, in degrees.
 *
 * <h2>The one convention, and where it comes from</h2>
 *
 * <p><b>Negative {@code xRot} is the arm coming forward. That is read out of vanilla, not
 * remembered.</b> {@code HumanoidModel#setupAttackAnimation} is the ground truth for all three
 * axes and it is unambiguous:
 * {@code modelpart.xRot -= f1 * 1.2F + f2} -- a swing is <b>negative</b> and peaks at 68.8 degrees,
 * because vanilla's own {@code f} is {@code 1 - (1 - attackTime)^4}, a whip curve that is slow off
 * the mark and fast through the middle. {@code poseRightArm}'s {@code ITEM} case,
 * {@code xRot * 0.5 - PI/10}, is negative too, and that is a player holding a sword.</p>
 *
 * <p>The lateral sign is read from the same method as well: {@code modelpart.zRot = modelpart.zRot
 * + sin(attackTime * PI) * -0.4F}. <b>Vanilla's own swing rolls the arm by up to -22.9 degrees</b>,
 * so a negative roll is the direction a cut travels across the body. Before this was read, the roll
 * was left at zero with a comment saying the sign was a guess -- and a guessed sign on a shoulder
 * puts the shoulder in the wrong place, which is worse than not moving it.</p>
 *
 * <h2>The height a wind-up and a strike agree on</h2>
 *
 * <p><b>{@link #CHARGE_ARM_PITCH} and {@link #STRIKE_ARM_PITCH} are the same number, and that is
 * not a coincidence.</b> They are the height the arm is raised to, and the reason they match is the
 * hand-off: the charge unwinds while the strike ramps, so at the moment the swing starts the arm
 * is already up. If the strike peaked somewhere else, the arm would jump there on one tick and the
 * playtest would call the swing broken -- which is exactly what happened when they were 34 and
 * -46.</p>
 *
 * <p>One height means the swing is a single continuous motion whatever the charge was: the arm goes
 * up to the wind-up, the strike re-asserts the same height rather than reaching for a different
 * one, and it falls to rest as the bump decays. That is "a chop from above, ending at rest", and it
 * is one shape instead of two that have to be reconciled.</p>
 *
 * <p>Pure, so every number here is checked in a unit test rather than by looking at a player.</p>
 */
public final class BodyPoses {

    /**
     * The height the arm is raised to, and the reason it is negative.
     *
     * <p><b>The previous values were all positive and every one of them was reported as "backwards"
     * -- the charge, the guard, and by extension the strike.</b> Positive {@code xRot} is the arm
     * going <em>back</em>: the arm hangs down and rotating the other way takes its lower end behind
     * the body. That is the opposite of a wind-up, and the number that would put it there was 34,
     * which on top of vanilla's own idle of about -18 only moves the arm 16 degrees -- a nudge
     * backwards, which is what "it charges, but towards the back" describes exactly.</p>
     *
     * <p>Negative, and large enough to leave the ground: at 80 degrees on top of the idle the arm
     * is horizontal and the weapon is up and out, which is the posture a person winds up into.</p>
     */
    private static final float CHARGE_ARM_PITCH = -104.0F;

    /** The off hand comes part way, because a two-handed wind-up has both arms in it. */
    private static final float CHARGE_OFF_ARM_PITCH = -52.0F;

    /**
     * The guard, and it is a <em>replacement</em> of the arm's pitch rather than an addition.
     *
     * <p>That is because vanilla's {@code poseBlockingArm} already put the arm at
     * {@code xRot * 0.5 - 0.942} -- 54 degrees forward -- while the player holds the weapon up.
     * Adding to it, or worse replacing it with a positive number, swung the arm from forward-up to
     * hanging-back, which is the second "it is backwards" the playtest reported.</p>
     *
     * <p><b>Seventy four is deliberately past vanilla's own 54.</b> A sword guard holds the blade
     * higher than a shield does, and this arm joint is the only one there is -- there is no elbow
     * to fold -- so the height has to come from here.</p>
     */
    private static final float GUARD_ARM_PITCH = -74.0F;

    /** The off hand barely moves. Two arms converging on the chest is not a stance. */
    private static final float GUARD_OFF_ARM_PITCH = -10.0F;

    /**
     * Five degrees of torso, toward the blade.
     *
     * <p>Asked for by name: "MUY LIGERAMENTE ladeado hacia la espada". Five is nearly nothing on
     * purpose -- this field also carries the walk cycle, the crouch and vanilla's own swing yaw,
     * and an offset big enough to notice lands on top of those instead of beside them, which reads
     * as a lurch rather than as a stance.</p>
     */
    private static final float GUARD_BODY_YAW = 5.0F;

    /**
     * The strike peaks at the wind-up's own height, which is the whole reason the two match.
     *
     * <p><b>Both are additive, and the reason is the hand-off.</b> The charge unwinds while the
     * strike ramps, so the two overlap and their sum is what the arm shows: it reaches the wind-up's
     * height, deepens through the middle of the swing as the strike takes over, and comes down as
     * both decay. A strike that <em>replaced</em> the arm's pitch would write a small number on the
     * first tick of the swing and drop the wind-up on the floor -- the same collapse, in the other
     * direction. Sharing a height is what makes the sum continuous.</p>
     *
     * <p>The bump carries it up and lets it fall, so the arm leaves rest, rises past the horizontal
     * to this, and comes back down to rest as the bump decays. The playtest asked for exactly that
     * shape: "it should start from above in a chop downwards, ending in the resting position".</p>
     */
    private static final float STRIKE_ARM_PITCH = -104.0F;

    /**
     * Fourteen degrees across the body, negative, because that is the direction vanilla swings.
     *
     * <p>Asked for as "slightly lateral so it has some naturalness", and the sign is not a taste
     * call: {@code setupAttackAnimation}'s own {@code zRot += sin(attackTime * PI) * -0.4F} is the
     * lateral component of a cut, and it is negative. Fourteen is about a third of vanilla's own,
     * because vanilla swings flat and this one chops.</p>
     */
    private static final float STRIKE_ARM_ROLL = -14.0F;

    private static final float STRIKE_OFF_ARM_PITCH = -34.0F;

    /**
     * The chop's height, and it is the wind-up's height again on purpose.
     *
     * <p><b>The same number as {@link #CHARGE_ARM_PITCH}, and that is the whole hand-off.</b> The
     * charge is at full when the button comes up and the chop starts at one, so the two meet with
     * no step between them. Change one without the other and the arm jumps that difference on the
     * first tick of every charged swing -- which is what the playtest reported as the release
     * going up, back when the chop was riding the strike's bump instead.</p>
     */
    private static final float CHOP_ARM_PITCH = -140.0F;

    /**
     * Thirty two degrees across, negative, and more than twice the strike's fourteen.
     *
     * <p><b>"More lateral, toward the player's body, diagonal."</b> The direction is vanilla's --
     * {@code setupAttackAnimation} rolls the attacking arm by {@code -0.4} at its peak, and its cut
     * travels diagonally across the body -- and the magnitude is the ask. A chop that only pitchs
     * is a guillotine; the roll is what makes it a swing that ends somewhere other than where it
     * started.</p>
     */
    private static final float CHOP_ARM_ROLL = -54.0F;

    /** The off hand follows at half, as on every other swing. */
    private static final float CHOP_OFF_ARM_PITCH = 0.0F;

    /**
     * The off hand on the haft: the second grip of a weapon of two hands.
     *
     * <p><b>El brazo que no esta haciendo nada tambien dice algo.</b> Una alabarda se maneja
     * con las dos manos, asi que el brazo izquierdo no cuelga: esta en el astil. Y en tercera
     * persona eso es la unica senal de que el arma es de dos manos -- sin ella, un jugador con
     * una alabarda en una mano y un escudo en la otra parece el mismo que cualquier otro, y el
     * escudo (que la alabarda ocupa) parece estar haciendo algo.</p>
     *
     * <p><b>Los numeros son una primera pasada, y estan para el playtest.</b> El pitch es
     * adelante (la convention del archivo: negativo es adelante) y el yaw cruza el cuerpo, que
     * es lo que hace un brazo que llega al astil en diagonal. Lo que no es una guess es el
     * signo: el yaw de la izquierda es POSITIVO, como el del arcabuz (que es el otro caso de
     * las dos manos en este archivo) y como el de vanilla en
     * {@code animateCrossbowHold}.</p>
     */
    private static final float HAFT_OFF_ARM_PITCH = -40.0F;

    private static final float HAFT_OFF_ARM_YAW = 20.0F;

    /** El agarre centrado de un arma melee de dos manos: mismo pitch y yaw espejado. (o_o) */
    private static final float GRIP_ARM_PITCH = -38.0F;

    private static final float GRIP_ARM_YAW = 16.0F;

    private static final float GRIP_ARM_ROLL = 6.0F;

    /**
     * The sabre's parry, which is the guard's height and none of the guard's stillness.
     *
     * <p><b>The playtest's "the shotel has no animation for when it parries" was true of the body
     * and not of the viewmodel.</b> The sabre has a parry track there and always did; there was
     * simply nothing behind it in third person, so from behind a parry was an arm doing nothing at
     * all while the weapon in the hand did something.</p>
     *
     * <p><b>Higher than the guard on purpose.</b> A parry is not a stance that is held, it is a
     * blade turned to meet one blow, and the difference reads as height and a little more roll:
     * the weapon is up and across the body rather than up in front of it.</p>
     */
    private static final float PARRY_ARM_PITCH = -96.0F;

    /** Across the body, and negative for the reason the strike's roll is. */
    private static final float PARRY_ARM_ROLL = -22.0F;

    /**
     * A ratio, or nothing.
     *
     * <p><b>And "nothing" for a NaN, which {@code Math.min} and {@code Math.max} do not do.</b>
     * Both propagate it: {@code Math.max(0.0F, Math.min(1.0F, Float.NaN))} is NaN, and a NaN limb
     * angle is not a limb drawn wrong, it is the whole player model failing to render with a stack
     * trace in the log. These ratios come off the network and off attribute values other mods can
     * touch, so "impossible" has to be answered rather than assumed.</p>
     */
    static float clamp01(float value) {
        if (Float.isNaN(value) || value <= 0.0F) {
            return 0.0F;
        }
        return Math.min(1.0F, value);
    }

    private BodyPoses() {
    }

    /**
     * The body while a weapon is charging, and nothing at all while it is not.
     *
     * <p><b>The arms go UP and FORWARD, and that is the bug this rewrite fixes.</b> The previous
     * version was positive, which is the arm going backwards -- and the playtest described exactly
     * that: "now it seems it charges as it should, but in reverse, towards the back".</p>
     *
     * <p>Scaled by the charge, so the pose itself is the readout. The bar under the crosshair is
     * ours; this is the same number said on the body, which is what a player is looking at when
     * they are three seconds into an axe commit with somebody behind them.</p>
     */
    public static BodyPose charging(WeaponProfile profile, ChargeProfile charge,
                                    float chargeRatio) {
        if (charge == null || !charge.canCharge()) {
            return BodyPose.NONE;
        }
        float how = clamp01(chargeRatio);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                CHARGE_ARM_PITCH * how, 0.0F, 0.0F,
                CHARGE_OFF_ARM_PITCH * how, 0.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * The body while covering with a weapon that can.
     *
     * <p><b>Only the weapon arm goes up.</b> The previous version brought the off arm across too,
     * and with no roll to separate them the two arms converged on the chest. The off hand now only
     * comes part of the way up, which is what a person holding a covering stance actually looks
     * like with their other arm.</p>
     */
    public static BodyPose guarding(GuardProfile guard, float howFar) {
        if (guard == null || !guard.canGuard()) {
            return BodyPose.NONE;
        }
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                GUARD_ARM_PITCH * how, 0.0F, 0.0F,
                GUARD_OFF_ARM_PITCH * how, 0.0F, 0.0F,
                0.0F, GUARD_BODY_YAW * how);
    }

    /**
     * The strike, which the first version of this file did not have at all.
     *
     * <p><b>Its absence is why the playtest said "the hit animation is not visible".</b> The local
     * player's vanilla swing is suppressed -- {@code ItemViewModel#ownsSwing} exists so the
     * viewmodel is not drawn on top of the arm's -- and nothing replaced it. Every other player on
     * the server swings normally, from the server's {@code player.swing()}; the local player, in
     * third person, swung with nothing.</p>
     *
     * <p><b>And then it was forty six degrees forward, which is what the second report was: "the
     * normal hit looks really bad, it is like a little forward stab".</b> Forty six on top of
     * vanilla's idle is sixty four, which is a poke. It is now the same height as the wind-up, so
     * the bump lifts the arm and drops it, and the drop is the chop.</p>
     */
    public static BodyPose striking(float howFar) {
        return striking(howFar, 1);
    }

    /**
     * The strike, with a variant. The three are the same bump in different directions: the
     * baseline is a diagonal cut from the right, the zero crosses from the left and the two is
     * heavier and more vertical. (o_o)
     *
     * <p><b>The variant is an index and not a random draw.</b> A random angle would differ
     * between two clients watching the same player; the seed travels in the frame and both ends
     * compute the same one.</p>
     */
    public static BodyPose striking(float howFar, int variant) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        float pitch;
        float yaw;
        float roll;
        float offPitch;
        float offYaw;
        switch (Math.floorMod(variant, 3)) {
            case 0 -> {
                pitch = -98.0F;
                yaw = 20.0F;
                roll = -38.0F;
                offPitch = -22.0F;
                offYaw = -8.0F;
            }
            case 2 -> {
                pitch = -112.0F;
                yaw = -4.0F;
                roll = -8.0F;
                offPitch = -42.0F;
                offYaw = 6.0F;
            }
            default -> {
                pitch = STRIKE_ARM_PITCH;
                yaw = -18.0F;
                roll = STRIKE_ARM_ROLL;
                offPitch = STRIKE_OFF_ARM_PITCH;
                offYaw = 10.0F;
            }
        }
        return new BodyPose(
                pitch * how, yaw * how, roll * how,
                offPitch * how, offYaw * how, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * The chop: the normal hit, and the one that only falls.
     *
     * <p><b>Scaled by a number that decays and never rises, which is the whole difference from
     * {@link #striking}.</b> The strike is scaled by a bump -- {@code sin(sqrt(phase) * PI)} -- so
     * the arm starts at rest, rises through the middle and comes back, and the playtest read the
     * rising half as the hit: it starts from below and goes up. The ropera and the dagger sound
     * right doing exactly that, because a thrust goes that way, so this exists rather than the
     * strike being changed.</p>
     *
     * <p>Here the arm is already at the wind-up's height on the first frame and the only thing left
     * is the fall, so what the player sees is a blade coming down and finishing in the resting
     * position -- the two things that were asked for by name.</p>
     */
    public static BodyPose chopping(float howHigh) {
        return chopping(howHigh, 1);
    }

    /**
     * El tajo con variante: la base cae en diagonal, la cero barre de costado y la dos es un
     * hachazo vertical mas largo. Las tres bajan desde arriba y terminan en reposo. (o_o)
     */
    public static BodyPose chopping(float howHigh, int variant) {
        float how = clamp01(howHigh);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        float pitch;
        float yaw;
        float roll;
        switch (Math.floorMod(variant, 3)) {
            case 0 -> {
                pitch = -118.0F;
                yaw = -46.0F;
                roll = -12.0F;
            }
            case 2 -> {
                pitch = -146.0F;
                yaw = 4.0F;
                roll = -6.0F;
            }
            default -> {
                pitch = CHOP_ARM_PITCH;
                yaw = -10.0F;
                roll = CHOP_ARM_ROLL;
            }
        }
        return new BodyPose(
                pitch * how, yaw * how, roll * how,
                CHOP_OFF_ARM_PITCH * how, 0.0F, 0.0F,
                0.0F, 0.0F);
    }
    /**
     * La estocada de la lanza, en tercera persona: el brazo sale adelante y bajo, casi sin girar.
     * (o_o)
     *
     * <p><b>Distinta del tajo a proposito.</b> El corte de la alabarda baja la hoja en diagonal
     * ({@code chopping}); la lanza empuja en linea. El ruido en el canal es el mismo que el de
     * {@code striking}, pero la pose no: aca el brazo va al frente y no arriba.</p>
     */
    public static BodyPose thrusting(float howFar) {
        return thrusting(howFar, 1);
    }

    /** La estocada con variante: la base recta, la cero sesgada y la dos mas alta y rigida. (o_o) */
    public static BodyPose thrusting(float howFar, int variant) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        float pitch;
        float yaw;
        float roll;
        float offPitch;
        float offYaw;
        switch (Math.floorMod(variant, 3)) {
            case 0 -> {
                pitch = -58.0F;
                yaw = 8.0F;
                roll = -12.0F;
                offPitch = -14.0F;
                offYaw = -4.0F;
            }
            case 2 -> {
                pitch = -64.0F;
                yaw = -6.0F;
                roll = -6.0F;
                offPitch = -22.0F;
                offYaw = 4.0F;
            }
            default -> {
                pitch = TROM_ARM_PITCH;
                yaw = 0.0F;
                roll = TROM_ARM_ROLL;
                offPitch = TROM_OFF_ARM_PITCH;
                offYaw = 0.0F;
            }
        }
        return new BodyPose(
                pitch * how, yaw * how, roll * how,
                offPitch * how, offYaw * how, 0.0F,
                0.0F, 0.0F);
    }

    /** El brazo al frente: la punta va hacia donde mira el jugador. (o_o) */
    private static final float TROM_ARM_PITCH = -60.0F;
    private static final float TROM_ARM_ROLL = -3.0F;
    private static final float TROM_OFF_ARM_PITCH = -18.0F;

    /**
     * The sabre's parry: the blade up and turned across, for the length of the window.
     *
     * <p>Present because the playtest was right: the viewmodel had a parry and the body had
     * nothing, so from behind the weapon in the hand moved and the arm did not.</p>
     */
    public static BodyPose parrying(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                PARRY_ARM_PITCH * how, 0.0F, PARRY_ARM_ROLL * how,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * The ropera's lunge: the arm out in front and the body turned into it.
     *
     * <p><b>The body turns, and that is the difference from the viewmodel.</b> In first person there
     * is no torso, so the lunge is a blade going forward. Here there is one, and a lunge whose torso
     * stayed square reads as an arm reaching out of a stationary player.</p>
     */
    public static BodyPose lunging(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                LUNGE_ARM_PITCH * how, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, LUNGE_BODY_YAW * how);
    }

    /**
     * The halberd's sweep, and the body carries the arc.
     *
     * <p><b>The arm's roll now carries it too, because the sign has been read.</b> It was zero
     * with a comment saying a wrong sign on a shoulder is worse than not moving it -- true, and the
     * fix was to read {@code setupAttackAnimation} rather than to keep guessing. The torso still
     * turns with it, which is what vanilla's own swing does.</p>
     */
    public static BodyPose sweeping(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                SWEEP_ARM_PITCH * how, SWEEP_ARM_YAW * how, SWEEP_ARM_ROLL * how,
                0.0F, 0.0F, 0.0F,
                0.0F, SWEEP_BODY_YAW * how);
    }

    // **The lunge.** Straight out in front, and the body turned into it.
    private static final float LUNGE_ARM_PITCH = -58.0F;
    private static final float LUNGE_BODY_YAW = -8.0F;

    // **The sweep.** The arm comes up, yaws ACROSS the body and rolls, and the torso turns.
    private static final float SWEEP_ARM_PITCH = -68.0F;
    private static final float SWEEP_ARM_YAW = -42.0F;
    private static final float SWEEP_ARM_ROLL = -48.0F;
    private static final float SWEEP_BODY_YAW = 14.0F;
    /**
     * The shouldered aim, and every number in it is read out of vanilla's crossbow.
     *
     * <p><b>{@code AnimationUtils.animateCrossbowHold}, converted.</b> The playtest asked for the
     * rifle to be aimed forward in both arms "parecido a la ballesta", and the ballesta''s third
     * person pose is a method in vanilla with its numbers written down:</p>
     *
     * <pre>
     *   animateCrossbowHold(rightArm, leftArm, head, true)
     *     rightArm.yRot = -0.3F + head.yRot
     *     leftArm.yRot  =  0.6F + head.yRot
     *     rightArm.xRot  = -PI/2 + head.xRot + 0.1F
     *     leftArm.xRot   = -1.5F + head.xRot
     * </pre>
     *
     * <p>In degrees: -17.2 of yaw and -84.3 of pitch on the weapon arm, +34.4 and -85.9 on the
     * other. A player holding a charged crossbow has both arms out at shoulder height, and that is
     * the pose that was asked for.</p>
     *
     * <p><b>Why the pitches are sixteen degrees shallower than vanilla''s.</b> Vanilla
     * <em>writes</em> those numbers onto the arm; this file <em>adds</em> to it, because
     * {@code PlayerModelMixin} sits at the tail of {@code setupAnim} and every other pose here is
     * an offset from the walk cycle. The arm''s own rest is {@code xRot * 0.5 - PI/10} -- about -18
     * degrees for a player standing still holding something -- so -84.3 is reached by adding -66.</p>
     *
     * <p><b>That coupling to vanilla''s -18 is a real debt and it is stated rather than hidden.</b>
     * The alternative was a replace, and the guard has one because {@code poseBlockingArm} had
     * already moved its arm; nothing here has. If a future version changes that idle these three
     * numbers come with it, and the symptom would be an aiming pose a few degrees off horizontal.</p>
     *
     * <p>The yaws need no correction: vanilla''s rest yaw for an item is zero, so adding it and
     * writing it are the same number.</p>
     */
    private static final float AIM_ARM_PITCH = -66.27042F;
    private static final float AIM_ARM_YAW = -17.18873F;
    private static final float AIM_OFF_ARM_PITCH = -67.94367F;
    private static final float AIM_OFF_ARM_YAW = 34.37747F;

    /**
     * The reload, and it only ever lowers the weapon.
     *
     * <p><b>Positive, because positive is the way down, and that is the whole reason this file''s
     * "every pitch is negative" rule had to be split.</b> The convention at the top is that negative
     * {@code xRot} is the arm coming <em>forward</em>, so an arm the aim has put out at -66 comes
     * back towards the body''s own rest by adding. The negative rule was not wrong -- it was a rule
     * about poses that <em>raise</em>, and every pose in the file was one until this.</p>
     *
     * <p>The off arm comes down less than the weapon does, which is what a person does: the hand
     * that holds the barrel stays with the barrel and the hand that fetches the ball comes in
     * towards the pouch.</p>
     *
     * <p><b>No roll anywhere.</b> The first person reload carries fourteen degrees of it and it
     * would be easy to copy the number across. A roll sign on a shoulder is a guess whose failure
     * is visible -- the shoulder ends up in the wrong place -- and this file has been bitten by
     * exactly that once, which is why {@link #STRIKE_ARM_ROLL} cites the vanilla line it came from.
     * So the pitch does the work until somebody looks at it and can say which way it leans.</p>
     */
    private static final float RELOAD_ARM_PITCH = 44.0F;
    private static final float RELOAD_OFF_ARM_PITCH = 30.0F;
    private static final float RELOAD_OFF_ARM_YAW = 10.0F;

    /**
     * The bayonet''s share of the body, and it exists because of arithmetic.
     *
     * <p><b>Twelve degrees against the strike''s hundred and four.</b> The aim puts the weapon arm at
     * -66 and this file''s strike peaks at -104, so a left click on a shouldered gun added up to
     * -170: past vertical, on the way to pointing backwards. That is the somersault the
     * {@code PlayerModelMixin} javadoc already documents once, and it arrives the moment a weapon
     * is given a resting posture -- so the pose and the strike have to be chosen together.</p>
     *
     * <p>A weapon held on the shoulder does not get the sword''s strike. It gets a poke, which is
     * what its viewmodel track has always been: forward a little, and still pointed where it was
     * aimed.</p>
     */
    private static final float BAYONET_ARM_PITCH = -12.0F;

    /**
     * El culatazo del disparo en tercera persona: los brazos suben de golpe y el torso va atras.
     *
     * <p><b>Negativo es subir el brazo y bajar el torso es negativo.</b> El canal SHOOT del
     * arcabuz ya corre de 1 a 0 en cuatro ticks; la ballesta tiene su propio reloj en el
     * despachador. Los angulos son chicos a proposito: el pedido era una animacion de disparo
     * palpable, no un salto. (o_o)</p>
     */
    private static final float RECOIL_ARM_PITCH = -7.0F;
    private static final float RECOIL_OFF_ARM_PITCH = -5.0F;
    private static final float RECOIL_BODY_PITCH = -2.5F;

    public static BodyPose recoil(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                RECOIL_ARM_PITCH * how, 0.0F, 0.0F,
                RECOIL_OFF_ARM_PITCH * how, 0.0F, 0.0F,
                RECOIL_BODY_PITCH * how, 0.0F);
    }

    /**
     * The off hand on the haft: the second grip of a weapon of two hands.
     *
     * <p><b>Solo el brazo que agarra el astil.</b> El brazo del arma no se toca: su pose la
     * cuentan el wind-up, el golpe y el chop, y esta solo le pone la otra mano encima. Asi el
     * astil no se dibuja dos veces.</p>
     *
     * <p><b>Y es una postura, no un movimiento.</b> No hay canal ni curva: el astil esta ahi
     * siempre que el arma es de dos manos, como la guardia esta ahi siempre que el jugador
     * cubre. Un canal que restinga en uno necesitaria un caso especial en cada track que lo
     * leyera, y "cual es el valor de reposo de este canal" tiene que tener una sola
     * respuesta.</p>
     */
    public static BodyPose onTheHaft() {
        // **Las dos manos al centro del mango, no una adelante.** El pitch es igual en los dos
        // brazos y los yaws cruzan hacia el centro con signo opuesto; asi las manos se juntan
        // delante del pecho como en la referencia del playtest. (o_o)
        return new BodyPose(
                GRIP_ARM_PITCH, -GRIP_ARM_YAW, -GRIP_ARM_ROLL,
                GRIP_ARM_PITCH, GRIP_ARM_YAW, GRIP_ARM_ROLL,
                0.0F, 0.0F);
    }

    /** La segunda mano de un arma al hombro (arcabuz, ballesta, Colimador): solo el brazo libre. (o_o) */
    public static BodyPose supportingHaft() {
        return new BodyPose(
                0.0F, 0.0F, 0.0F,
                HAFT_OFF_ARM_PITCH, HAFT_OFF_ARM_YAW, 0.0F,
                0.0F, 0.0F);
    }

    /** El arma al hombro sigue la mirada entera, como la ballesta de vanilla. (o_o) */
    public static final float AIM_LOOK_WEIGHT = 1.0F;

    /** Cuanto sigue un arma melee: poco, para que la mirada incline sin romper la pose. (o_o) */
    public static final float MELEE_LOOK_WEIGHT = 0.22F;

    /** Cuanto se conserva de un golpe cuando las dos manos ya estan en el centro del mango. (o_o) */
    public static final float GRIP_SWING_SCALE = 0.68F;

    /** Los dos brazos siguen la mirada: positivo es mirar abajo y bajar el brazo. (o_o) */
    public static BodyPose looking(float lookPitch, float weight) {
        return looking(lookPitch, 0.0F, weight);
    }

    /** La mirada entera en pitch y yaw, escalada por el peso del arma. (o_o) */
    public static BodyPose looking(float lookPitch, float lookYaw, float weight) {
        if (Float.isNaN(lookPitch) || Float.isNaN(lookYaw) || Float.isNaN(weight)) {
            return BodyPose.NONE;
        }
        float clampedPitch = Math.max(-80.0F, Math.min(80.0F, lookPitch));
        float wrappedYaw = ((lookYaw % 360.0F) + 540.0F) % 360.0F - 180.0F;
        float amountPitch = clampedPitch * weight;
        float amountYaw = wrappedYaw * weight;
        if (amountPitch == 0.0F && amountYaw == 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                amountPitch, amountYaw, 0.0F,
                amountPitch, amountYaw, 0.0F,
                0.0F, 0.0F);
    }

    /** La postura de la alabarda en tercera persona: el corte la lleva alta y la lanza al frente. (o_o) */
    public static BodyPose halberdStance(String modeId) {
        boolean lance = "lanza".equalsIgnoreCase(modeId) || "lance".equalsIgnoreCase(modeId);
        if (lance) {
            return new BodyPose(
                    0.0F, 6.0F, 2.0F,
                    -10.0F, -18.0F, -4.0F,
                    0.0F, 0.0F);
        }
        return new BodyPose(
                -18.0F, -8.0F, -10.0F,
                -8.0F, 4.0F, 2.0F,
                0.0F, 0.0F);
    }

    /**
     * El hombro del Colimador, un poco mas bajo que el del arcabuz. (o_o)
     *
     * <p><b>Positivo porque en este archivo bajar el brazo es restar angulo.</b> El porte del
     * arcabuz deja los brazos a la altura de la mira; el playtest pidio el mismo agarre "solo
     * que un poco mas bajo", y ocho grados bajan las dos manos sin sacarlas del hombro. (^_^)</p>
     */
    private static final float COLIMADOR_LOWER_PITCH = 8.0F;

    public static BodyPose loweredForColimador() {
        return new BodyPose(
                COLIMADOR_LOWER_PITCH, 0.0F, 0.0F,
                COLIMADOR_LOWER_PITCH, 0.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * El arco en reposo, agarrado con las dos manos. (o_o)
     *
     * <p>Mientras se tensa manda la pose vanilla (BOW_AND_ARROW); en reposo el usuario extranaba
     * verlo sostenido con ambas manos. Se reusa el hombro de la ballesta un poco mas bajo. (^_^)</p>
     */
    public static final float BOW_HOLD = 0.80F;

    public static BodyPose bowHold(float lookPitch, float lookYaw) {
        return aiming(BOW_HOLD, lookPitch, lookYaw);
    }

    /**
     * The body holding a shouldered weapon: both arms out, level, like a charged crossbow.
     *
     * @param howFar 0..1, and the arcabuz passes one -- this is a posture, not a motion
     */
    public static BodyPose aiming(float howFar) {
        return aiming(howFar, 0.0F, 0.0F);
    }

    /**
     * El hombro exacto de la ballesta de vanilla, con la mirada sumada a los dos brazos. (o_o)
     *
     * <p>{@code animateCrossbowHold} escribe {@code -PI/2 + head.xRot + 0.1} en el brazo del arma
     * y {@code -1.5 + head.xRot} en el otro, con {@code -0.3}/{@code 0.6} de yaw y el head.yRot
     * en los dos. Como aca se suma al reposo de un item (-PI/10 = -18), los offsets son los de
     * vanilla menos ese reposo. (o_o)</p>
     */
    public static BodyPose aiming(float howFar, float lookPitch, float lookYaw) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        float pitch = Float.isNaN(lookPitch) ? 0.0F : lookPitch;
        float yaw = Float.isNaN(lookYaw) ? 0.0F : lookYaw;
        return new BodyPose(
                (AIM_ARM_PITCH + pitch) * how, (AIM_ARM_YAW + yaw) * how, 0.0F,
                (AIM_OFF_ARM_PITCH + pitch) * how, (AIM_OFF_ARM_YAW + yaw) * how, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * The body bringing a shouldered weapon down to reload: the muzzle off the sight line, the off
     * hand coming in.
     *
     * <p>Additive on top of {@link #aiming}, which is why these numbers are positive and small --
     * they are a displacement from a pose already out at shoulder height, not an absolute.</p>
     */
    public static BodyPose reloading(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                RELOAD_ARM_PITCH * how, 0.0F, 0.0F,
                RELOAD_OFF_ARM_PITCH * how, RELOAD_OFF_ARM_YAW * how, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * The bayonet''s share of the body: a poke, not a swing.
     *
     * @see #BAYONET_ARM_PITCH
     */
    public static BodyPose bayonet(float howFar) {
        float how = clamp01(howFar);
        if (how <= 0.0F) {
            return BodyPose.NONE;
        }
        return new BodyPose(
                BAYONET_ARM_PITCH * how, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F);
    }

    // **El golpe sonico del Guardian.** El mismo lenguaje de signos que el resto del archivo: el
    // pitch negativo es adelante, y el yaw de la IZQUIERDA es positivo cuando cruza el cuerpo (la
    // leccion del astil y del arcabuz), asi que el de la derecha que cruza es negativo.
    //
    // Los numeros son una primera pasada y estan para el playtest, como los del astil. Lo que no
    // es una adivinanza es la direccion: los punos cruzan hacia el centro y los brazos abiertos
    // salen hacia afuera. (o_o)

    /** Los punos a la altura del pecho, que es un poco por debajo de los hombros. */
    private static final float WARDEN_FIST_PITCH = -88.0F;

    /** Cuanto cruza cada brazo para llegar al pecho: 32 grados hacia adentro. */
    private static final float WARDEN_FIST_ARM_YAW = 32.0F;

    /** Los brazos abiertos del disparo, mas bajos que el pecho y hacia afuera. */
    private static final float WARDEN_OPEN_PITCH = -62.0F;

    /** 52 grados hacia afuera cada brazo, que es lo que separa un puno de un ala. */
    private static final float WARDEN_OPEN_ARM_YAW = 52.0F;

    /** El roll que abre la palma hacia arriba, espejado. */
    private static final float WARDEN_OPEN_ARM_ROLL = 24.0F;

    /** Cuanto de la pose de carga se ve en el primer tick de la carga. */
    private static final float WARDEN_CHARGE_FLOOR = 0.35F;

    /**
     * El golpe sonico, en tercera persona: los punos al pecho mientras carga y los brazos
     * abiertos mientras el haz sale. (^_^)
     *
     * <p><b>Reemplaza y no suma.</b> Las dos poses usan los dos brazos y el torso, asi que sumarlas
     * a la pose del arma (que en los guantes es un puno normal) daria un cuerpo con cuatro
     * intenciones. Es la misma regla que el duelo aplica con {@code withLeftArm}.</p>
     *
     * <p>La apertura es un {@code lerp} y no un corte: el estado cambia de fase en un tick y el
     * brazo tiene que llegar a la pose nueva en unos frames.</p>
     */
    public static BodyPose wardenSonic(com.cortes.combat.state.WardenSonic state) {
        if (state == null || state.isIdle()) {
            return BodyPose.NONE;
        }
        if (state.charging()) {
            return wardenFists(WARDEN_CHARGE_FLOOR
                    + (1.0F - WARDEN_CHARGE_FLOOR) * state.chargeRatio());
        }
        if (state.firing()) {
            float open = clamp01(state.beamRatio() * 4.0F);
            BodyPose wings = new BodyPose(
                    WARDEN_OPEN_PITCH, WARDEN_OPEN_ARM_YAW, WARDEN_OPEN_ARM_ROLL,
                    WARDEN_OPEN_PITCH, -WARDEN_OPEN_ARM_YAW, -WARDEN_OPEN_ARM_ROLL,
                    0.0F, 0.0F);
            return wardenFists(1.0F).lerp(wings, open);
        }
        return BodyPose.NONE;
    }

    /** Los dos punos al centro, escalados por cuanto se aprieta. */
    private static BodyPose wardenFists(float how) {
        float k = clamp01(how);
        return new BodyPose(
                WARDEN_FIST_PITCH * k, -WARDEN_FIST_ARM_YAW * k, 0.0F,
                WARDEN_FIST_PITCH * k, WARDEN_FIST_ARM_YAW * k, 0.0F,
                0.0F, 0.0F);
    }

    // ---------------------------------------------------------------- poses propias (2026-12-16)

    /** El reposo de los punos: los dos brazos un poco al frente en vez de colgando. (o_o) */
    public static BodyPose fistsRest() {
        return new BodyPose(
                -26.0F, -6.0F, 0.0F,
                -26.0F, 6.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * La lanza de la alabarda: la mano del arma apunta al frente y la otra sostiene el asta. (o_o)
     *
     * <p><b>El yaw bajo a proposito.</b> El brazo derecho sale casi paralelo al frente del cuerpo
     * (yaw -4 en vez de -12, roll 0): asi la punta del arma apunta al frente y no se abre hacia un
     * costado. El tridente ya no comparte esta pose: va en una sola mano (ver
     * {@link #tridentHold()}). (^_^)</p>
     */
    public static BodyPose pikeStance() {
        return new BodyPose(
                -72.0F, -4.0F, 0.0F,
                -54.0F, 20.0F, 0.0F,
                0.0F, 0.0F);
    }

    /** Ticks que dura el envion del tridente al soltarlo. (o_o) */
    public static final int TRIDENT_THROW_TICKS = 5;

    /**
     * El tridente en reposo: <b>casi la posicion sin arma</b>. (o_o)
     *
     * <p>El modelo arranca el brazo del arma en el reposo de item (-18) y el libre tambien cuando
     * hay algo en la main; -8 en los dos deja los brazos en -26, igual que {@link #fistsRest()}.
     * El brazo se estira recien al estocar: ver {@link #tridentSwing}. (o_o)</p>
     */
    public static BodyPose tridentHold() {
        return new BodyPose(
                -8.0F, -4.0F, 0.0F,
                -8.0F, 4.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * El tridente por encima de la cabeza mientras se carga el tiro (boton derecho). (o_o)
     *
     * <p>Es la pose de vanilla ({@code THROW_SPEAR}: {@code xRot = base*0.5 - PI}, el brazo por
     * encima de la cabeza) con el brazo <b>ligeramente mas atras</b>: como el modelo arranca el
     * brazo del arma en -18, el offset queda en -176 (total -194, unos 14 grados detras de la
     * vertical). La mano libre queda como en vanilla. (o_o)</p>
     */
    public static BodyPose tridentAim(float lookPitch, float lookYaw) {
        return new BodyPose(
                -176.0F + lookPitch * 0.25F, lookYaw * 0.25F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F);
    }

    /**
     * El envion del tridente al soltarlo: el brazo baja de arriba de la cabeza al frente. (o_o)
     *
     * @param howFar 0 al soltar (misma pose que {@link #tridentAim}), 1 al final del recorrido
     */
    public static BodyPose tridentThrow(float howFar) {
        return lerpPose(tridentAim(0.0F, 0.0F), new BodyPose(
                -58.0F, -4.0F, 0.0F,
                -8.0F, 4.0F, 0.0F,
                8.0F, -3.0F), howFar);
    }

    /** howFar del envion para los ticks que le quedan (1..TRIDENT_THROW_TICKS). (o_o) */
    public static float tridentThrowProgress(int ticksLeft) {
        if (ticksLeft <= 0) {
            return 1.0F;
        }
        return (TRIDENT_THROW_TICKS - ticksLeft + 1) / (float) TRIDENT_THROW_TICKS;
    }

    /**
     * La estocada del tridente: una mano, del reposo al brazo estirado al frente. (o_o)
     *
     * <p>Amague con el brazo casi caido (el reposo) y al golpear sale extendido horizontal al
     * frente con el cuerpo acompasando. (o_o)</p>
     */
    public static BodyPose tridentSwing(float windup, float strike) {
        BodyPose cocked = new BodyPose(
                16.0F, 8.0F, 4.0F,
                -4.0F, 0.0F, 0.0F,
                -5.0F, 5.0F);
        BodyPose extended = new BodyPose(
                -72.0F, -4.0F, 0.0F,
                -8.0F, 10.0F, 0.0F,
                12.0F, -5.0F);
        return bodySwing(cocked, extended, windup, strike);
    }

    private static BodyPose lerpPose(BodyPose a, BodyPose b, float amount) {
        float k = clamp01(amount);
        if (k <= 0.0F) {
            return a;
        }
        if (k >= 1.0F) {
            return b;
        }
        return a.lerp(b, k);
    }

    private static BodyPose weighted(BodyPose pose, float amount) {
        float k = clamp01(amount);
        return k <= 0.0F ? BodyPose.NONE : pose.times(k);
    }

    /** Un golpe de cuerpo: la carga rapida y el tajo con inercia sobre dos poses base. (o_o) */
    private static BodyPose bodySwing(BodyPose cocked, BodyPose extended,
                                      float windup, float strike) {
        float w = clamp01(windup);
        float s = clamp01(strike);
        if (w <= 0.0F && s <= 0.0F) {
            return BodyPose.NONE;
        }
        return weighted(cocked, w).plus(weighted(extended, s));
    }

    /** Ganchos al frente: alternan la mano por la paridad del seed y cruzan en arco. (o_o) */
    public static BodyPose fistsSwing(int seed, float windup, float strike) {
        boolean left = (seed & 1) != 0;
        BodyPose cocked;
        BodyPose extended;
        if (left) {
            cocked = new BodyPose(
                    -4.0F, -4.0F, 0.0F,
                    10.0F, -36.0F, -10.0F,
                    0.0F, -8.0F);
            extended = new BodyPose(
                    -10.0F, -6.0F, 0.0F,
                    -58.0F, 44.0F, 22.0F,
                    6.0F, 12.0F);
        } else {
            cocked = new BodyPose(
                    10.0F, 36.0F, 10.0F,
                    -4.0F, 4.0F, 0.0F,
                    0.0F, 8.0F);
            extended = new BodyPose(
                    -58.0F, -44.0F, -22.0F,
                    -10.0F, 6.0F, 0.0F,
                    6.0F, -12.0F);
        }
        return bodySwing(cocked, extended, windup, strike);
    }

    /** El cuchillo: puñalada o tajo al frente segun la variante, siempre desde atras. (o_o) */
    public static BodyPose daggerSwing(int variant, float windup, float strike) {
        BodyPose cocked;
        BodyPose extended;
        switch (Math.floorMod(variant, 3)) {
            case 1 -> {
                cocked = new BodyPose(
                        -55.0F, 34.0F, 12.0F,
                        -10.0F, 6.0F, 0.0F,
                        0.0F, 10.0F);
                extended = new BodyPose(
                        -80.0F, -32.0F, -28.0F,
                        -16.0F, -8.0F, 0.0F,
                        4.0F, -10.0F);
            }
            case 2 -> {
                cocked = new BodyPose(
                        8.0F, -10.0F, -6.0F,
                        -6.0F, 4.0F, 0.0F,
                        0.0F, -4.0F);
                extended = new BodyPose(
                        -68.0F, 8.0F, 8.0F,
                        -10.0F, -4.0F, 0.0F,
                        6.0F, 6.0F);
            }
            default -> {
                cocked = new BodyPose(
                        10.0F, 14.0F, 6.0F,
                        -8.0F, -4.0F, 0.0F,
                        0.0F, 6.0F);
                extended = new BodyPose(
                        -74.0F, -4.0F, -4.0F,
                        -12.0F, 4.0F, 0.0F,
                        5.0F, -6.0F);
            }
        }
        return bodySwing(cocked, extended, windup, strike);
    }

    /** La estocada del tridente y de la lanza: el arma sale al frente y el cuerpo acompana. (o_o) */
    public static BodyPose pikeSwing(float windup, float strike) {
        BodyPose cocked = new BodyPose(
                24.0F, 8.0F, 4.0F,
                12.0F, 8.0F, 2.0F,
                -5.0F, 4.0F);
        BodyPose extended = new BodyPose(
                -10.0F, -2.0F, 0.0F,
                -14.0F, -6.0F, 0.0F,
                12.0F, -4.0F);
        return bodySwing(cocked, extended, windup, strike);
    }

    /** El tajo grande de la alabarda en corte: las dos manos suben y bajan al frente. (o_o) */
    public static BodyPose halberdCutSwing(float windup, float strike) {
        BodyPose cocked = new BodyPose(
                -66.0F, 16.0F, 10.0F,
                -54.0F, -14.0F, -8.0F,
                -4.0F, 10.0F);
        BodyPose extended = new BodyPose(
                36.0F, -30.0F, -22.0F,
                24.0F, 22.0F, 14.0F,
                8.0F, -14.0F);
        return bodySwing(cocked, extended, windup, strike);
    }

    /**
     * La guadana: el amague sube la hoz por encima y bien atras de un lado, y el tajo cae
     * cruzando al lado contrario con todo el torso. (o_o)
     *
     * <p>El lado lo alterna la paridad del seed. Las dos manos van al mango (el pitch y el yaw
     * del brazo libre acompanan al del arma, un poco menos) y el cuerpo se echa atras en el
     * amague y cae hacia adelante en el tajo; el arma, dibujada en {@code HoeHold}, acompasa el
     * barrido con la misma yaw. El resultado es un arco de mas de noventa grados de una cabeza a
     * la otra, en vez del barrido plano que tenia antes. (o_o)</p>
     */
    public static BodyPose hoeSwing(int seed, float windup, float strike) {
        float dir = (seed & 1) == 0 ? 1.0F : -1.0F;
        BodyPose cocked = new BodyPose(
                -102.0F, dir * 58.0F, dir * 20.0F,
                -84.0F, dir * 50.0F, dir * 16.0F,
                -10.0F, dir * 36.0F);
        BodyPose extended = new BodyPose(
                -22.0F, -dir * 74.0F, -dir * 34.0F,
                -38.0F, -dir * 64.0F, -dir * 28.0F,
                16.0F, -dir * 42.0F);
        return bodySwing(cocked, extended, windup, strike);
    }

    /** El golpe generico con CHOP: sube el arma con la carga rapida y cae al frente. (o_o) */
    public static BodyPose genericChopSwing(int variant, float windup, float strike) {
        BodyPose cocked;
        BodyPose extended;
        switch (Math.floorMod(variant, 3)) {
            case 0 -> {
                cocked = new BodyPose(
                        -122.0F, 22.0F, -26.0F,
                        -54.0F, -8.0F, 0.0F,
                        0.0F, 4.0F);
                extended = new BodyPose(
                        -38.0F, 24.0F, -18.0F,
                        -12.0F, -4.0F, 0.0F,
                        4.0F, 8.0F);
            }
            case 2 -> {
                cocked = new BodyPose(
                        -136.0F, 4.0F, -8.0F,
                        -56.0F, 0.0F, 0.0F,
                        0.0F, 0.0F);
                extended = new BodyPose(
                        -44.0F, -2.0F, -8.0F,
                        -18.0F, 0.0F, 0.0F,
                        6.0F, 0.0F);
            }
            default -> {
                cocked = new BodyPose(
                        -130.0F, -10.0F, -40.0F,
                        -48.0F, 6.0F, 0.0F,
                        0.0F, -4.0F);
                extended = new BodyPose(
                        -34.0F, 18.0F, -14.0F,
                        -14.0F, -2.0F, 0.0F,
                        4.0F, 6.0F);
            }
        }
        return bodySwing(cocked, extended, windup, strike);
    }

    /** El golpe generico con STRIKE: carga atras y empuja al frente con el torso. (o_o) */
    public static BodyPose genericStrikeSwing(int variant, float windup, float strike) {
        BodyPose cocked;
        BodyPose extended;
        switch (Math.floorMod(variant, 3)) {
            case 0 -> {
                cocked = new BodyPose(
                        -94.0F, 22.0F, 10.0F,
                        -40.0F, -8.0F, 0.0F,
                        0.0F, 8.0F);
                extended = new BodyPose(
                        -72.0F, -18.0F, -14.0F,
                        -26.0F, 10.0F, 0.0F,
                        5.0F, -8.0F);
            }
            case 2 -> {
                cocked = new BodyPose(
                        -108.0F, 4.0F, 0.0F,
                        -50.0F, 0.0F, 0.0F,
                        0.0F, 0.0F);
                extended = new BodyPose(
                        -76.0F, 0.0F, -4.0F,
                        -28.0F, 0.0F, 0.0F,
                        7.0F, 0.0F);
            }
            default -> {
                cocked = new BodyPose(
                        -100.0F, 14.0F, 6.0F,
                        -45.0F, -6.0F, 0.0F,
                        0.0F, 4.0F);
                extended = new BodyPose(
                        -70.0F, -8.0F, -8.0F,
                        -24.0F, 4.0F, 0.0F,
                        6.0F, -4.0F);
            }
        }
        return bodySwing(cocked, extended, windup, strike);
    }
}