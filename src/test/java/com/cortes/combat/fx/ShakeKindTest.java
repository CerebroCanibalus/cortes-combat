package com.cortes.combat.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.client.ShakePhase;

import org.junit.jupiter.api.Test;

/**
 * El balance de los temblores. Puro, así que corre en una JVM pelada.
 *
 * <p>Lo que estos tests defienden no es que un número sea bonito: es que <b>la tabla siga siendo la
 * respuesta a "¿cuánto sacude este juego?"</b>. Un temblor de cámara es un disparador de mareo, y
 * con siete fuentes repartidas por el código la única forma de auditarlo es que haya una lista y
 * que algo la mire.</p>
 */
class ShakeKindTest {

/** Y la nuke es la más grande, con la TNT de explosión común justo detrás. */
    @Test
    void nuclearIsTheLargest() {
        for (ShakeKind kind : ShakeKind.values()) {
            if (kind == ShakeKind.NUCLEAR) {
                continue;
            }
            assertTrue(kind.degrees() < ShakeKind.NUCLEAR.degrees(),
                    kind + " es mas grande que un reventon nuclear");
        }
        assertEquals(ShakeKind.NUCLEAR.degrees(), ShakeKind.largestDegrees(), 1.0e-6F,
                "largestDegrees no devuelve el mas grande");
        // Y una TNT común no le llega: la nuke tiene que ser MÁS que ella, que fue el pedido.
        assertTrue(ShakeKind.EXPLOSION.degrees() < ShakeKind.NUCLEAR.degrees(),
                "una TNT sacude tanto como una nuke");
    }

/**
     * <b>Y el alcance es lo que separa una nuke de una TNT, no sólo la amplitud.</b>
     *
     * <p>Es la mitad que faltaba del pedido: el cliente tenía el alcance escrito en una constante de
     * cuarenta bloques, así que ningún número llegaba lejos -- pasado el alcance el temblor no era
     * chico, era <b>cero</b>. "Mucho rango a la distancia" no se consigue con grados.</p>
     *
     * <p>Y el test fija las dos mitades: que la nuke llegue <b>mucho</b> más lejos, y que <b>nadie
     * más</b> tenga un alcance distinto sin motivo. Un dial suelto por impulso es exactamente la
     * forma en que "¿cuánto sacude esto?" deja de tener respuesta.</p>
     */
    @Test
    void theReachIsWhatSeparatesThem() {
        for (ShakeKind kind : ShakeKind.values()) {
            assertTrue(kind.reach() > 0.0F, kind + " no tiene alcance, asi que no se siente nunca");
        }
        assertTrue(ShakeKind.NUCLEAR.reach() > ShakeKind.EXPLOSION.reach() * 2.0F,
                "el alcance de la nuke (" + ShakeKind.NUCLEAR.reach()
                        + ") no es mucho mas que el de una TNT (" + ShakeKind.EXPLOSION.reach() + ")");
        for (ShakeKind kind : ShakeKind.values()) {
            if (kind == ShakeKind.NUCLEAR) {
                continue;
            }
            // **El rayo sonico es la otra excepcion y es mas CORTA, no mas larga.** Un rayo es un
            // cuerpo apuntando a otro: el que mira de lejos no tiene por que sentir nada, y el que
            // esta al lado si. La excepcion se nombra aca para que agregar un alcance distinto
            // siga costando tocar este test. (o_o)
            if (kind == ShakeKind.SONIC_BEAM) {
                assertTrue(kind.reach() < ShakeKind.EXPLOSION.reach(),
                        "el rayo sonico deberia sentirse mas cerca que un reventon comun");
                continue;
            }
            assertEquals(ShakeKind.EXPLOSION.reach(), kind.reach(), 1.0e-6F,
                    kind + " tiene un alcance distinto del comun sin razon");
        }
        // Y el alcance comun que usan los que traen su numero a mano es el mismo de la tabla: los
        // valores del enum no pueden referenciar una constante estatica, asi que el numero esta dos
        // veces y este es el guard que lo ata.
        assertEquals(ShakeKind.COMMON_REACH, ShakeKind.EXPLOSION.reach(), 1.0e-6F,
                "el alcance comun y el de la tabla se separaron");
    }
}
