package com.cortes.combat.furfun;

/**
 * Constantes puras de la versión de broma: furros, Bunlith, vendedor y RAM. (o_o)
 */
public final class FurFunRules {

    /** Furros que hay que matar para que aparezca Bunlith. (o_o) */
    public static final int BUNLITH_KILLS = 20;

    public static final int RAM_PER_FURRO_MIN = 1;
    public static final int RAM_PER_FURRO_MAX = 3;

    public static final int BUNLITH_RAM_MIN = 16;
    public static final int BUNLITH_RAM_MAX = 32;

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

    public static final int FURRO_MIN_DISTANCE = 10;
    public static final int FURRO_MAX_DISTANCE = 22;

    /** Cada cuánto se convierten los mobs viejos que ya estaban en el mundo. (o_o) */
    public static final int CONVERT_INTERVAL_TICKS = 20;

    public static final double CONVERT_RADIUS = 48.0D;

    private FurFunRules() {
    }

    public static boolean bunlithUnlocks(int furroKills) {
        return furroKills >= BUNLITH_KILLS;
    }

    public static boolean vendorDue(long gameTime, long nextAt) {
        return gameTime >= nextAt;
    }
}
