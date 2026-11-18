package com.cortes.combat.thirdperson;

import com.cortes.combat.core.weapon.WeaponProfile;

/**
 * One limb, in degrees, as the player model wants it.
 *
 * <p><b>Zero is vanilla's pose, and every number here is an offset from it.</b> That is the whole
 * design and it is the reason the record is this small: {@code HumanoidModel#setupAnim} has
 * already written the walk cycle, the head look and the attack swing by the time we get to add to
 * it, so anything we set is added on top and zero has to mean "do not touch". A field whose
 * resting value was something else would need a special case every time the pose was read.</p>
 *
 * <p>Degrees and not a {@code Quaternionf} because the model takes degrees, and building a
 * quaternion per limb per frame to hand back three floats would be three allocations a frame for
 * nothing.</p>
 *
 * <p>Pure: no Minecraft, no blaze3d, no joml.</p>
 */
public record BodyPose(float rightArmPitch, float rightArmYaw, float rightArmRoll,
                       float leftArmPitch, float leftArmYaw, float leftArmRoll,
                       float bodyPitch, float bodyYaw) {

    /** The model exactly as vanilla drew it. What every pose starts from and most frames are. */
    public static final BodyPose NONE = new BodyPose(0, 0, 0, 0, 0, 0, 0, 0);

    /**
     * Whether this pose asks for nothing.
     *
     * <p><b>Written out rather than {@code equals(NONE)}, because of negative zero.</b> A record's
     * generated {@code equals} compares floats with {@code Float.compare}, and
     * {@code Float.compare(-0.0f, 0.0f)} is <em>not</em> zero. So {@code lunge(1.0).times(0.0f)} is
     * a pose that asks for nothing at all and did not compare equal to the pose that asks for
     * nothing at all, and the mixin would have written eight negative zeros into a model instead of
     * returning early.</p>
     *
     * <p>The {@code ==} here treats {@code -0.0f == 0.0f} as true, which is the answer this
     * question wants: the mixin only needs to know whether there is anything to add.</p>
     */
/**
 * Halfway to another pose.
 *
 * <p><b>This is the whole reason the pose is a record and not written straight into the model.</b>
 * The state advances on the tick and the screen draws sixty times a second, so the frame in
 * between has to be interpolated -- exactly as the viewmodel's {@code ViewModelInput} already is.
 * Without it the torso moves at twenty hertz while everything else moves at sixty, and a swing
 * reads as a flipbook.</p>
 *
 * <p>The first version of the third-person code ticked the pose and the mixin read the same
 * static value every frame. The playtest called it "no interpolation, it goes in raw frames",
 * which is what a twenty hertz animation inside a sixty frames a second renderer looks like.</p>
 */
public BodyPose lerp(BodyPose other, float t) {
    if (other == null || other == this) {
        return this;
    }
    if (Float.isNaN(t)) {
        return this;
    }
    float k = Math.max(0.0F, Math.min(1.0F, t));
    return new BodyPose(
            rightArmPitch + (other.rightArmPitch - rightArmPitch) * k,
            rightArmYaw + (other.rightArmYaw - rightArmYaw) * k,
            rightArmRoll + (other.rightArmRoll - rightArmRoll) * k,
            leftArmPitch + (other.leftArmPitch - leftArmPitch) * k,
            leftArmYaw + (other.leftArmYaw - leftArmYaw) * k,
            leftArmRoll + (other.leftArmRoll - leftArmRoll) * k,
            bodyPitch + (other.bodyPitch - bodyPitch) * k,
            bodyYaw + (other.bodyYaw - bodyYaw) * k);
    }

    public boolean isZero() {
        return rightArmPitch == 0.0F && rightArmYaw == 0.0F && rightArmRoll == 0.0F
                && leftArmPitch == 0.0F && leftArmYaw == 0.0F && leftArmRoll == 0.0F
                && bodyPitch == 0.0F && bodyYaw == 0.0F;
    }

    /** Summed, for a pose made of several pieces. */
    public BodyPose plus(BodyPose other) {
        return new BodyPose(
                rightArmPitch + other.rightArmPitch,
                rightArmYaw + other.rightArmYaw,
                rightArmRoll + other.rightArmRoll,
                leftArmPitch + other.leftArmPitch,
                leftArmYaw + other.leftArmYaw,
                leftArmRoll + other.leftArmRoll,
                bodyPitch + other.bodyPitch,
                bodyYaw + other.bodyYaw);
    }

    public BodyPose times(float factor) {
        return new BodyPose(
                rightArmPitch * factor, rightArmYaw * factor, rightArmRoll * factor,
                leftArmPitch * factor, leftArmYaw * factor, leftArmRoll * factor,
                bodyPitch * factor, bodyYaw * factor);
    }

    /**
     * The same pose, with the weapon arm on the <b>other</b> arm and mirrored.
     *
     * <p><b>La izquierda es el espejo de la derecha.</b> El pitch se queda (adelante es
     * adelante en las dos manos) y el yaw y el roll cambian de signo, porque son los que
     * cruzan el cuerpo: un corte que va hacia la derecha con la derecha va hacia la
     * izquierda con la izquierda.</p>
     *
     * <p><b>Y el torso no gira.</b> El yaw del cuerpo se pone en cero a proposito: la pose
     * de la offhand no tiene guardia (en un duelo la guardia esta fuera), ni lunge ni
     * barrido (los tres son de la main), asi que su torso nunca tiene nada que decir. El
     * torso lo cuenta la pose de la main.</p>
     */
    public BodyPose weaponArmOnTheLeftArm() {
        return new BodyPose(
                0.0F, 0.0F, 0.0F,
                rightArmPitch, -rightArmYaw, -rightArmRoll,
                0.0F, 0.0F);
    }

    /**
     * The same pose with the left arm's numbers replaced by another's.
     *
     * <p><b>Reemplazar y no sumar, y esa es la razon de que exista.</b> La pose de la main
     * escribe en el brazo izquierdo su contribucion de "el otro brazo" (el wind-up de dos
     * manos, la guardia, el punteria del arcabuz): unos -52 grados que son los de un brazo
     * que <b>no</b> esta haciendo nada. En un duelo ese brazo tiene un arma y esta
     * haciendo su propia cosa, y las dos contribuciones sumarian -156: mas alla de la
     * vertical, que es el somersault que este proyecto ya lanzo una vez.</p>
     *
     * <p>Un brazo es del arma que tiene en la mano, y de ahi el nombre del metodo.</p>
     */
    public BodyPose withLeftArm(BodyPose other) {
        return new BodyPose(
                rightArmPitch, rightArmYaw, rightArmRoll,
                other.leftArmPitch, other.leftArmYaw, other.leftArmRoll,
                bodyPitch, bodyYaw);
    }
}