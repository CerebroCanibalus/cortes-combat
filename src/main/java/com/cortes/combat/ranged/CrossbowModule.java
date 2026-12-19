package com.cortes.combat.ranged;

import java.util.EnumSet;
import java.util.List;

/**
 * Los diez kits de mejora de la ballesta, con <b>comportamiento y stats</b> cada uno.
 *
 * <h2>Por que un enum y no diez items</h2>
 *
 * <p>Porque todos son el mismo objeto con otro modulo adentro: el dibujo es un kit base con una
 * gema de color encima y el dato es una entrada de esta tabla. El jugador ve un item que dice
 * cual lleva, que es todo lo que necesita ver. (o_o)</p>
 *
 * <h2>Un modulo que solo da stats es un encantamiento</h2>
 *
 * <p>La regla del diseno ({@code docs/ranged-design.md} 6.2): cada modulo cambia <b>como se usa el
 * arma</b> y ademas mueve un numero. Los numeros viven aca; el comportamiento lo lee el mixin del
 * disparo, el de impacto y el de rebote. (^_^)</p>
 *
 * <p><b>Puro a proposito.</b> Nada de esta clase nombra Minecraft: la tabla se camina en una JVM
 * pelada y un test comprueba que ningun factor es cero, que el color es visible y que las diez
 * entradas tienen su clave de idioma. (mu)</p>
 */
public enum CrossbowModule {

    /** Sin modulo: la ballesta honesta, sin comportamiento extra. No entra al sorteo de drops. */
    NONE("none", 0xFFFFFF,
            1.00F, 1.00F, 1.00F, 1.00F,
            0.0F, 1.0F),

    /** Repeticion: rafaga secuencial; carga un perno y dispara varios detras de otro. (o_o) */
    REPETICION("repeticion", 0xD9A441,
            0.80F, 1.00F, 1.56F, 1.00F,
            0.0F, 1.10F,
            Behavior.REPETITION),

    /** Perno pesado: atraviesa cuerpos y el dano crece con cada uno que pasa. */
    PERNO_PESADO("perno_pesado", 0x9AA0A6,
            1.25F, 0.80F, 1.00F, 1.00F,
            0.0F, 1.0F,
            Behavior.PIERCE),

    /** Arpon: cuerda visible; trae al blanco y agachado te lleva a vos contra un bloque. (o_o) */
    ARPON("arpon", 0x2E9E8F,
            0.70F, 0.95F, 1.00F, 0.667F,
            0.0F, 1.0F,
            Behavior.PULL),

    /** Detonante: explosion en area; +25% dano y al tirador lo empuja si esta cerca. (o_o) */
    DETONANTE("detonante", 0xC4462E,
            1.25F, 0.75F, 1.00F, 1.25F,
            0.0F, 1.0F,
            Behavior.EXPLOSIVE),

    /** Sigilo: sin ruido ni estela, emboscada y bonos por disparar agachado. */
    SIGILO("sigilo", 0x6E5A8A,
            0.90F, 1.00F, 0.87F, 1.00F,
            0.0F, 1.0F,
            Behavior.SILENT),

    /** Rebote: rebota en bloques y salta entre entidades heredando la velocidad; -30% alcance. (o_o) */
    REBOTE("rebote", 0x4C8DFF,
            0.85F, 0.70F, 1.15F / 1.20F, 1.00F,
            0.0F, 1.0F,
            Behavior.BOUNCE),

    /** Carnada de Invocador: una ola de Evoker Fangs que no dana al tirador y lo cura. */
    CARNADA("carnada", 0x3FA34D,
            0.40F, 0.80F, 1.00F, 1.00F,
            0.0F, 1.0F,
            Behavior.FANGS),

    /** Cepo: clava al objetivo y luego lo frena; lento de recargar y de alcance corto. */
    CEPO("cepo", 0xB87333,
            0.75F, 0.85F, 1.30F, 1.00F,
            0.0F, 1.0F,
            Behavior.SHACKLE),

