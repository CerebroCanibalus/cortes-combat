package com.cortes.combat.ranged;

/**
 * Que arma a distancia esta apuntando el jugador, y si eso apaga la mira.
 *
 * <p><b>Puro, y por una razon concreta.</b> La decision de apagar la crosshair es una tabla de
 * tres hechos del cliente (¿esta tensando el arco? ¿tiene la ballesta cargada? ¿esta el arcabuz
 * listo?) y el resultado no depende de nada de Minecraft. Aca viven la tabla y la respuesta; la
 * lectura de los tres hechos vive en {@code client.RangedAim}, que si toca el juego. Asi el
 * orden de prioridad y el toggle se testean sin abrir el cliente. (o_o)</p>
 *
 * <h2>Por que apagarla</h2>
 *
 * <p>Con la linea del preview en pantalla, la crosshair es un segundo marcador del mismo tiro:
 * uno dice "apuntas aca" con una cruz de dos pixeles encima del centro y el otro dice "el tiro
 * cae alla". El dueno pidio quedarse con uno solo mientras se apunta, y la razon es la camara:
 * el centro de la pantalla es justo donde el jugador mira. (⌒‿⌒)</p>
 */
public final class RangedState {

    /** Que arma a distancia esta en estado de apuntar. */
    public enum Kind {
        /** Nada: la mira se queda. */
        NONE,
        /** Un arco tensandose. */
        BOW,
        /** Una ballesta cargada en la mano. */
        CROSSBOW,
        /** Un arcabuz con la recamara lista (o la mecha encendida). */
        GUN
    }

    private RangedState() {
    }

    /**
     * El estado a partir de los tres hechos.
     *
     * <p><b>El orden es de prioridad, no de llegada.</b> Si dos son ciertos a la vez el arma mas
     * "comprometida" gana -- el arma de fuego sobre la ballesta y la ballesta sobre el arco -- y
     * ese orden solo importa para el diagnostico: los tres apagan la mira. (o_o)</p>
     */
    public static Kind classify(boolean drawingBow, boolean chargedCrossbow, boolean loadedGun) {
        if (loadedGun) {
            return Kind.GUN;
        }
        if (chargedCrossbow) {
            return Kind.CROSSBOW;
        }
        if (drawingBow) {
            return Kind.BOW;
        }
        return Kind.NONE;
    }

    /** Si ese estado apaga la crosshair, con el toggle del jugador en cuenta. */
    public static boolean hidesCrosshair(Kind kind, boolean enabled) {
        return enabled && kind != null && kind != Kind.NONE;
    }
}
