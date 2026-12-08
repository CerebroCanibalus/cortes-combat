package com.cortes.combat.ranged;

/**
 * De que color es el rastro de una flecha, en JVM pelada.
 *
 * <p><b>El color dice de quien es la flecha y que lleva.</b> El jugador tiene que poder leer, de
 * reojo y sin mirar la punta, si el trazo que le pasa por al lado lo tiro un esqueleto o su
 * companero, y si el companero le tiro una flecha normal o una de pocion. Eso es una tabla de tres
 * hechos -- dueño, espectral, pocion -- y una respuesta, y la respuesta es lo que se testea aca.
 * (o_o)</p>
 *
 * <h2>El rojo enemigo NO es el rojo de la curacion</h2>
 *
 * <p>Las flechas de pocion llevan el color de su pocion, y la de curacion es un rojo brillante
 * ({@code 0xF82423}). Si el rastro enemigo fuera ese mismo rojo, una flecha de curacion de un
 * companero se leeria como una enemiga, que es la confusion mas cara posible: te apartas de una
 * curacion. Por eso el rojo enemigo es un <b>carmesi profundo</b>, y hay un test que mide la
 * distancia de los dos. (o_O)</p>
 */
public final class ArrowTrailRules {

    /** El centinela de "no es una flecha de pocion". Separa "sin color" de "negro". */
    public static final int NO_POTION = -1;

    /**
     * Enemiga: carmesi profundo.
     *
     * <p>Lejos del rojo de la curacion ({@link #HEALING_POTION}) y del flash de dano del mod
     * ({@code 0xE11B1B}): los dos son rojos de "te paso algo a ti", y este tiene que decir "te va
     * a pasar algo a ti".</p>
     */
    public static final int ENEMY = 0xA3161C;

    /** Espectral: amarillo. Es el unico tipo de vanilla con un color propio y lo conserva. */
    public static final int SPECTRAL = 0xFFE14A;

    /** De un jugador y sin nada encima: blanco, que es el color de "flecha". */
    public static final int NORMAL = 0xFFFFFF;

    /** El rojo de la pocion de curacion, solo para el guard que exige que el enemigo no lo use. */
    public static final int HEALING_POTION = 0xF82423;

    /**
     * Una bola de fuego: naranja de llama.
     *
     * <p><b>No es el naranja del preview</b> ({@code 0xFF8A1E}): este es mas amarillo y mas claro,
     * porque va a estar encima de llamas y no sobre el cielo. Y no pasa por la tabla de dueno: una
     * bola de fuego enemiga no se pinta de carmesi, se pinta de fuego -- el color no tiene que
     * decir de quien es algo que ya se ve que es. (o_o)</p>
     */
    public static final int FIRE = 0xFFC24A;

    /** La carga de viento: celeste palido, porque su humo es aire y no combustion. */
    public static final int WIND = 0xD8F0FF;

    /** Distancia RGB minima entre el rojo enemigo y el de curacion. */
    public static final int MIN_DISTANCE_FROM_HEALING = 60;

    private ArrowTrailRules() {
    }

    /**
     * El color de un proyectil que no es una flecha ni un lanzable.
     *
     * <p><b>Dos respuestas y no una.</b> El fuego y el viento son los dos "aire que se mueve", pero
     * uno quema y el otro empuja, y el jugador los distingue por el color antes que por la forma.
     * (^_^)</p>
     *
     * @param wind si es una carga de viento
     */
    public static int fire(boolean wind) {
        return wind ? WIND : FIRE;
    }

    /**
     * El color del rastro.
     *
     * <p><b>El enemigo gana a todo, y es a proposito:</b> "si es enemiga el trail siempre sera
     * rojo". Una flecha espectral de un esqueleto se lee por el dueño antes que por el tipo, porque
     * de quien es es la pregunta que el jugador necesita contestar mas rapido. (o_o)</p>
     *
     * @param fromPlayer  la tiro un jugador
     * @param spectral    es una flecha espectral
     * @param potionColor el color de la pocion, o {@link #NO_POTION} si no lleva
     */
    public static int color(boolean fromPlayer, boolean spectral, int potionColor) {
        if (!fromPlayer) {
            return ENEMY;
        }
        if (spectral) {
            return SPECTRAL;
        }
        if (potionColor != NO_POTION) {
            return potionColor;
        }
        return NORMAL;
    }

    /** La distancia de Chebyshev entre dos colores: el peor canal, que es el que se nota. */
    public static int distance(int a, int b) {
        int dr = Math.abs(((a >> 16) & 0xFF) - ((b >> 16) & 0xFF));
        int dg = Math.abs(((a >> 8) & 0xFF) - ((b >> 8) & 0xFF));
        int db = Math.abs((a & 0xFF) - (b & 0xFF));
        return Math.max(dr, Math.max(dg, db));
    }
}
