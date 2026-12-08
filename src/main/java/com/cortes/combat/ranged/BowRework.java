package com.cortes.combat.ranged;

import com.cortes.combat.config.ServerConfig;

/**
 * <b>La puerta</b> por la que el arco pregunta su config.
 *
 * <p><b>Un solo lugar, y el mismo en las dos patas.</b> El server la lee de su archivo y el
 * cliente del suyo: los dos son la spec de SERVER, que Forge carga en ambos lados. Eso alcanza
 * para el unico jugador que hay en un singleplayer (el archivo es el mismo) y deja una deuda
 * escrita para un server con numeros propios: la cuerda y el freno del cliente usarian los suyos
 * mientras el server cobra los de el. La ronda de las armas a distancia, cuando exista el esquema
 * de su balance, es la que cierra eso con un mensaje propio. (o_o)</p>
 *
 * <p>No es un dato de gameplay mutable: es "lo que dice el archivo", y por eso no va en un
 * attachment.</p>
 */
public final class BowRework {

    private BowRework() {
    }

    /** Los numeros del arco, ya resueltos contra la config. */
    public static BowTuning tuning() {
        return ServerConfig.bowTuning();
    }
}
