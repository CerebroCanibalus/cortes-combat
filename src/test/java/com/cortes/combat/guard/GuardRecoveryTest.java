package com.cortes.combat.guard;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los buffs de recuperacion de la guardia: escudo x1,5 y +5% por tier de espada. (o_o)
 */
class GuardRecoveryTest {

    @ParameterizedTest(name = "escudo {0} espada {1} tier {2} -> x{3}")
    @CsvSource({
            "true,  false, 0.0, 1.5",   // escudo solo: 50% mas rapido
            "true,  true,  0.0, 1.575", // escudo + espada de madera (+5%)
            "true,  true,  1.0, 1.65",  // escudo + espada de piedra (+10%)
            "true,  true,  2.0, 1.725", // escudo + espada de hierro (+15%)
            "true,  true,  4.0, 1.875", // escudo + espada de netherite (+25%)
            "false, true,  0.0, 1.05",  // espada sola, su guardia: +5% por su tier
            "false, true,  4.0, 1.25",  // espada de netherite sola: +25%
            "false, false, 0.0, 1.0",   // sin escudo ni espada: sin cambio
    })
    @DisplayName("la velocidad de recuperacion escala con el escudo y el tier de la espada")
    void theSpeedupFollowsTheShieldAndTheSwordTier(boolean shield, boolean sword,
                                                   float tierBonus, float expected) {
        assertEquals(expected, GuardRules.recoverySpeedup(shield, sword, tierBonus), 1.0E-5F);
    }

    @ParameterizedTest(name = "40 ticks / x{0} -> {1}")
    @CsvSource({
            "1.0, 40",
            "1.5, 27",
            "1.575, 25",
            "1.725, 23",
            "1.875, 21",
            "1.25, 32",
    })
    @DisplayName("el intervalo de recuperacion es el de base dividido por el multiplicador")
    void theIntervalIsTheBaseDividedByTheSpeedup(float speedup, int expected) {
        assertEquals(expected, GuardRules.recoveryTicks(40, speedup));
        assertEquals(0, GuardRules.recoveryTicks(0, speedup));
    }

    @Test
    @DisplayName("las dos patas cobran el intervalo con buff al bloquear, romper y tickear")
    void bothLegsUseTheBuffedInterval() {
        for (String leg : new String[]{"main", "v120"}) {
            String handler = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "guard", "GuardHandler.java")).replaceAll("\\s+", "");
            assertTrue(handler.contains("regenTicks(Playerplayer,GuardStats.Resolvedguard)"),
                    leg + ": falta el helper");
            assertTrue(handler.contains("SwordItem"), leg + ": no busca la espada por tier");
            assertTrue(handler.contains("WeaponProfile.SWORD"), leg + ": confundiria espada con otra arma");
            assertTrue(handler.contains("state.block(regenTicks(player,guard),cost)"),
                    leg + ": el bloqueo no cobra el intervalo con buff");
            assertTrue(handler.contains("breakGuard(regenTicks(player,guard))"),
                    leg + ": romper la guardia no cobra el intervalo con buff");

            String ticker = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "attack", "CombatTicker.java")).replaceAll("\\s+", "");
            assertTrue(ticker.contains("GuardHandler.regenTicks(player,resolved)"),
                    leg + ": el tick de la guardia no usa el intervalo con buff");
        }
    }
}
