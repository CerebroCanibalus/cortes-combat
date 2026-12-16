package com.cortes.combat.thirdperson;

/**
 * Donde se agarra la pica en el marco del brazo, en tercera persona. (o_o)
 *
 * <p><b>El problema que resuelve: el modelo de un item no tiene el origen en la mano.</b> El
 * tridente es un modelo 3D con su propio renderer que lo deja a {@code -0.5} en los tres ejes y
 * lo da vuelta en Y/Z; la alabarda es un sprite generado centrado en {@code (0,0,0)} y con el
 * mango cerca de {@code y = -9/32}. Si se dibuja con el contexto {@code NONE} en la mano sin
 * compensar, queda flotando, chiquito o con el mango fuera del puno. (o_o)</p>
 *
 * <p>Los numeros de aca son los desplazamientos que se suman en el marco del brazo (origen en el
 * hombro, {@code +Y} hacia la mano) para que el punto de agarre caiga en {@code HAND_Y} y el
 * arma mire hacia adelante. Puro, para poder testearlo sin Minecraft. (^_^)</p>
 */
public final class PikeHold {

    /** El tramo de la mano en el brazo: mismo numero que usa el guantelete. (o_o) */
    public static final float HAND_Y = 9.0F / 16.0F;

    /** El centro de la caja del brazo respecto del pivote: -1 px derecha, +1 px izquierda. (o_o) */
    public static final float ARM_CENTER_X = 1.0F / 16.0F;

    /** El tridente se dibuja a escala 1, su tamano vanilla. (o_o) */
    public static final float TRIDENT_SCALE = 1.0F;

    /** Coordenada Y cruda (en bloques) del palo donde agarra la mano: 19 px de 16 por bloque. (o_o) */
    public static final float TRIDENT_GRIP_BLOCK = 19.0F / 16.0F;

    /** La alabarda es un sprite de 32 px que el modelo generado estira a 1 bloque. (o_o) */
    public static final float HALBERD_SCALE = 2.0F;

    /** El mango del sprite, ya centrado (fila 25 de 32 desde arriba). (o_o) */
    public static final float HALBERD_GRIP_LOCAL_Y = -9.0F / 32.0F;

    private PikeHold() {
    }

    /** El centro lateral del brazo que se dibuja. (o_o) */
    public static float armCenterX(boolean leftHand) {
        return leftHand ? ARM_CENTER_X : -ARM_CENTER_X;
    }

    /** El tridente su propio renderer lo centra en -0.5: se compensa en X tras el giro. (o_o) */
    public static float tridentX(boolean leftHand, float scale) {
        return armCenterX(leftHand) + 0.5F * scale;
    }

    /** La Y del tridente para que el punto de agarre caiga en la mano. (o_o) */
    public static float tridentY(float scale) {
        return HAND_Y + (TRIDENT_GRIP_BLOCK + 0.5F) * scale;
    }

    /** La Z del tridente para cancelar su -0.5 despues del giro de 90 grados. (o_o) */
    public static float tridentZ(float scale) {
        return -0.5F * scale;
    }

    /** La Y del sprite de la alabarda para que el mango caiga en la mano. (o_o) */
    public static float halberdY(float scale) {
        return HAND_Y - HALBERD_GRIP_LOCAL_Y * scale;
    }
}