    /** Senuelo: llama a los animales de caza a un punto; grande el radio. */
    SENUELO("senuelo", 0xC2A34A,
            0.80F, 1.00F, 1.00F, 1.00F,
            0.0F, 1.0F,
            Behavior.LURE),

    /** Totem: matar con la ballesta puede soltar un totem flotante de Resistencia y Prisa. */
    TOTEM("totem", 0xFFD84A,
            1.00F, 1.00F, 1.00F, 1.00F,
            0.0F, 1.0F,
            Behavior.TOTEM);

    /** Las marcas de comportamiento que cada fila enciende. (o_o) */
    public enum Behavior {
        REPETITION, PIERCE, PULL, EXPLOSIVE, SILENT, BOUNCE, FANGS, SHACKLE, LURE, TOTEM
    }

    /** Los diez que se pueden encontrar. {@link #NONE} es el "sin modulo" de la ballesta. */
    public static final List<CrossbowModule> DROPS = List.of(
            REPETICION, PERNO_PESADO, ARPON, DETONANTE, SIGILO,
            REBOTE, CARNADA, CEPO, SENUELO, TOTEM);

    private final String id;
    private final int tint;
    private final float damage;
    private final float speed;
    private final float charge;
    private final float durability;
    private final float spread;
    private final float inaccuracy;
    private final EnumSet<Behavior> behaviors;

    CrossbowModule(String id, int tint, float damage, float speed, float charge, float durability,
                   float spread, float inaccuracy, Behavior... behaviors) {
        this.id = id;
        this.tint = tint;
        this.damage = damage;
        this.speed = speed;
        this.charge = charge;
        this.durability = durability;
        this.spread = spread;
        this.inaccuracy = inaccuracy;
        this.behaviors = behaviors.length == 0
                ? EnumSet.noneOf(Behavior.class)
                : EnumSet.of(behaviors[0], behaviors);
    }

    private boolean has(Behavior behavior) {
        return behaviors.contains(behavior);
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

    /** Perforacion base (nivel 0). El Perno Pesado la escala con la plantilla. (o_o) */
    public int pierce() {
        return has(Behavior.PIERCE) ? 2 : 0;
    }

    /** Pernos por carga a nivel 0. La Repeticion escala con la plantilla. (^_^) */
    public int bolts() {
        return has(Behavior.REPETITION) ? 2 : 1;
    }

    /** Grados de apertura entre los pernos de una rafaga. Los pernos ahora van en fila. (o_o) */
    public float spread() {
        return spread;
    }

    /** El {@code inaccuracy} del disparo. Cero es "va exactamente donde apuntas". (o_o) */
    public float inaccuracy() {
        return inaccuracy;
    }

    /** Sin sonido de disparo ni eventos: no despierta sensores de sculk. (o_o) */
    public boolean silent() {
        return has(Behavior.SILENT);
    }

    /** Estalla al impactar. */
    public boolean explosive() {
        return has(Behavior.EXPLOSIVE);
    }

    /** Se clava y tira del otro extremo de la cuerda. */
    public boolean pull() {
        return has(Behavior.PULL);
    }

    /** Dispara en rafaga secuencial cargando un solo perno. (o_o) */
    public boolean repetition() {
        return has(Behavior.REPETITION);
    }

    /** Rebota en bloques y salta entre entidades. (o_o) */
    public boolean bounces() {
        return has(Behavior.BOUNCE);
    }

    /** Suelta una ola de Evoker Fangs al impactar. (o_o) */
    public boolean fangs() {
        return has(Behavior.FANGS);
    }

    /** Clava e inmoviliza al objetivo. (o_o) */
    public boolean shackle() {
        return has(Behavior.SHACKLE);
    }

    /** Atrae animales al punto de impacto. (o_o) */
    public boolean lure() {
        return has(Behavior.LURE);
    }

    /** Matar con este perno puede soltar un totem flotante. (o_o) */
    public boolean totem() {
        return has(Behavior.TOTEM);
    }

    /** El que se puede encontrar: los diez, nunca {@link #NONE}. (o_o) */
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
