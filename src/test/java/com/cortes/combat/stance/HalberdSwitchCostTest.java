package com.cortes.combat.stance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

/**
 * El cambio de postura <b>no es gratis</b>, y que se cobre tiene que estar cableado. (o_o)
 *
 * <p>El coste son tres piezas en tres sitios: el handler del server arranca la ventana
 * ({@code StanceSwitch.begin}), el ticker del server retira la lentitud cuando cierra
 * ({@code StanceSwitch.tick}) y el cliente predice el bloqueo para no dibujar un golpe que el
 * server rechaza ({@code SwingInputHandler#blockAttacks}). El proyecto ya pago varias veces que
 * una pieza exista y no la llame nadie, asi que esto mira las tres puertas.</p>
 */
class HalberdSwitchCostTest {

    private static String code(String path) {
        return SourceCode.strip(Path.of(path));
    }

    @Test
    @DisplayName("el cambio de postura frena 32% por 8 ticks y bloquea el ataque en las tres puertas")
    void theSwitchIsPaidEverywhere() {
        assertEquals(8, StanceSwitch.TICKS, "la ventana del cambio, en ticks");
        assertEquals(0.32F, StanceSwitch.SLOW, 1.0E-6F, "el 32% de freno");

        assertTrue(code("src/main/java/com/cortes/combat/stance/StanceHandler.java")
                        .contains("StanceSwitch.begin("),
                "**el cambio no cobra nada**: sin begin() no hay freno ni bloqueo");
        assertTrue(code("src/main/java/com/cortes/combat/attack/CombatTicker.java")
                        .contains("StanceSwitch.tick("),
                "**el freno no se retira**: sin tick() el jugador queda lento para siempre");
        assertTrue(code("src/main/java/com/cortes/combat/client/SpecialInputHandler.java")
                        .contains("blockAttacks("),
                "el cliente tiene que predecir el bloqueo, o dibuja un golpe que el server rechaza");
    }
}
