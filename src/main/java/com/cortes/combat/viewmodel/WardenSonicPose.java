package com.cortes.combat.viewmodel;

import com.cortes.combat.state.WardenSonic;

/**
 * La pose de primera persona del golpe sonico: los punos contra el pecho, y despues los brazos
 * abiertos. (^_^)
 *
 * <p><b>Los numeros son de PRIMERA PASADA y estan para el playtest.</b> El marco donde se aplican
 * es el del item: {@code applyItemArmTransform} deja el origen en {@code (sign*0.56, -0.52,
 * -0.72)}, o sea a la derecha del centro, por debajo de la linea de la vista y adelante. Llevar la
 * mano al pecho es, en ese marco, moverse hacia el centro (X negativa en la derecha), un poco
 * arriba y bastante atras; abrir los brazos es lo contrario. Los signos son los que
 * {@link Offset#mirrored()} ya usa para la izquierda, asi que una sola tabla cubre las dos
 * manos.</p>
 *
 * <p><b>El estado manda y la pose no adivina.</b> La carga se escala con la fraccion cargada para
 * que el cuerpo diga cuanto falta; el haz se abre en el primer cuarto del disparo y se queda
 * abierto, porque el ataque sale del pecho y las manos ya no lo estan tocando.</p>
 *
 * <p>Puro a proposito: sin {@code PoseStack}, sin {@code Minecraft}. (o_o)</p>
 */
public final class WardenSonicPose {

    /**
     * Los punos juntos contra el pecho, para la mano DERECHA.
     *
     * <p>La mano se va al centro, sube y se acerca al cuerpo; el giro cierra los nudillos hacia
     * adentro. La izquierda es {@link Offset#mirrored()}, que niega X, yaw y roll.</p>
     */
    private static final Offset CHARGE = new Offset(-0.48, 0.20, 0.30, -15.0, 25.0, -20.0);

    /** Los brazos abiertos del disparo, para la mano DERECHA. */
    private static final Offset BEAM = new Offset(0.20, 0.05, 0.05, 0.0, -30.0, 30.0);

    /** Cuanto del camino a la pose de carga se recorre al primer tick. */
    private static final float CHARGE_FLOOR = 0.35F;

    /** Fraccion del haz en la que los brazos terminan de abrirse. */
    private static final float OPENING = 4.0F;

    private WardenSonicPose() {
    }

    /**
     * La pose de la mano para este estado, o {@link Offset#ZERO} si no hay nada que hacer.
     *
     * @param leftHand whether the hand being drawn is the player's LEFT one, which is the mirror
     */
    public static Offset firstPerson(WardenSonic state, boolean leftHand) {
        if (state == null) {
            return Offset.ZERO;
        }
        Offset right;
        if (state.charging()) {
            right = CHARGE.times(CHARGE_FLOOR + (1.0F - CHARGE_FLOOR) * state.chargeRatio());
        } else if (state.firing()) {
            right = CHARGE.lerp(BEAM, Math.min(1.0F, state.beamRatio() * OPENING));
        } else {
            return Offset.ZERO;
        }
        return leftHand ? right.mirrored() : right;
    }
}
