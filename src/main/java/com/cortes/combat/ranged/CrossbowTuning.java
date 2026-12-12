package com.cortes.combat.ranged;

/**
 * Los cuatro numeros de la ballesta, tal como los declara la config.
 *
 * <p><b>El mismo molde que {@link BowTuning}, y por la misma razon.</b> Los numeros se leen juntos,
 * los usa el servidor y los dibuja el cliente, y "rework apagado" tiene que devolver exactamente
 * los de vanilla en todas las puertas. Un record con un {@code enabled} adentro es un solo lugar
 * donde olvidarse. (o_o)</p>
 *
 * <h2>Que es cada numero</h2>
 *
 * <ul>
 *   <li>{@code chargeTicks} -- ticks de carga hasta el disparo (vanilla 25).</li>
 *   <li>{@code boltSpeed} -- velocidad del perno, en bloques por tick (vanilla 3.15). <b>Es el
 *       alcance</b>: el perno cae igual que una flecha, asi que el unico numero que decide hasta
 *       donde llega es este.</li>
 *   <li>{@code boltDamage} -- dano del perno <b>a quemarropa</b> (vanilla 6.3). El dano de un
 *       proyectil es {@code velocidad * dano base}, asi que este es el producto, no el factor: el
 *       mixin divide por la velocidad para que lo que se pide sea lo que pega. (^_^)</li>
 *   <li>{@code moveFactor} -- freno mientras se carga. La ballesta de diseno <b>no frena</b>
 *       (1.0); vanilla frena x0.2 con cualquier item en uso.</li>
 * </ul>
 */
public record CrossbowTuning(boolean enabled, int chargeTicks, float boltSpeed, float boltDamage,
                             float moveFactor) {

    /** Los de vanilla, para cuando el rework esta apagado. (o_o) */
    public static final CrossbowTuning VANILLA =
            new CrossbowTuning(false, 25, 3.15F, 6.3F, 0.2F);

    /**
     * Los de partida del diseno ({@code docs/ranged-design.md} 12), con la correccion del
     * playtest del 2026-12-08.
     *
     * <p><b>La velocidad baja otro 30 %, y con ella el alcance.</b> 2.7 ya era un alcance de
     * pistola y siguio pareciendo largo en la mano; como la velocidad ES el alcance, 1.89 es
     * exactamente el 70 % de lo que llegaba. <b>El dano a quemarropa no se toco</b>: lo que se
     * acorto es hasta donde llega, no lo que pega cuando llega. (o_o)</p>
     */
    public static final CrossbowTuning DESIGN =
            new CrossbowTuning(true, 15, 1.89F, 8.7F, 1.0F);

    public CrossbowTuning {
        // **Cero ticks de carga divide por cero en la curva de la recarga.** El TOML limita, pero
        // el record es lo que usan las dos patas y el fallback. (o_o)
        chargeTicks = Math.max(1, chargeTicks);
    }
}
