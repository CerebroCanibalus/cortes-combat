package com.cortes.combat.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El reloj del golpe sonico: cinco de carga, cinco de haz y treinta de castigo.
 *
 * <p>Puro: corre en JVM pelada, sin Minecraft. (^_^)</p>
 */
class WardenSonicTest {

/**
     * El haz pega exactamente veinte veces, y esa cuenta es el dano total.
     *
     * <p>Un pulso cada cinco ticks durante cien ticks son veinte; si el reloj se comiera el primer
     * pulso (el tick cero) o el ultimo, el numero de la config dejaria de ser un veinteavo del
     * total y el balance entero quedaria mintiendo. (o_o)</p>
     */
    @Test
    void theBeamPulsesExactlyTwentyTimes() {
        WardenSonic state = new WardenSonic(WardenSonic.Phase.FIRING, 0);
        int pulses = 0;
        for (int tick = 0; tick < WardenSonic.BEAM_TICKS; tick++) {
            if (state.pulsesThisTick()) {
                pulses++;
            }
            state = state.tick();
        }
        assertEquals(20, pulses, "pulsos del haz");
        assertEquals(WardenSonic.Phase.COOLDOWN, state.phase(), "el haz termina en castigo");
        assertEquals(WardenSonic.COOLDOWN_TICKS, state.ticks(), "castigo entero");
    }

/**
     * La habilidad no se puede abrir mientras se enfria, ni dos veces.
     *
     * <p>El unico estado del que se puede arrancar es {@code IDLE}; el resto devuelve el MISMO
     * objeto, que es lo que hace que el ticker pueda comparar identidad y no mandar un paquete por
     * una carga que no empezo. (^_^)</p>
     */
    @Test
    void startingIsOnlyPossibleFromIdle() {
        assertTrue(WardenSonic.IDLE.started().charging(), "desde IDLE arranca");
        assertSame(WardenSonic.IDLE, WardenSonic.IDLE.cancelled(), "cancelar IDLE no cambia nada");
        WardenSonic cooling = new WardenSonic(WardenSonic.Phase.COOLDOWN, 600);
        assertSame(cooling, cooling.started(), "el castigo no se puede saltear");
        assertFalse(cooling.ready(), "enfriando no esta listo");
    }
}
