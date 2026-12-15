package com.cortes.combat.state;

import com.cortes.combat.special.AstralRules;

/**
 * La deuda del Desfase Astral: lo amplificado que el efecto guardo y que se cobra al apagarse
 * en una capa por nivel, como si las copias temporales del cuerpo colapsaran sobre el. (o_o)
 *
 * <p><b>La parte amplificada no se cobra en el golpe.</b> Cada golpe que recibe el cuerpo
 * marcado deja aqui el diez por ciento por nivel que le corresponde; cuando el efecto se apaga,
 * {@link #release()} reparte toda esa deuda entre una capa por nivel y {@link #hit()} las entrega
 * en sucesion, una cada {@link AstralRules#COLLAPSE_INTERVAL_TICKS} ticks. El total es el mismo
 * que el multiplicador de antes; lo que cambia es cuando y como se ve. (^_^)</p>
 *
 * <p>Puro: sin Minecraft, probado en JVM pelada. (o_o)</p>
 */
public record DesfaseCollapse(double bonus, int layers, int hitsLeft, int timer, float perHit) {

    /** Nada guardado y nada colapsando. (o_o) */
    public static final DesfaseCollapse NONE = new DesfaseCollapse(0.0D, 0, 0, 0, 0.0F);

    /** Si no hay deuda ni capas pendientes. (o_o) */
    public boolean empty() {
        return bonus <= 0.0D && hitsLeft <= 0;
    }

    /** Suma la parte amplificada de un golpe al nivel que el efecto tenia en ese momento. (o_o) */
    public DesfaseCollapse gain(float damage, int level) {
        if (damage <= 0.0F || level <= 0) {
            return this;
        }
        double add = AstralRules.amplifiedShare(damage, level);
        if (add <= 0.0D) {
            return this;
        }
        return new DesfaseCollapse(bonus + add, Math.max(layers, Math.min(AstralRules.MAX_LEVEL, level)),
                hitsLeft, timer, perHit);
    }

    /**
     * El efecto se apago: convierte la deuda en {@code layers} golpes iguales. (o_o)
     * Si no hay deuda no hay colapso; si hay, se entrega entera (el sobrante de redondeo queda en
     * el ultimo golpe porque la division es float). (^_^)
     */
    public DesfaseCollapse release() {
        if (bonus <= 0.0D || layers <= 0) {
            return NONE;
        }
        int hits = Math.max(1, Math.min(AstralRules.MAX_LEVEL, layers));
        return new DesfaseCollapse(0.0D, 0, hits, 0, (float) (bonus / hits));
    }

    /** Un tick del reloj: la espera entre golpes baja. (o_o) */
    public DesfaseCollapse tick() {
        if (timer <= 0) {
            return this;
        }
        return new DesfaseCollapse(bonus, layers, hitsLeft, timer - 1, perHit);
    }

    /** Se entrego un golpe: queda uno menos y la espera del siguiente. (o_o) */
    public DesfaseCollapse hit() {
        return new DesfaseCollapse(bonus, layers, Math.max(0, hitsLeft - 1),
                AstralRules.COLLAPSE_INTERVAL_TICKS, perHit);
    }
}
