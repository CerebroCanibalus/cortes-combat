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
     * Las transiciones, una fila por frontera.
     *
     * <p>Las tres que importan son las tres que un off-by-one rompe: el ultimo tick de carga, el
     * ultimo del haz y el ultimo del castigo. Los valores del medio estan para que un reloj que no
     * avance no pase por casualidad. (o_o)</p>
     */
    @ParameterizedTest(name = "{0} {1} -> {2} {3}")
    @CsvSource({
            "IDLE,0,IDLE,0",
            "CHARGING,0,CHARGING,1",
            "CHARGING,98,CHARGING,99",
            "CHARGING,99,FIRING,0",
            "FIRING,0,FIRING,1",
            "FIRING,98,FIRING,99",
            "FIRING,99,COOLDOWN,600",
            "COOLDOWN,600,COOLDOWN,599",
            "COOLDOWN,1,IDLE,0",
    })
    void theClockAdvancesOnePhaseAtATime(WardenSonic.Phase from, int ticks,
                                         WardenSonic.Phase to, int nextTicks) {
        WardenSonic next = new WardenSonic(from, ticks).tick();
        assertEquals(to, next.phase(), "fase siguiente");
        assertEquals(nextTicks, next.ticks(), "contador siguiente");
    }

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
     * Soltar corta la carga y no corta el haz.
     *
     * <p>Es la mitad del diseno: la carga es un compromiso que se puede abandonar sin pagar, y el
     * haz es un ataque que ya se solto. (o_o)</p>
     */
    @ParameterizedTest(name = "soltar en {0} deja {1}")
    @CsvSource({
            "IDLE,IDLE",
            "CHARGING,IDLE",
            "FIRING,FIRING",
            "COOLDOWN,COOLDOWN",
    })
    void releasingOnlyCancelsTheCharge(WardenSonic.Phase from, WardenSonic.Phase expected) {
        assertEquals(expected, new WardenSonic(from, 40).cancelled().phase(), "fase al soltar");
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
