package com.cortes.combat.stance;

import com.mojang.serialization.Codec;

import java.util.Locale;

/**
 * Qué hace el ataque cargado de una stance. (o_o)
 *
 * <p><b>Es el "verbo" del modo</b>, y lo que el motor consulta en el release para decidir entre
 * un target y el arco entero. No es lo mismo que {@code SpecialType}: aquel es el botón derecho
 * viejo, y en un arma con modos el botón derecho es el cambiador, así que el comportamiento de
 * ataque vive acá.</p>
 */
public enum StanceVerb {

    /** Golpe simple dirigido; cargado es solo más daño. El comportamiento de siempre. (o_o) */
    THRUST("thrust"),

    /** A partir del umbral de carga, golpea a todo el cono de la stance. (o_o) */
    SWEEP_ON_CHARGE("sweep_on_charge"),

    /** Sin ataque cargado especial: el modo solo cambia el reposo o los números. (o_o) */
    NONE("none");

    /** El default de un verbo ausente o desconocido: el golpe simple, que nunca sorprende. (o_o) */
    public static final StanceVerb DEFAULT = THRUST;

    public static final Codec<StanceVerb> CODEC =
            Codec.STRING.xmap(StanceVerb::byId, StanceVerb::id);

    private final String id;

    StanceVerb(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Parsea un id, con {@link #DEFAULT} como red. (o_o) */
    public static StanceVerb byId(String id) {
        String key = id == null ? "" : id.toLowerCase(Locale.ROOT);
        for (StanceVerb verb : values()) {
            if (verb.id.equals(key)) {
                return verb;
            }
        }
        return DEFAULT;
    }
}
