package com.cortes.combat.stance;

import java.util.List;

/**
 * Un modo: una identidad con su verbo y sus stances. (o_o)
 *
 * <p><b>El modo no guarda números propios</b>: los números viven en las stances. Lo que el modo
 * aporta es el <b>comportamiento</b> (el verbo) y el orden en el que el cambiador lo recorre.</p>
 */
public record StanceMode(String id, StanceVerb verb, List<StanceSpec> stances, String defaultStance) {

    public StanceMode {
        if (id == null || id.isBlank()) {
            id = "default";
        }
        verb = verb == null ? StanceVerb.DEFAULT : verb;
        stances = stances == null ? List.of() : List.copyOf(stances);
    }

    public boolean isEmpty() {
        return stances.isEmpty();
    }

    /** El indice de una stance, o -1. (o_o) */
    public int indexOf(String stanceId) {
        for (int i = 0; i < stances.size(); i++) {
            if (stances.get(i).id().equals(stanceId)) {
                return i;
            }
        }
        return -1;
    }

    /** La stance por id, o {@code null}. (o_o) */
    public StanceSpec stance(String stanceId) {
        int i = indexOf(stanceId);
        return i < 0 ? null : stances.get(i);
    }

    /** El id de la stance con la que nace el modo: la declarada, o la primera. (o_o) */
    public String defaultStanceId() {
        if (defaultStance != null && indexOf(defaultStance) >= 0) {
            return defaultStance;
        }
        return stances.isEmpty() ? null : stances.get(0).id();
    }

    /** La stance de nacimiento, resuelta. (o_o) */
    public StanceSpec defaultStanceSpec() {
        return stance(defaultStanceId());
    }

    /**
     * La siguiente stance <b>dentro del modo</b>, o {@code null} si esta era la última. (o_o)
     *
     * <p>Un id desconocido vuelve al default en vez de perder el ciclo: el estado viene de datos
     * que un pack puede reescribir, y una stance renombrada no debe dejar el arma sin cambiar.</p>
     */
    public String nextStanceId(String currentId) {
        int i = indexOf(currentId);
        if (i < 0) {
            return defaultStanceId();
        }
        return i + 1 < stances.size() ? stances.get(i + 1).id() : null;
    }
}
