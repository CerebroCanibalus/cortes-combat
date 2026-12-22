package com.cortes.combat.attack;

import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El duelo no carga, y la respuesta no se escribe cuatro veces.
 *
 * <h2>Por que un guard de fuente</h2>
 *
 * <p>Porque el defecto que cierra no se ve en el codigo: los cuatro caminos de la carga (el dano
 * del server, el ratio que se sincroniza, la prediccion de la main y la de la offhand) son
 * correctos <b>por separado</b> y se contradicen entre si. El jugador ve una barra que se llena y
 * pega plano, o al reves, y desde una captura no se puede decir cual de los cuatro miente.</p>
 *
 * <p><b>La fuente se lee SIN comentarios</b> ({@link SourceCode#strip}): este proyecto ya pago
 * tres veces por un guard que encuentra su propia explicacion.</p>
 */
class DuelChargeTest {

private static final Path SRC = Path.of("src", "main", "java", "com", "cortes", "combat");

private static String code(String relative) {
        Path file = SRC.resolve(relative);
        assertTrue(Files.isRegularFile(file), "missing: " + file);
        return SourceCode.strip(file);
    }

@Test
    @DisplayName("the four charge paths ask the same door")
    void everyChargePathAsksTheSameDoor() {
        // El dano del server y el ratio que se sincroniza: los dos leen el perfil de la carga.
        assertTrue(code("attack/CombatEngine.java").contains("chargeFor("),
                "the server's damage has to ask the duel-aware charge, or a duel pays a charge "
                        + "bonus for a hold the design says cannot exist");
        assertTrue(code("net/ModNetworking.java").contains("chargeFor("),
                "the synced ratio is what draws the bar: if it skips the door the bar fills for "
                        + "a swing that will land flat");
        assertTrue(code("client/SwingInputHandler.java").contains("chargeFor("),
                "the main hand's prediction: the wind-up, the FOV and the bar all hang off it");
        assertTrue(code("client/OffhandSwing.java").contains("chargeFor("),
                "and the offhand's prediction, which is the other half of the same duel");
    }

@Test
    @DisplayName("the duel gate is written once, in the table")
    void theDuelGateIsWrittenOnce() {
        String rules = code("core/weapon/HandRules.java");
        assertTrue(rules.contains("public static boolean chargeAllowed("),
                "the rule lives in HandRules, which is pure and testable on a bare JVM");
        // Y nadie lo decide por su cuenta comparando políticas.
        for (String file : List.of("attack/CombatEngine.java", "client/SwingInputHandler.java",
                "client/OffhandSwing.java", "net/ModNetworking.java")) {
            assertFalse(code(file).contains("HandPolicy.DUAL"),
                    file + " decides the duel by comparing the policy: that is a second opinion "
                            + "about the table, and the table is written once");
        }
    }
}
