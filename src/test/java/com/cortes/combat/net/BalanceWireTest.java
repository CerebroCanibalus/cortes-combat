package com.cortes.combat.net;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.support.SourceCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

/**
 * El balance que viaja <b>no puede inventar un segundo cono</b>. (o_o)
 *
 * <p><b>El bug que costo tres rondas de playtest.</b> {@code WeaponStats#shotReach()} es un
 * accessor con fallback: si el arma no tiene cono propio devuelve el de melee, porque un sitio de
 * dibujo quiere una respuesta usable. Mandar <em>ese</em> accessor por la red le dice al cliente
 * que cada arma tiene un segundo cono con el alcance que tenia en el instante de la pregunta, y
 * {@code displayedReach()} lo prefiere -- asi que el marcador de la alabarda se quedaba clavado en
 * el alcance del corte mientras el arma pegaba con el de la lanza.</p>
 *
 * <p>El guard mira la FORMA: el mensaje pregunta por el cono declarado, y no por el que completa
 * el fallback. Una fuente que nombre el accessor aca es el bug otra vez.</p>
 */
class BalanceWireTest {

    @Test
    @DisplayName("el balance que viaja declara el segundo cono o NONE, nunca el fallback de melee")
    void theWireCarriesTheDeclaredShotCone() {
        String answers = SourceCode.strip(
                Path.of("src/main/java/com/cortes/combat/net/BalanceAnswers.java"));
        assertTrue(answers.contains("declaredShotReach("),
                "**el mensaje tiene que preguntar el cono DECLARADO**: el accessor devuelve el de "
                        + "melee cuando el arma no tiene uno, y el cliente lo toma como propio");
        assertFalse(answers.contains("stats.shotReach("),
                "**y no el accessor con fallback**: eso convierte a cada arma en 'tiene segundo "
                        + "cono' y congela el marcador en el alcance de ese instante");
    }
}
