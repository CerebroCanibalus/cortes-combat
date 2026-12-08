package com.cortes.combat.ranged;

/**
 * Los seis kits de mejora de la ballesta, con <b>comportamiento y stats</b> cada uno.
 *
 * <h2>Por que un enum y no seis items</h2>
 *
 * <p>Porque los seis son el mismo objeto con otro modulo adentro: el dibujo es un kit base con una
 * gema de color encima y el dato es una entrada de esta tabla. Seis items serian seis texturas, seis
 * modelos, seis entradas de idioma y seis recetas para decir lo que dice una linea. El jugador ve un
 * item que dice cual lleva, que es todo lo que necesita ver. (o_o)</p>
 *
 * <h2>Un modulo que solo da stats es un encantamiento</h2>
 *
 * <p>La regla del diseno ({@code docs/ranged-design.md} 6.2): cada modulo cambia <b>como se usa el
 * arma</b> y ademas mueve un numero. Los numeros viven aca; el comportamiento lo lee el mixin del
 * disparo y el de impacto. (^_^)</p>
 *
 * <p><b>Puro a proposito.</b> Nada de esta clase nombra Minecraft: la tabla se camina en una JVM
 * pelada y un test comprueba que ningun factor es cero, que el color es visible y que las seis
 * entradas tienen su clave de idioma. (mu)</p>
 */
public enum CrossbowModule {

    /** Sin modulo: la ballesta honesta, sin comportamiento extra. No entra al sorteo de drops. */
    NONE("none", 0xFFFFFF,
            1.00F, 1.00F, 1.00F, 1.00F,
            0, 1, 0.0F, 1.0F,
            false, false, false),

    /** Repeticion: tres pernos por carga, mas rapido y cada uno mas flojo. */
    REPETICION("repeticion", 0xD9A441,
            0.85F, 1.00F, 0.87F, 1.00F,
            0, 3, 1.2F, 1.0F,
            false, false, false),

    /** Perno pesado: atraviesa dos cuerpos y empuja, a cambio de alcance. */
    PERNO_PESADO("perno_pesado", 0x9AA0A6,
            1.25F, 0.80F, 1.00F, 1.00F,
            2, 1, 0.0F, 1.0F,
            false, false, false),

    /** Arpon: el perno se clava y trae al blanco (o te lleva a vos si da en un bloque). */
    ARPON("arpon", 0x2E9E8F,
            0.70F, 0.95F, 1.00F, 0.667F,
            0, 1, 0.0F, 1.0F,
            false, false, true),

    /** Mira: dispersion cero y el perno cae mucho menos, a cambio de cadencia. */
    MIRA("mira", 0x3C6E47,
            1.00F, 1.30F, 1.176F, 1.00F,
            0, 1, 0.0F, 0.0F,
            false, false, false),

    /** Detonante: el perno estalla al impactar. Radio chico y no rompe bloques. */
    DETONANTE("detonante", 0xC4462E,
            1.00F, 0.75F, 1.00F, 1.25F,
            0, 1, 0.0F, 1.0F,
            false, true, false),

    /** Sigilo: sin sonido de disparo y sin estela. No delata de donde salio. */
    SIGILO("sigilo", 0x6E5A8A,
            0.90F, 1.00F, 0.87F, 1.00F,
            0, 1, 0.0F, 1.0F,
            true, false, false);

    /** Los seis que se pueden encontrar. {@link #NONE} es el "sin modulo" de la ballesta. */
    public static final java.util.List<CrossbowModule> DROPS = java.util.List.of(
            REPETICION, PERNO_PESADO, ARPON, MIRA, DETONANTE, SIGILO);

    private final String id;
    private final int tint;
    private final float damage;
    private final float speed;
    private final float charge;
    private final float durability;
    private final int pierce;
    private final int bolts;
    private final float spread;
    private final float inaccuracy;
    private final boolean silent;
    private final boolean explosive;
    private final boolean pull;

    CrossbowModule(String id, int tint, float damage, float speed, float charge, float durability,
                   int pierce, int bolts, float spread, float inaccuracy,
                   boolean silent, boolean explosive, boolean pull) {
        this.id = id;
        this.tint = tint;
        this.damage = damage;
        this.speed = speed;
        this.charge = charge;
        this.durability = durability;
        this.pierce = pierce;
        this.bolts = bolts;
        this.spread = spread;
        this.inaccuracy = inaccuracy;
        this.silent = silent;
        this.explosive = explosive;
        this.pull = pull;
    }

    /** El id que viaja en el componente y en la clave de idioma. (o_o) */
    public String id() {
        return id;
    }

    /** El color de la gema y de la punta, RGB. Se multiplica sobre un dibujo en escala de grises. */
    public int tint() {
        return tint;
    }

    /** Factor sobre el dano del perno. (mu) */
    public float damage() {
        return damage;
    }

    /** Factor sobre la velocidad del perno, que es el alcance. */
    public float speed() {
        return speed;
    }

    /** Factor sobre los ticks de carga: menos de uno carga mas rapido. (o_o) */
    public float charge() {
        return charge;
    }

    /**
     * Factor sobre el <b>costo</b> de durabilidad: menos de uno gasta menos.
     *
     * <p>Se aplica como patron sin estado sobre el valor de dano del stack -- ver
     * {@link CrossbowRules#durabilityUse}. (o_o)</p>
     */
    public float durability() {
        return durability;
    }

    public int pierce() {
        return pierce;
    }

    /** Cuantos pernos salen por carga. (^_^) */
    public int bolts() {
        return bolts;
    }

    /** Grados de apertura entre los pernos de una rafaga. */
    public float spread() {
        return spread;
    }

    /** El {@code inaccuracy} del disparo. Cero es "va exactamente donde apuntas". (o_o) */
    public float inaccuracy() {
        return inaccuracy;
    }

    /** Sin sonido de disparo. El precio de no delatarse. */
    public boolean silent() {
        return silent;
    }

    /** Estalla al impactar. */
    public boolean explosive() {
        return explosive;
    }

    /** Se clava y tira del otro extremo de la cuerda. */
    public boolean pull() {
        return pull;
    }

    /** El que se puede encontrar: los seis, nunca {@link #NONE}. (o_o) */
    public boolean droppable() {
        return this != NONE;
    }

    /** La clave del nombre, para el tooltip. */
    public String nameKey() {
        return "tooltip.cortescombat.module." + id;
    }

    /** La clave de la descripcion, para el tooltip. */
    public String descriptionKey() {
        return "tooltip.cortescombat.module." + id + ".desc";
    }

    /** El modulo de un id, o {@link #NONE} si no existe: un archivo roto no rompe la carga. (o_o) */
    public static CrossbowModule byId(String id) {
        if (id != null) {
            for (CrossbowModule module : values()) {
                if (module.id.equals(id)) {
                    return module;
                }
            }
        }
        return NONE;
    }
}
