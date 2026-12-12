package com.cortes.combat.stance;

import java.util.List;

/**
 * Todos los modos de un arma, y el ciclo del cambiador. (o_o)
 *
 * <p><b>Un arma sin modos tiene un {@link #none()}</b>, y eso es lo que mantiene el sistema
 * opt-in: las 31 armas de siempre y los packs viejos no saben que esto existe. Un arma con modos
 * arranca en {@link #start()} y el click derecho la mueve con {@link #next}.</p>
 *
 * <p>El ciclo es <b>por modo</b>: recorre las stances del modo actual y, cuando se agotan, pasa a
 * la stance de nacimiento del modo siguiente, envolviendo al final. Así el jugador primero agota
 * las variantes de una identidad y recién después cambia de identidad.</p>
 */
public record StanceSet(List<StanceMode> modes, String defaultMode) {

    public StanceSet {
        modes = modes == null ? List.of() : List.copyOf(modes);
    }

    /** Un arma sin modos: el sistema no la toca. (o_o) */
    public static StanceSet none() {
        return new StanceSet(List.of(), null);
    }

    public boolean isEmpty() {
        return modes.isEmpty();
    }

    /** El modo por id, o {@code null}. (o_o) */
    public StanceMode mode(String id) {
        for (StanceMode mode : modes) {
            if (mode.id().equals(id)) {
                return mode;
            }
        }
        return null;
    }

    /** El modo de nacimiento: el declarado o, si falta, el primero. (o_o) */
    public StanceMode defaultModeOrFirst() {
        StanceMode declared = mode(defaultMode);
        if (declared != null) {
            return declared;
        }
        return modes.isEmpty() ? null : modes.get(0);
    }

    /** El estado inicial del arma. (o_o) */
    public ActiveStance start() {
        StanceMode mode = defaultModeOrFirst();
        if (mode == null) {
            return null;
        }
        String stance = mode.defaultStanceId();
        return stance == null ? null : new ActiveStance(mode.id(), stance);
    }

    /**
     * Un estado válido: si el modo o la stance no existen (un pack reescribió el arma), cae al
     * nacimiento en vez de dejar el arma sin números. (o_o)
     */
    public ActiveStance normalize(String modeId, String stanceId) {
        StanceMode mode = mode(modeId);
        if (mode == null || mode.isEmpty()) {
            return start();
        }
        String resolved = mode.indexOf(stanceId) >= 0 ? stanceId : mode.defaultStanceId();
        return resolved == null ? start() : new ActiveStance(mode.id(), resolved);
    }

    /** La stance resuelta, o {@code null} en un arma sin modos. (o_o) */
    public StanceSpec spec(String modeId, String stanceId) {
        ActiveStance active = normalize(modeId, stanceId);
        if (active == null) {
            return null;
        }
        StanceMode mode = mode(active.modeId());
        return mode == null ? null : mode.stance(active.stanceId());
    }

    /**
     * El siguiente estado del cambiador: primero las stances del modo, después el modo siguiente. (o_o)
     *
     * @return {@code null} sólo en un arma sin modos.
     */
    public ActiveStance next(String modeId, String stanceId) {
        StanceMode mode = mode(modeId);
        if (mode == null) {
            mode = defaultModeOrFirst();
        }
        if (mode == null) {
            return null;
        }
        String nextStance = mode.nextStanceId(stanceId);
        if (nextStance != null) {
            return new ActiveStance(mode.id(), nextStance);
        }
        int index = modes.indexOf(mode);
        StanceMode nextMode = modes.get((index + 1) % modes.size());
        String birth = nextMode.defaultStanceId();
        return birth == null ? null : new ActiveStance(nextMode.id(), birth);
    }

    /** El verbo del modo activo, con {@link StanceVerb#DEFAULT} de red. (o_o) */
    public StanceVerb verb(String modeId) {
        StanceMode mode = mode(modeId);
        return mode == null ? StanceVerb.DEFAULT : mode.verb();
    }
}
