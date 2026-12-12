package com.cortes.combat.warden;

/**
 * La apertura de la fase 2: el gruñido, el temblor, el clip y el segundo de quietud. (o_o)
 *
 * <p><b>La fase 2 empezaba sin ceremonia.</b> El aggro llegaba al tope, sonaba un rugido de vanilla
 * y el jefe ya estaba eligiendo ataque: el jugador que acababa de ganarse un jefe no tenia un
 * instante para entender que la cosa cambio. Esta apertura es ese instante, y son cuatro piezas que
 * dicen lo mismo con tres sentidos: un gruñido <em>mas grave</em> que cualquier otro sonido del
 * kit (el oido), el temblor de pantalla (el cuerpo) y un rugido animado que termina en un envion
 * hacia adelante (la vista). Un segundo plantado mirando al jugador cierra la frase: "ahora te toca
 * a vos". (o_o)</p>
 *
 * <p><b>El numero de quietud es LECTURA, no balance.</b> Un segundo es lo que tarda el jugador en
 * registrar que el bicho lo esta mirando; menos se pierde en el propio rugido. Y por eso vive aca,
 * con los tiempos de {@link WardenDig} y de {@link WardenAttack}, y no en el TOML. (o_o)</p>
 */
public final class WardenAwaken {

    /** Ticks de quietud mirando al jugador al abrir la fase 2 (20 = 1 s). (o_o) */
    public static final int HOLD_TICKS = 20;

    /**
     * Ticks que se le pide al clip de la apertura (40 = 2 s). (o_o)
     *
     * <p><b>El clip dura mas que la quietud a proposito:</b> el envion final del rugido cae cuando
     * el jefe ya puede moverse, y asi el primer paso y el final de la animacion se solapan en vez
     * de encadenarse.</p>
     */
    public static final int CLIP_TICKS = 40;

    /** El pitch del rugido de apertura: el sonido mas grave que hace el jefe. (o_o) */
    public static final float ROAR_PITCH = 0.55F;

    /** El segundo piso del gruñido, para que no sea una sola capa. (o_o) */
    public static final float GROWL_PITCH = 0.75F;

    private WardenAwaken() {
    }

    /** Si el Warden sigue en la quietud de la apertura. (o_o) */
    public static boolean holding(long now, long holdUntil) {
        return holdUntil > 0L && now < holdUntil;
    }
}
