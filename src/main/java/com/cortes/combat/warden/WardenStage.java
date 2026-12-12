package com.cortes.combat.warden;

/**
 * Las dos mitades del Warden reworkeado. (o_o)
 *
 * <p><b>Dos y no cuatro, y abiertas por un solo evento.</b> El plan viejo tenia cuatro fases por
 * vida; este tiene dos porque la vida ya no reparte el comportamiento: la primera mitad es un juego
 * del gato y el raton (el Warden escucha y sus criaturas hacen ruido) y la segunda empieza cuando el
 * aggro llega al tope. La vida reparte los ATAQUES dentro de la segunda, no la fase. (^_^)</p>
 */
public enum WardenStage {

    /** El escondite: el Warden esta ciego, sus criaturas rondan y el jugador maneja el ruido. (o_o) */
    HIDING,

    /** La pelea de desgaste: el Warden se agota y el jugador huye hasta que queda expuesto. (o_o) */
    BOSS
}
