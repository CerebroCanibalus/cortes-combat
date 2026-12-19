package com.cortes.combat.warden;

/**
 * El 30 % extra de rango de escucha del Warden y de los sculk. (o_o)
 *
 * <p><b>El radio de los listeners de vanilla es entero, pero el pedido es un porcentaje.</b>
 * {@code 8 * 1.30 = 10.4} y {@code 16 * 1.30 = 20.8}; devolver 10 y 20 se quedaria corto y el
 * pedido es "un 30 % mas", asi que se redondea para arriba: 11 y 21. El Warden de nuestro rework
 * usa un radio doble, y ahi el 30 % se aplica exacto: 32 -> 41.6. (o_o)</p>
 *
 * <p><b>Puro a proposito.</b> No nombra tipos de Minecraft: el mixin de los listeners y los tests
 * llaman a esta cuenta sin cargar el juego. (^_^)</p>
 */
public final class SculkHearing {

    /** Un 30 % mas de radio, el pedido de la ronda. (o_o) */
    public static final double MULTIPLIER = 1.30D;

    private SculkHearing() {
    }

    /** El radio entero de un listener vanilla, redondeado para arriba. (o_o) */
    public static int listenerRadius(int base) {
        return (int) Math.ceil(base * MULTIPLIER);
    }
}
