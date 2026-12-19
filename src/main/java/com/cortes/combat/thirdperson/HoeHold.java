package com.cortes.combat.thirdperson;

/**
 * El agarre y la orientacion de la azada en tercera persona. (o_o)
 *
 * <h2>Que resuelve</h2>
 *
 * <p>En reposo la azada va <b>erguida</b> (hoja arriba) agarrada <b>por la mitad del mango</b>;
 * al golpear se acuesta <b>hacia al frente</b> (como una tajada de hoz) agarrada <b>de la parte
 * inferior</b> y barre de un lado al otro siguiendo la mocion del brazo y del torso. (o_o)</p>
 *
 * <h2>Los signos, que no son los de la pantalla</h2>
 *
 * <p><b>En el marco del modelo +Y es ABAJO</b> (el renderer de entidades dibuja con
 * {@code scale(-1,-1,1)}), asi que el sprite —cuyo mango esta dibujado en diagonal de la esquina
 * de abajo a la izquierda a la de arriba a la derecha— se endereza con un giro de Z de 225
 * grados (45 + 180): el mango sube, la hoja queda arriba y el arma se lee erguida. Para acostarla
 * hacia al frente (-Z) se inclina en X +90: el mango pasa de apuntar arriba a apuntar al frente,
 * con la hoja plana hacia un costado. (o_o)</p>
 *
 * <p>Puro: los numeros se pueden testear sin Minecraft. (^_^)</p>
 */
public final class HoeHold {

    /** El sprite se dibuja a escala 1: un bloque. (o_o) */
    public static final float SCALE = 1.0F;

    /** El agarre al atacar: cerca del regaton (pixel 2 desde la esquina del PNG). (o_o) */
    public static final float GRIP_ATTACK_LOCAL = -0.5F + 2.0F / 16.0F;

    /** El agarre en reposo: por la mitad del mango (pixel 5 desde la esquina). (o_o) */
    public static final float GRIP_REST_LOCAL = -0.5F + 5.0F / 16.0F;

    /** El giro en Z que endereza el mango y le da vuelta al sprite: 45 + 180. (o_o) */
    public static final float UPRIGHT_Z = 225.0F;

    private HoeHold() {
    }

    /** Cuanto del tajo esta dibujado: 0 en reposo, 1 en el tajo (windup + strike, tope 1). (o_o) */
    public static float slashAmount(float windup, float strike) {
        float w = clamp01(windup);
        float s = clamp01(strike);
        return Math.min(1.0F, w + s);
    }

    /**
     * El giro del arma alrededor del eje vertical acompasando el barrido: el cambio de yaw del
     * brazo mas el del torso, por el avance del tajo. Mismo signo que la pose, asi que si el
     * amague esta de un lado el tajo sale hacia el contrario. (o_o)
     */
    public static float sweepDegrees(float armYaw, float restYaw, float bodyYaw, float amount) {
        return ((armYaw - restYaw) + bodyYaw) * clamp01(amount);
    }

    /** La inclinacion en X: 0 erguida, +90 acostada hacia al frente (-Z). (o_o) */
    public static float tiltX(float amount) {
        return 90.0F * clamp01(amount);
    }

    /** Distancia del agarre al centro del sprite: del mango medio (reposo) al regaton (ataque). (o_o) */
    public static float gripReach(float amount) {
        float k = clamp01(amount);
        float local = GRIP_REST_LOCAL + (GRIP_ATTACK_LOCAL - GRIP_REST_LOCAL) * k;
        return -local * (float) Math.sqrt(2.0);
    }

    /** Corrimiento en Y para que el agarre caiga en la mano: -R * cos(90 * amount). (o_o) */
    public static float shiftY(float amount) {
        double a = Math.toRadians(90.0 * clamp01(amount));
        return -gripReach(amount) * (float) Math.cos(a);
    }

    /** Corrimiento en Z (adelante) para que el agarre caiga en la mano: -R * sin(90 * amount). (o_o) */
    public static float shiftZ(float amount) {
        double a = Math.toRadians(90.0 * clamp01(amount));
        return -gripReach(amount) * (float) Math.sin(a);
    }

    private static float clamp01(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
