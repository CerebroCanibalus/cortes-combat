package com.cortes.combat.special;

import com.mojang.serialization.Codec;

import java.util.Locale;

/**
 * Las dos modalidades de la alabarda, y el click derecho las alterna. (o_o)
 *
 * <p><b>No es una lista de stats: es una decision de identidad.</b> El corte cubre la pantalla
 * cercana, es ancho y rapido, y su ataque cargado es el barrido. La lanza llega lejos, es
 * angosta y lenta, y su ataque cargado es una estocada normal con carga rapida. El jugador elige
 * que alabarda lleva en la mano con un click, sin cambiar de item.</p>
 */
public enum HalberdMode {

    /** La de por defecto: cerca, ancha y rapida, con el barrido al cargar. (o_o) */
    CUT("cut"),

    /** La de alcance: lejos, angosta y lenta, con la carga rapida y sin barrido. (o_o) */
    LANCE("lance");

    /** El modo en el que nace una alabarda. (o_o) */
    public static final HalberdMode DEFAULT = CUT;

    /**
     * El id estable para el componente y para el YAML. (o_o)
     *
     * <p>Es texto y no el {@code ordinal} a proposito: reordenar el enum no puede reescribir
     * las alabardas guardadas. Un id desconocido vuelve al {@link #DEFAULT} en vez de tirar,
     * porque viene de datos que otro mod puede escribir.</p>
     */
    public static final Codec<HalberdMode> CODEC =
            Codec.STRING.xmap(HalberdMode::byId, HalberdMode::id);

    private final String id;

    HalberdMode(String id) {
        this.id = id;
    }

    /** El id estable, en minusculas. (o_o) */
    public String id() {
        return id;
    }

    /** La otra modalidad: el click derecho alterna entre las dos. (o_o) */
    public HalberdMode next() {
        return this == CUT ? LANCE : CUT;
    }

    /**
     * Parsea un id, con el {@link #DEFAULT} como red. (o_o)
     *
     * <p><b>Acepta los dos idiomas, y no es cortesia: el YAML built-in nombra los modos en
     * castellano ({@code corte}/{@code lanza}) y el enum en ingles ({@code cut}/{@code lance}).
     * Un id de un lado que el otro no reconoce cae al modo por defecto <em>en silencio</em>, y
     * eso es exactamente el bug del playtest: la lanza se veia erguida porque su id no mapeaba a
     * ninguna silueta. El alias cierra esa puerta sin renombrar componentes guardados.</p>
     */
    public static HalberdMode byId(String id) {
        String key = id == null ? "" : id.toLowerCase(Locale.ROOT);
        for (HalberdMode mode : values()) {
            if (mode.id.equals(key)) {
                return mode;
            }
        }
        return switch (key) {
            case "corte" -> CUT;
            case "lanza" -> LANCE;
            default -> DEFAULT;
        };
    }
}
