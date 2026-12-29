package com.cortes.combat.furfun;

/**
 * Las reglas puras del nivel de amor: la "vida" de esta versión de broma. (o_o)
 *
 * <p>El jugador empieza con el amor vacío; cada beso o daño lo llena; cuando llega al máximo
 * explota. Pura para poder probarla sin Minecraft. (^o^)</p>
 */
public final class LoveRules {

    /** Corazones de amor base antes del bono de clase. (o_o) */
    public static final int BASE_MAX = 10;

    /** Piso de corazones máximos aunque una clase reste. (o_o) */
    public static final int MIN_MAX = 4;

    /** Cuántos corazones baja el bálsamo antiamor. (o_o) */
    public static final int BALSAMO_HEARTS = 3;

    /** Corazones que sube cada beso de un furro. (o_o) */
    public static final int FURRO_KISS_HEARTS = 1;

    /** Corazones que sube cada beso del Helluva Bunny. (o_o) */
    public static final int HELLUVA_KISS_HEARTS = 2;

    private LoveRules() {
    }

    /** El máximo de amor (corazones) que da una clase; {@code null} = sin clase. (o_o) */
    public static int maxFor(HeroClass hero) {
        return Math.max(MIN_MAX, BASE_MAX + (hero == null ? 0 : hero.loveBonus()));
    }

    /** Suma amor con tope en el máximo: llegar al tope es explotar. (o_o) */
    public static int add(int love, int delta, int max) {
        return Math.max(0, Math.min(max, love + delta));
    }

    /** ¿Se llenó? (o_o) */
    public static boolean explodes(int love, int max) {
        return max > 0 && love >= max;
    }

    /** Convierte daño vanilla (2 puntos = 1 corazón) en corazones de amor. (^o^) */
    public static int loveFromDamage(float damage) {
        if (damage <= 0.0F) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(damage / 2.0F));
    }

    /** Baja el amor sin bajar de cero. (o_o) */
    public static int lower(int love, int hearts) {
        return Math.max(0, love - Math.max(0, hearts));
    }
}
