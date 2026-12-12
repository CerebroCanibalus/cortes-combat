package com.cortes.combat.client;

/**
 * El color y el pulso del recubrimiento de sculk. (o_o)
 *
 * <p><b>La textura la pone el bloque; aca solo va la intensidad.</b> La capa y las venas son dos
 * pasadas del shader emisivo con las texturas de {@code minecraft:block/sculk} y
 * {@code minecraft:block/sculk_vein}; el color de vertice las multiplica y <b>su alpha decide
 * cuanto se ve</b>. El RGB queda blanco para no comerse el tono propio de la textura. (o_o)</p>
 *
 * <p><b>El pulso es lo que la hace viva.</b> Un recubrimiento fijo se lee como una calco; una alpha
 * que respira lento (y unas venas que laten a otra frecuencia) se lee como sculk creciendo. Las dos
 * ondas son senos puros para que el valor sea determinista y se pueda testear sin mundo. (o_o)</p>
 */
public final class SculkCoating {

    private SculkCoating() {
    }

    /** La capa de sculk: respira entre 37 % y 75 % de opacidad. (o_o) */
    public static int coat(long time) {
        float wave = 0.5F + 0.5F * (float) Math.sin(time * 0.07D);
        int alpha = 0x60 + (int) (0x60 * wave);
        return (alpha << 24) | 0xFFFFFF;
    }

    /** Las venas: laten mas rapido y mas fuerte que la capa, entre 44 % y 94 %. (o_o) */
    public static int veins(long time) {
        float wave = 0.5F + 0.5F * (float) Math.sin(time * 0.11D + 1.3D);
        int alpha = 0x70 + (int) (0x80 * wave);
        return (alpha << 24) | 0xFFFFFF;
    }
}
