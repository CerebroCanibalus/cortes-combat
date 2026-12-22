package com.cortes.combat.guard;

import com.cortes.combat.core.weapon.HandPolicy;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Escudo en la offhand + espada en la mainhand: los puntos de guardia se suman. (o_o)
 */
class GuardCombineTest {

@ParameterizedTest(name = "escudo {0} + espada {1} -> {2}")
    @CsvSource({
            "3, 1, 4", // el caso del pedido: escudo (3) + espada (1) = 4
            "3, 0, 3", // escudo con algo sin guardia: 3
            "0, 1, 1", // espada sola: 1
            "3, 2, 5", // una espada con guardia de dos puntos (componente/pack) suma igual
            "-1, 1, 1", // un negativo no resta
    })
    @DisplayName("los puntos de escudo y espada se suman")
    void thePointsAddUp(int shield, int sword, int expected) {
        assertEquals(expected, GuardRules.combinedGuardPoints(shield, sword));
    }

@Test
    @DisplayName("el escudo en la offhand cubre con cualquier cosa en la main")
    void aShieldInTheOffhandAlwaysCovers() {
        String stats = SourceCode.strip(Path.of("src", "main", "java", "com", "cortes", "combat",
                "guard", "GuardStats.java")).replaceAll("\\s+", "");
        int shield = stats.indexOf("returnwithPartner(off,main)");
        int rule = stats.indexOf("if(!offhandMayBlock(main))");
        assertTrue(shield >= 0, "el escudo de la offhand tiene que devolver su guardia con la main que sea");
        assertTrue(rule > shield,
                "el escudo de la offhand se decide ANTES de la regla de la mano principal");
        assertTrue(stats.contains("withPartner(chosen,partner)"),
                "el escudo en la main tambien suma la espada de la offhand");
    }
}
