package com.cortes.combat.thirdperson;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The duel in third person: the left arm carries the off hand's weapon, mirrored.
 *
 * <p><b>Por que esto es un test y no una mirada.</b> La regla del espejo en el cuerpo tiene
 * dos partes, y la segunda es la que se olvida: el pitch se queda (adelante es adelante en las
 * dos manos) y el yaw y el roll cambian de signo (son los que cruzan el cuerpo). Y la
 * combinacion con la pose de la main es una <b>reemplazo</b>, no una suma: la contribucion de
 * "el otro brazo" de la main (unos -52 grados de un brazo que no esta haciendo nada) mas la
 * del duelo daria -156, mas alla de la vertical, que es el somersault que este proyecto ya
 * lanzo una vez.</p>
 */
class BodyPoseDuelTest {

    /** A pose with a number in every field, so a mirror that forgets one is visible. */
    private static BodyPose everyFieldItsOwnNumber() {
        return new BodyPose(-104.0F, 12.0F, -14.0F, -52.0F, 7.0F, -3.0F, 4.0F, 5.0F);
    }

    @Test
    @DisplayName("the weapon arm moves to the other arm, mirrored")
    void theWeaponArmMovesToTheOtherArm() {
        BodyPose moved = everyFieldItsOwnNumber().weaponArmOnTheLeftArm();

        assertEquals(-104.0F, moved.leftArmPitch(), 0.0F,
                "el pitch se queda: adelante es adelante en las dos manos");
        assertEquals(-12.0F, moved.leftArmYaw(), 0.0F,
                "el yaw cambia de signo: un corte que va hacia la derecha con la derecha va "
                        + "hacia la izquierda con la izquierda");
        assertEquals(14.0F, moved.leftArmRoll(), 0.0F,
                "y el roll tambien: es el otro grado que cruza el cuerpo");
        assertEquals(0.0F, moved.rightArmPitch(), 0.0F,
                "el brazo derecho no lo dibuja la offhand: es el de la main");
        assertEquals(0.0F, moved.rightArmYaw(), 0.0F);
        assertEquals(0.0F, moved.rightArmRoll(), 0.0F);
        assertEquals(0.0F, moved.bodyYaw(), 0.0F,
                "y el torso no gira con la offhand: en un duelo no hay guardia, ni lunge, ni "
                        + "barrido, que son las tres cosas que hacen girar el torso");
    }

    @Test
    @DisplayName("the left arm is replaced, not added to")
    void theLeftArmIsReplacedNotAdded() {
        // The main's pose: the weapon arm doing the swing, and the off arm's small nudge.
        BodyPose main = new BodyPose(-104.0F, 0.0F, -14.0F, -52.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        // The off hand's pose, computed as if it were the weapon arm.
        BodyPose offhand = new BodyPose(-104.0F, 0.0F, -14.0F, -52.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        BodyPose both = main.withLeftArm(offhand.weaponArmOnTheLeftArm());

        assertEquals(-104.0F, both.leftArmPitch(), 0.0F,
                "el brazo izquierdo es del arma de la izquierda: -104, no -52 + -104 = -156, que "
                        + "esta mas alla de la vertical");
        assertEquals(-104.0F, both.rightArmPitch(), 0.0F,
                "y el derecho sigue siendo de la main");
        assertEquals(-14.0F, both.rightArmRoll(), 0.0F,
                "con su roll, que es el de la main");
    }

    @Test
    @DisplayName("replacing the left arm leaves the rest of the pose alone")
    void replacingTheLeftArmLeavesTheRestAlone() {
        BodyPose main = everyFieldItsOwnNumber();
        BodyPose other = new BodyPose(0.0F, 0.0F, 0.0F, -30.0F, 1.0F, 2.0F, 0.0F, 0.0F);

        BodyPose both = main.withLeftArm(other);

        assertEquals(main.rightArmPitch(), both.rightArmPitch(), 0.0F);
        assertEquals(main.rightArmYaw(), both.rightArmYaw(), 0.0F);
        assertEquals(main.rightArmRoll(), both.rightArmRoll(), 0.0F);
        assertEquals(main.bodyPitch(), both.bodyPitch(), 0.0F);
        assertEquals(main.bodyYaw(), both.bodyYaw(), 0.0F,
                "el torso lo cuenta la pose de la main");
        assertEquals(-30.0F, both.leftArmPitch(), 0.0F);
    }
}
