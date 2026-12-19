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

    /**
     * El agarre por la MITAD del cuerpo, en pixeles del modelo: el palo va de y=2 a y=27 y su
     * centro cae en 14,5. Es el agarre del reposo y el de cargar el tiro. (o_o)
     */
    public static final float TRIDENT_GRIP_CENTER = 14.5F;

    /**
     * El agarre por la parte INFERIOR del cuerpo, cerca del regaton (y=27): la mano atras y la
     * pica entera hacia adelante, que es lo que pide la estocada. (o_o)
     */
    public static final float TRIDENT_GRIP_LOWER = 25.0F;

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

    /**
     * El agarre del tridente segun el estado: por la mitad en reposo y al cargar el tiro, por la
     * parte inferior al atacar. (o_o)
     */
    public static float tridentGrip(boolean usingSpear, boolean attacking) {
        return usingSpear || !attacking ? TRIDENT_GRIP_CENTER : TRIDENT_GRIP_LOWER;
    }

    /**
     * El corrimiento en X tras el giro a la mirada: el {@code ItemRenderer} centra el modelo en
     * -0.5 y se cancela con 0.5. (o_o)
     */
    public static float tridentShiftX(float scale) {
        return 0.5F * scale;
    }

    /** El corrimiento en Y: el renderer baja el modelo 0.5 y el giro en X lo lleva a +Y. (o_o) */
    public static float tridentShiftY(float scale) {
        return 0.5F * scale;
    }

    /**
     * El corrimiento en Z (adelante) para que el punto de agarre, a {@code gripPixels} del modelo,
     * caiga en la mano. (o_o)
     */
    public static float tridentShiftZ(float scale, float gripPixels) {
        return -(0.5F + gripPixels / 16.0F) * scale;
    }

    /** La Y del sprite de la alabarda para que el mango caiga en la mano. (o_o) */
    public static float halberdY(float scale) {
        return HAND_Y - HALBERD_GRIP_LOCAL_Y * scale;
    }
}
