package com.cortes.combat.ranged;

import com.cortes.combat.config.ServerConfig;

/**
 * <b>La puerta</b> por la que la ballesta pregunta su config.
 *
 * <p>El mismo criterio que {@link BowRework}: la spec es de SERVER, Forge la carga en los dos
 * lados, y el fallback antes de que exista contesta los numeros del diseno. La deuda de "el cliente
 * lee su propia copia del archivo" es la misma y esta escrita en {@code docs/ranged-design.md}
 * 15. (o_o)</p>
 */
public final class CrossbowRework {

    private CrossbowRework() {
    }

    /** Los numeros de la ballesta, ya resueltos contra la config. */
    public static CrossbowTuning tuning() {
        return ServerConfig.crossbowTuning();
    }
}
