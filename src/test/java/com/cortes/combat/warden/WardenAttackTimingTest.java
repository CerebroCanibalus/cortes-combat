package com.cortes.combat.warden;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El reloj de los ocho ataques, su ventana de distancia, su enfriamiento y el descanso entre uno y
 * otro, sin mundo. (o_o)
 *
 * <p>Separado de {@code WardenRulesTest} a proposito: ese cuida las curvas de aggro y fatiga, este
 * cuida la tabla de {@link WardenAttack}. Son dos hechos distintos y mezclarlos haria un archivo que
 * nadie sabe donde mirar cuando cambia un ataque. (o_o)</p>
 */
class WardenAttackTimingTest {

private static final WardenTuning DESIGN = WardenTuning.DESIGN;

/** Todas las habilidades disponibles: la mascara con los nueve bits prendidos. (o_o) */
    private static final int ALL = 0x1FF;

@Test
    @DisplayName("**el descanso baja con la vida, y NONE no es un ataque**")
    void theRestShrinksAsTheWardenDies() {
        assertEquals(DESIGN.attackCooldownFullTicks(), WardenRules.attackCooldown(1.0F, DESIGN),
                "lleno descansa el maximo");
        assertEquals(DESIGN.attackCooldownLowTicks(), WardenRules.attackCooldown(0.0F, DESIGN),
                "casi muerto descansa el minimo");
        int high = WardenRules.attackCooldown(0.9F, DESIGN);
        int low = WardenRules.attackCooldown(0.2F, DESIGN);
        assertTrue(low < high, "la escalada es menos silencio, no mas dano");

        assertEquals(0, WardenAttack.NONE.totalTicks(), "no hay ataque en curso");
        assertTrue(!WardenAttack.NONE.unlockedAt(0.0F), "NONE nunca se desbloquea");
    }

@Test
    @DisplayName("**una habilidad enfriando no sale**, aunque este desbloqueada y llegue")
    void aCoolingAbilityNeverComesOut() {
        int withoutLance = ALL & ~WardenAttack.SONIC_LANCE.bit();
        for (int roll = 0; roll < 100; roll++) {
            assertNotEquals(WardenAttack.SONIC_LANCE,
                    WardenRules.pickAttack(1.0F, 10.0D, roll, DESIGN, withoutLance),
                    "la lanza esta enfriando y el selector la devolvio igual");
        }
        // Y si no queda ninguna, no hay ataque: el motor lo lee como "esperar". (o_o)
        assertEquals(WardenAttack.NONE, WardenRules.pickAttack(1.0F, 10.0D, 50, DESIGN, 0),
                "sin habilidades disponibles el selector no puede inventar una");
        assertFalse(WardenRules.canAttack(1.0F, 10.0D, DESIGN, 0),
                "ni dice que se puede atacar");
    }
}
