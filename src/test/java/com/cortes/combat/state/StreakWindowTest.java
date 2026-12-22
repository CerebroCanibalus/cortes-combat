package com.cortes.combat.state;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La ventana de la cadena del martillo, y por qué es un campo del estado.
 *
 * <h2>La invariante que este archivo existe para fijar</h2>
 *
 * <p><b>La ventana viaja con la cadena, no con el arma.</b> Ritmo de Hierro la alarga, y el número
 * se decide cuando aterriza el primer golpe: a partir de ahí el estado es el que dice cuándo se
 * rompe la cadena. Si se leyera del ítem en cada tick, cambiar de martillo a mitad de cadena
 * colapsaría una cadena que ya venía legal -- la misma forma que el proyecto ya corrigió una vez,
 * con el material del lunge.</p>
 *
 * <p>Y la segunda mitad, que es el efecto que el jugador compra: <b>un golpe en el tick 90 sostiene
 * la cadena con la ventana de 104 y no con la de 64.</b> Eso es el encantamiento, y sin esto sería
 * un número en una tabla sin nada que lo sintiera.</p>
 */
class StreakWindowTest {

@Test
    @DisplayName("sin encantamiento la cadena se rompe a los sesenta y cuatro ticks")
    void theBaseWindow() {
        StreakState streak = StreakState.EMPTY.onHit(StreakState.WINDOW_TICKS);
        assertTrue(streak.isActive(), "recien golpeado, la cadena esta viva");

        for (int i = 0; i < StreakState.WINDOW_TICKS - 1; i++) {
            streak = streak.tick();
        }
        assertTrue(streak.isActive(), "en el tick 79 todavia encadena");

        streak = streak.tick();
        assertFalse(streak.isActive(), "y en el 64 se rompio: la cadena volvio a cero");
    }

@Test
    @DisplayName("**Ritmo de Hierro II sostiene la cadena donde la de diseno ya se rompio**")
    void theLongerWindowKeepsTheChainAlive() {
        int longer = 104;
        StreakState enchanted = StreakState.EMPTY.onHit(longer);
        for (int i = 0; i < StreakState.WINDOW_TICKS; i++) {
            enchanted = enchanted.tick();
        }
        assertTrue(enchanted.isActive(),
                "en el tick 64 la cadena CON el encantamiento sigue viva: es exactamente lo que el "
                        + "jugador compro, y el numero que hay que medir en playtest");
        assertEquals(1, enchanted.hits(), "y no perdio golpes por el camino");

        StreakState plain = StreakState.EMPTY.onHit(StreakState.WINDOW_TICKS);
        for (int i = 0; i < StreakState.WINDOW_TICKS; i++) {
            plain = plain.tick();
        }
        assertFalse(plain.isActive(), "y la misma cuenta sin el encantamiento la rompe");
    }
}
