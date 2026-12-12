package com.cortes.combat.boss;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El puntaje y el lock: <b>la mascota puede robar, el jefe no duda y no es metronomo</b>. (o_o)
 */
class TargetScoreTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID PET = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private static ThreatEntry entry(UUID id, ThreatKind kind, int threat, long lastDamage,
                                     double distance, boolean visible) {
        return new ThreatEntry(id, kind, kind == ThreatKind.PET ? PLAYER : null, threat, lastDamage,
                0L, distance, visible);
    }

    @ParameterizedTest(name = "mascota {0} vs jugador {1} -> {2}")
    @CsvSource({
            "60, 20, pet",
            // Con la misma amenaza gana el jugador por el sesgo de tipo. (o_o)
            "30, 30, player",
            "10, 20, player",
    })
    @DisplayName("**una mascota que pega fuerte le roba el target a un jugador**")
    void petCanStealWithEnoughThreat(int petThreat, int playerThreat, String expected) {
        ThreatEntry pet = entry(PET, ThreatKind.PET, petThreat, 0L, 5.0D, true);
        ThreatEntry player = entry(PLAYER, ThreatKind.PLAYER, playerThreat, 0L, 5.0D, true);
        double petScore = TargetScore.score(pet, 1000L, 32.0D, TargetScore.Weights.DEFAULT);
        double playerScore = TargetScore.score(player, 1000L, 32.0D, TargetScore.Weights.DEFAULT);
        assertEquals(expected, petScore > playerScore ? "pet" : "player");
    }

    @ParameterizedTest(name = "actual {0}, retador {1} -> cambia {2}")
    @CsvSource({"100, 124, false", "100, 125, false", "100, 126, true", "0, 5, false",
            "0, 6, true"})
    @DisplayName("**cambiar de target pide superar el margen y el piso**")
    void switchNeedsAMargin(double current, double challenger, boolean expected) {
        assertEquals(expected, TargetScore.shouldSwitch(current, challenger, 0.20D, 5.0D),
                "shouldSwitch con esos numeros");
    }

    @ParameterizedTest(name = "roll {0} -> {1} ticks")
    @CsvSource({"0.0, 60", "0.25, 80", "0.5, 100", "1.0, 140"})
    @DisplayName("**el lock dura lo que dice el sorteo, entre el minimo y el maximo**")
    void lockDependsOnTheRoll(double roll, int expected) {
        assertEquals(expected, TargetLock.ticks(60, 140, roll), "ticks del lock");
    }

    @Test
    @DisplayName("**el temblor es reproducible, acotado y distinto por entidad**")
    void jitterIsDeterministicAndBounded() {
        double a = TargetScore.jitter(7L, PLAYER, 3L, 0.03D);
        double b = TargetScore.jitter(7L, PLAYER, 3L, 0.03D);
        assertEquals(a, b, 0.0D, "misma semilla, entidad y ventana: mismo temblor");
        assertTrue(Math.abs(a) <= 0.03D + 1.0E-9D, "el temblor no se sale de la amplitud");
        assertNotEquals(a, TargetScore.jitter(7L, PET, 3L, 0.03D),
                "otra entidad, otro temblor");
        assertNotEquals(a, TargetScore.jitter(7L, PLAYER, 4L, 0.03D),
                "otra ventana, otro temblor");
        assertTrue(TargetLock.locked(new TargetLock.Lock(PLAYER, 100L), 99L), "antes del vencimiento");
        assertFalse(TargetLock.locked(new TargetLock.Lock(PLAYER, 100L), 100L), "al vencer se suelta");
    }
}
