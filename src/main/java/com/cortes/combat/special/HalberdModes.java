package com.cortes.combat.special;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.ReachProfile;

/**
 * Los numeros de cada modalidad de la alabarda, en un solo lugar. (o_o)
 *
 * <p><b>Es la tabla que el componente de modo lee</b>, y por eso es pura: se puede abrir en un
 * test sin mundo. Las dos modalidades son opuestas a proposito — el corte abre el cono y acorta
 * el alcance; la lanza estira el alcance y cierra el cono — y el tempo y la carga cambian en el
 * mismo sentido que el resto, para que cada modo se sienta de una pieza.</p>
 *
 * <p>El vertical no se toca entre modos: la queja era el <em>radio</em> horizontal, y el cono
 * vertical de la alabarda ya es de los altos del juego.</p>
 */
public final class HalberdModes {

    /**
     * Corte: cerca, ancho, rapido; carga lenta para que el barrido cueste. (o_o)
     *
     * <p><b>Balance 2026-12-13:</b> el alcance baja un 20 % (4.2 -> 3.36) y el tempo un 15 %
     * (16 -> 19 ticks). El corte pega en corto porque abre el cono: el barrido alcanza a la
     * multitud, no a la distancia.</p>
     */
    private static final ReachProfile CUT_REACH = new ReachProfile(3.36F, 58.0F, 35.0F);
    private static final ChargeProfile CUT_CHARGE = new ChargeProfile(true, 0.6F, 44);
    private static final int CUT_INTERVAL = 19;

    /**
     * Lanza: lejos, angosta, lenta; carga rapida y sin barrido. (o_o)
     *
     * <p><b>Balance 2026-12-13:</b> el tempo baja un 20 % (22 -> 28 ticks) y el radio horizontal
     * un 20 % (30 -> 24 grados). La lanza conserva su alcance de 6.0; lo que paga es el ancho del
     * cono, que es lo que la volvia "una estocada que igual barre".</p>
     */
    private static final ReachProfile LANCE_REACH = new ReachProfile(6.0F, 24.0F, 35.0F);
    private static final ChargeProfile LANCE_CHARGE = new ChargeProfile(true, 0.6F, 22);
    private static final int LANCE_INTERVAL = 28;

    private HalberdModes() {
    }

    /** El cono y el alcance de la modalidad. (o_o) */
    public static ReachProfile reach(HalberdMode mode) {
        return switch (mode) {
            case CUT -> CUT_REACH;
            case LANCE -> LANCE_REACH;
        };
    }

    /** El tempo de swing de la modalidad, en ticks. (o_o) */
    public static int interval(HalberdMode mode) {
        return switch (mode) {
            case CUT -> CUT_INTERVAL;
            case LANCE -> LANCE_INTERVAL;
        };
    }

    /** La carga de la modalidad: lenta en corte, rapida en lanza. (o_o) */
    public static ChargeProfile charge(HalberdMode mode) {
        return switch (mode) {
            case CUT -> CUT_CHARGE;
            case LANCE -> LANCE_CHARGE;
        };
    }
}
