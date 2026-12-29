package com.cortes.combat.furfun;

/**
 * Constantes puras de la versión de broma: furros, Helluva Bunny, vendedor y RAM. (o_o)
 */
public final class FurFunRules {

    /** Cada cuánto avisa el contador que se acerca el Fin (10 minutos). (o_o) */
    public static final long BOSS_WARNING_INTERVAL_TICKS = 10L * 60L * 20L;

    /** Ultimo aviso antes de la aparicion: a los 20 minutos. (o_o) */
    public static final long BOSS_LAST_WARNING_TICKS = 2L * BOSS_WARNING_INTERVAL_TICKS;

    /** A los 30 minutos aparece el Helluva Bunny. (o_o) */
    public static final long BOSS_SPAWN_TICKS = 3L * BOSS_WARNING_INTERVAL_TICKS;

    public static final int RAM_PER_FURRO_MIN = 1;
    public static final int RAM_PER_FURRO_MAX = 3;

    public static final int HELLUVA_RAM_MIN = 16;
    public static final int HELLUVA_RAM_MAX = 32;

    /** Ticks hasta el primer vendedor (20 s). (o_o) */
    public static final int VENDOR_FIRST_TICKS = 400;

    /** Cada cuánto puede aparecer otro vendedor (2 min). (o_o) */
    public static final int VENDOR_INTERVAL_TICKS = 2400;

    /** Cuánto dura un vendedor antes de irse (3 min). (o_o) */
    public static final int VENDOR_LIFETIME_TICKS = 3600;

    public static final int VENDOR_MIN_DISTANCE = 8;
    public static final int VENDOR_MAX_DISTANCE = 16;

    /** Cada cuánto se intenta soltar un furro cerca del jugador (10 s). (o_o) */
    public static final int FURRO_SPAWN_INTERVAL_TICKS = 200;

    /** Tope de furros vivos cerca de un jugador. (o_o) */
    public static final int FURRO_MAX_NEARBY = 8;

    /** Probabilidad de que un spawn ambiental sea Antonieta en vez de un furro. (o_o) */
    public static final float ANTONIETA_SPAWN_CHANCE = 0.25F;

    /** Tope de Antonietas cerca de un jugador. (o_o) */
    public static final int ANTONIETA_MAX_NEARBY = 2;

    /** Probabilidad de que un spawn ambiental sea Napoleoco. (o_o) */
    public static final float NAPOLEOCO_SPAWN_CHANCE = 0.20F;

    /** Tope de Napoleocos cerca de un jugador. (o_o) */
    public static final int NAPOLEOCO_MAX_NEARBY = 2;

    /** Cada cuantos ticks el amor se vacia un corazon (10 s). (o_o) */
    public static final int LOVE_DRAIN_INTERVAL_TICKS = 200;

    /** Cuantos corazones baja cada muerte del jugador. (o_o) */
    public static final int KILL_LOVE_LOSS = 1;

    public static final int FURRO_MIN_DISTANCE = 10;
    public static final int FURRO_MAX_DISTANCE = 22;

    /** Cada cuánto se convierten los mobs viejos que ya estaban en el mundo. (o_o) */
    public static final int CONVERT_INTERVAL_TICKS = 20;

    public static final double CONVERT_RADIUS = 48.0D;

    private FurFunRules() {
    }

    public static boolean vendorDue(long gameTime, long nextAt) {
        return gameTime >= nextAt;
    }
}
