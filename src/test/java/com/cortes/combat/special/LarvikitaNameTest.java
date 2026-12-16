package com.cortes.combat.special;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** El nombre de la Larvikita: cada letra entre gris oscuro, rojo y naranja, suave e intermitente. (o_o) */
class LarvikitaNameTest {

    @ParameterizedTest
    @CsvSource({"0,0", "1,300", "2,600", "4,900", "9,1200"})
    @DisplayName("el color de una letra es un RGB valido y se repite al cerrar el ciclo")
    void everyLetterColorIsAValidRgb(int index, long millis) {
        int color = LarvikitaName.colorAt(index, millis);
        assertTrue(color >= 0 && color <= 0xFFFFFF, "RGB fuera de rango: " + color);
        assertEquals(color, LarvikitaName.colorAt(index, millis + LarvikitaName.PERIOD_MS),
                "el ciclo tiene que cerrar en el mismo color");
    }

    @Test
    @DisplayName("dos letras vecinas no van en fase y el texto devuelve un color por caracter")
    void adjacentLettersAreOutOfPhase() {
        assertNotEquals(LarvikitaName.colorAt(0, 456), LarvikitaName.colorAt(1, 456),
                "dos letras seguidas con el mismo color no se leen como un arcoiris");
        assertEquals(9, LarvikitaName.colors("Larvikita", 456).length);
    }
}
