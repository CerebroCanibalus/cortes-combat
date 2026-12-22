package com.cortes.combat.compat;

/**
 * La cuenta del contador de carga de ataque de vanilla, sin Minecraft: cuánto sube por tick y
 * qué velocidad implica.
 *
 * <p><b>Es la puerta genérica a la velocidad de ataque de otros mods.</b> ImprovableSkills no
 * toca el atributo {@code ATTACK_SPEED}: suma {@code sqrt(nivel)/2} a
 * {@code attackStrengthTicker} en cada tick. Cualquier otro mod que acelere el ataque de la
 * misma forma (el contador es el único estado que vanilla consulta para decidir si ya se puede
 * golpear) queda cubierto por la misma medición, sin nombrarlo: se mira el contador, no el mod.
 * (o_o)</p>
 *
 * <p>El contador se reinicia al golpear y al cambiar de item, y ahí el salto es negativo o
 * cero: esa muestra no dice nada de velocidad y se descarta, quedándose el promedio anterior.</p>
 */
public final class TickerDelta {

    /** Un promedio mayor a esto no es velocidad: es un reinicio disfrazado o un número roto. */
    public static final double MAX_GAIN = 8.0D;

    /** Cuánto pesa una muestra nueva sobre el promedio. */
    public static final double SMOOTHING = 0.15D;

    private TickerDelta() {
    }

    /**
     * La subida promedio del contador en los ticks transcurridos, en unidades de "ticks de
     * vanilla por tick real". {@code 0} cuando la muestra no sirve: ningún avance, un reinicio,
     * o un promedio fuera de [1, {@link #MAX_GAIN}] (más lento que vanilla no se cobra nunca:
     * el piso es uno).
     */
    public static double averageGain(int delta, long ticks) {
        if (ticks <= 0 || delta <= 0) {
            return 0.0D;
        }
        double gain = (double) delta / ticks;
        return gain >= 1.0D && gain <= MAX_GAIN ? gain : 0.0D;
    }

    /**
     * El promedio que se guarda. Una muestra válida entra suave; el {@code 0} no arrastra el
     * número hacia abajo porque no es una medición, es la ausencia de una.
     */
    public static double smooth(double previousGain, double observedGain) {
        double previous = previousGain <= 0.0D ? 1.0D : previousGain;
        if (observedGain <= 0.0D) {
            return previous;
        }
        return previous + (observedGain - previous) * SMOOTHING;
    }

    /** El multiplicador del intervalo: la inversa de la velocidad, con tope. (o_o) */
    public static double factor(double smoothedGain) {
        double gain = Math.max(1.0D, Math.min(MAX_GAIN, smoothedGain));
        return 1.0D / gain;
    }
}
