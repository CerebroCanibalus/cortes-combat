package com.cortes.combat.boss;

import java.util.UUID;

/**
 * El puntaje del target: <b>la amenaza decide; el resto desempata</b>. (o_o)
 *
 * <p><b>La distancia es un desempate, no el eje.</b> El jefe no va al que esta mas cerca: va al que
 * se gano la pelea, y la cercania solo rompe empates. El golpe reciente tiene su propio bonus
 * ("me acaba de pegar") y la linea de vista suma. (o_o)</p>
 *
 * <p><b>La mascota puede robar.</b> Su dano acumulado + el tiron por golpe la dejan competir con la
 * ventaja de tipo del jugador; si pega fuerte y seguido, se lleva el target. (o_o)</p>
 */
public final class TargetScore {

    /** Los pesos del puntaje, todos en el mismo lugar y sin numeros sueltos por el codigo. (o_o) */
    public record Weights(
            double threat,
            double playerBias,
            double petBias,
            double mobBias,
            double lastHitBonus,
            double lastHitWindow,
            double proximity,
            double visibility,
            double offRangePenalty) {

        /**
         * El reparto: <b>manda el dano acumulado y despues la cercania</b>, sin sesgo de tipo.
         *
         * <p><b>Sin ventaja para el jugador ni la mascota.</b> El pedido es que en la pelea el jefe
         * ataque tanto mobs como jugadores y priorice al que mas dano acumulado le hizo o al que
         * tiene mas cerca. El sesgo viejo (jugador 20, mascota 8) hacia que un golem pegando fuerte
         * siguiera perdiendo; ahora todos compiten con la misma vara. (o_o)</p>
         */
        public static final Weights DEFAULT = new Weights(2.0D, 0.0D, 0.0D, 0.0D, 30.0D, 100.0D,
                10.0D, 5.0D, 15.0D);
    }

    private TargetScore() {
    }

    /** El puntaje de una entrada en un instante y un rango. (o_o) */
    public static double score(ThreatEntry entry, long now, double range, Weights weights) {
        double kind = switch (entry.kind()) {
            case PLAYER -> weights.playerBias();
            case PET -> weights.petBias();
            case MOB -> weights.mobBias();
        };
        double recent = 0.0D;
        if (entry.lastDamage() > 0L) {
            long age = Math.max(0L, now - entry.lastDamage());
            if (age <= weights.lastHitWindow()) {
                recent = weights.lastHitBonus()
                        * (1.0D - age / Math.max(1.0D, weights.lastHitWindow()));
            }
        }
        double near = range <= 0.0D
                ? 0.0D
                : weights.proximity() * Math.max(0.0D, 1.0D - entry.distance() / range);
        double seen = entry.visible() ? weights.visibility() : 0.0D;
        double far = !entry.visible() && entry.distance() > range ? -weights.offRangePenalty() : 0.0D;
        return weights.threat() * entry.threat() + kind + recent + near + seen + far;
    }

    /**
     * Si el retador alcanza para cambiar: <b>tiene que superar al actual por un margen</b>. (o_o)
     *
     * <p>El margen evita el parpadeo entre dos jugadores que se cruzan; el piso evita que dos
     * puntajes casi cero se peleen por el target. (o_o)</p>
     */
    public static boolean shouldSwitch(double current, double challenger, double margin,
                                       double floor) {
        return challenger > current * (1.0D + Math.max(0.0D, margin)) + Math.max(0.0D, floor);
    }

    /**
     * El temblor del puntaje: <b>un poco de impredictibilidad, reproducible</b>. (o_o)
     *
     * <p>Se calcula de semilla + entidad + ventana, asi que cambia cada ventana (un segundo) y es
     * estable dentro de ella: dos evaluaciones del mismo tick dan lo mismo. El puente lo suma al
     * puntaje con una amplitud chica; el margen de cambio se come los casos donde no importa. (o_o)</p>
     */
    public static double jitter(long seed, UUID id, long window, double amplitude) {
        long hash = seed;
        hash = hash * 31L + id.getMostSignificantBits();
        hash = hash * 31L + id.getLeastSignificantBits();
        hash = hash * 31L + window;
        hash ^= hash >>> 33;
        hash *= 0xff51afd7ed558ccdL;
        hash ^= hash >>> 33;
        hash *= 0xc4ceb9fe1a85ec53L;
        hash ^= hash >>> 33;
        double unit = (hash >>> 11) * 0x1.0p-53;
        return (unit * 2.0D - 1.0D) * Math.abs(amplitude);
    }
}
