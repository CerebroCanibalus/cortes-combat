package com.cortes.combat.furfun;

import net.minecraft.util.RandomSource;

/**
 * Las frases del vendedor robot: todas sobre QwenAI y AliBaBa, escritas a mano en el proveedor de
 * idioma, con su par en ingles. (o_o)
 *
 * <p>Puro: solo resuelve la clave a partir del indice. El servidor elige una al azar para la
 * accion y el cliente otra para la pantalla, sin compartir estado. (^o^)</p>
 */
public final class VendorLines {

    /** Cuantas frases tiene la tabla; cada una es una clave en el lang. (o_o) */
    public static final int COUNT = 14;

    private VendorLines() {
    }

    /** La clave de idioma de la frase en esa posicion (da la vuelta si se pasa). (o_o) */
    public static String key(int index) {
        return "msg.cortescombat.vendor.line." + (Math.floorMod(index, COUNT) + 1);
    }

    /** Un indice al azar en 0..COUNT-1. (o_o) */
    public static int pick(RandomSource random) {
        return random.nextInt(COUNT);
    }
}
