package com.cortes.combat.ranged;

/**
 * Con una ballesta en cada mano, <b>que hace el boton derecho</b>.
 *
 * <h2>El pedido, literal</h2>
 *
 * <p>"Se puede recargar una detras de otra, la mainhand siempre lleva prioridad." Vanilla sola no
 * lo hace: su {@code startUseItem} recorre las manos y la main gana mientras pueda hacer algo, asi
 * que la de la izquierda no se carga nunca. Esta tabla es el reparto. (o_o)</p>
 *
 * <h2>La regla, en orden</h2>
 *
 * <ol>
 *   <li><b>Agachado se dispara UNO.</b> Agacharse es apuntar: el jugador quiere el tiro, no la
 *       recarga. Sale la main si esta cargada, si no la off, y si no hay nada cargado se carga
 *       igual -- la unica accion honesta cuando no hay perno en la recamara. (o_o)</li>
 *   <li><b>Las dos cargadas disparan las dos.</b> Es el sentido del par: dos pistolas, un
 *       click, los dos pernos. (^_^)</li>
 *   <li><b>Recargar gana al disparo cuando la otra mano puede cargar.</b> Si solo una esta
 *       cargada y la otra tiene pernos, el boton carga la vacia en vez de gastar la llena. Es el
 *       pedido textual: "prioridad para recargar con click derecho en vez de disparar si solo se
 *       tiene una". (o_o)</li>
 *   <li><b>La que esta cargada y no tiene con quien turnarse dispara.</b> Una sola ballesta se
 *       comporta como la de siempre. (o_o)</li>
 *   <li><b>Nadie cargado: carga la main, y la off cuando la main ya no puede.</b> Es lo que hace
 *       que sostener el boton recorra las dos sin que el jugador sepa que hay una tabla. (mu)</li>
 * </ol>
 *
 * <p><b>Sin estado.</b> La version anterior llevaba un turno para alternar las cargas; con la
 * prioridad de recarga el turno sobra: la main se carga primero y la off se carga cuando la main
 * ya esta llena. Menos estado es una cosa menos que puede desincronizarse. (o_o)</p>
 *
 * <p>Puro: la tabla se camina en una JVM pelada. La parte que toca el juego -- leer las dos manos
 * y llamar al disparo -- vive en {@code client.CrossbowDuel}. (mu)</p>
 */
public final class CrossbowDuelRules {

    /** Lo que la apretada va a hacer. (o_o) */
    public enum Action {
        /** Dispara la main. */
        FIRE_MAIN,
        /** Dispara la off. */
        FIRE_OFF,
        /** Dispara las dos a la vez. (^_^) */
        FIRE_BOTH,
        /** Carga la main. */
        LOAD_MAIN,
        /** Carga la off. */
        LOAD_OFF,
        /** No hay nada que hacer: el boton es de vanilla. (o_o) */
        NONE
    }

    private CrossbowDuelRules() {
    }

    /**
     * Que hace el boton derecho esta vez.
     *
     * @param mainCrossbow si la main tiene una ballesta
     * @param mainLoaded   si la de la main esta cargada
     * @param mainAmmo     si la de la main tiene pernos para cargarse
     * @param offCrossbow  si la off tiene una ballesta
     * @param offLoaded    si la de la off esta cargada
     * @param offAmmo      si la de la off tiene pernos para cargarse
     * @param sneaking     si el jugador esta agachado
     */
    public static Action decide(boolean mainCrossbow, boolean mainLoaded, boolean mainAmmo,
                                boolean offCrossbow, boolean offLoaded, boolean offAmmo,
                                boolean sneaking) {
        if (sneaking) {
            // **Agachado se dispara, y se dispara uno.** La mira se enciende agachado (ver
            // `ProjectilePreview`), asi que el boton acompania: un tiro, no la recarga. (o_o)
            if (mainCrossbow && mainLoaded) {
                return Action.FIRE_MAIN;
            }
            if (offCrossbow && offLoaded) {
                return Action.FIRE_OFF;
            }
        } else if (mainCrossbow && mainLoaded && offCrossbow && offLoaded) {
            // **Las dos listas salen juntas.** Es la fantasia del par y el pedido 8. (^_^)
            return Action.FIRE_BOTH;
        }
        // **Recargar antes que disparar cuando la otra mano puede cargar.** Si solo una esta
        // llena, gastarla deja al jugador con una pistola vacia en la otra: el boton carga la
        // vacia y el disparo llega cuando las dos estan listas. (o_o)
        if (mainCrossbow && mainLoaded && offCrossbow && !offLoaded && offAmmo) {
            return Action.LOAD_OFF;
        }
        if (offCrossbow && offLoaded && mainCrossbow && !mainLoaded && mainAmmo) {
            return Action.LOAD_MAIN;
        }
        // **La que esta llena dispara si la otra no puede cargarse.** No hay nada que recargar y
        // guardar el perno no es una accion. (o_o)
        if (mainCrossbow && mainLoaded) {
            return Action.FIRE_MAIN;
        }
        if (offCrossbow && offLoaded) {
            return Action.FIRE_OFF;
        }
        // **Nadie cargado: la main primero.** Es el ritmo de dos pistolas sin turno. (mu)
        if (mainCrossbow && !mainLoaded && mainAmmo) {
            return Action.LOAD_MAIN;
        }
        if (offCrossbow && !offLoaded && offAmmo) {
            return Action.LOAD_OFF;
        }
        return Action.NONE;
    }
}
