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

    @ParameterizedTest(name = "{0}: aviso {1} + activo {2} + recuperacion {3} = {4} t, enfria {5}, apunta {6} t atras")
    @CsvSource({
            "SONIC_LANCE,     40, 20, 20,  80, 400,  2",
            "CLAW_SWEEP,      18, 12, 20,  50, 300,  6",
            "SCULK_TENDRILS,  20, 34, 20,  74, 300,  3",
            "SEISMIC_STOMP,   30, 20, 18,  68, 300,  0",
            "HORDE_CALL,      24,  0,  0,  24, 300,  0",
            "CHARGE,          18, 22, 30,  70, 360,  6",
            "SCULK_VOMIT,     26, 10, 20,  56, 300,  2",
    })
    @DisplayName("**todo ataque tiene aviso, efecto y recuperacion, y un enfriamiento de 15 a 20 s**")
    void everyAttackHasAReadableClock(WardenAttack attack, int telegraph, int active, int recovery,
                                      int total, int cooldown, int lag) {
        assertEquals(telegraph, attack.telegraphTicks(), "el aviso es lo que se esquiva");
        assertEquals(active, attack.activeTicks(), "el efecto es lo que se siente");
        assertEquals(recovery, attack.recoveryTicks(), "la recuperacion es el castigo del ataque");
        assertEquals(total, attack.totalTicks(), "el largo del ataque es la suma, y es lo que se guarda");
        assertEquals(cooldown, attack.cooldownTicks(), "el enfriamiento de esta habilidad");
        assertEquals(lag, attack.aimLagTicks(), "la punteria tiene que apuntar a la posicion vieja");
        // Un aviso de menos de medio segundo no se puede leer; uno de cero es una emboscada. (o_o)
        assertTrue(attack.telegraphTicks() >= 10, attack + " necesita un aviso legible");
        // Y la regla del jefe: ninguna habilidad puede volver antes de quince segundos. (o_o)
        assertTrue(attack.cooldownTicks() >= 300 && attack.cooldownTicks() <= 400,
                attack + " enfria en " + attack.cooldownTicks()
                        + " ticks: tiene que quedar entre 15 y 20 s");
    }

    @ParameterizedTest(name = "{0} a {1} bloques -> {2}")
    @CsvSource({
            // La lanza no tiene sentido a un bloque y no llega a treinta y tres. (o_o)
            "SONIC_LANCE,    2.0, false",
            "SONIC_LANCE,   10.0, true",
            "SONIC_LANCE,   25.0, true",
            "SONIC_LANCE,   33.0, false",
            // El pisoton a dieciocho bloques era el bug que se vio en el playtest. (o_o)
            "SEISMIC_STOMP, 18.0, false",
            "SEISMIC_STOMP,  4.0, true",
            "SEISMIC_STOMP, 12.5, true",
            "SEISMIC_STOMP, 13.5, false",
            // La garra y la embestida, en las dos puntas. (o_o)
            "CLAW_SWEEP,     0.5, true",
            "CLAW_SWEEP,     9.0, false",
            "CHARGE,         4.0, false",
            "CHARGE,        10.0, true",
            "SCULK_VOMIT,  4.0, true",
            // **Los zarcillos son la pared larga**: treinta bloques, y a un bloque no hay linea
            // que dibujar. El techo de enganche tiene que dejarlos llegar. (o_o)
            "SCULK_TENDRILS,  2.0, false",
            "SCULK_TENDRILS, 29.0, true",
            "SCULK_TENDRILS, 30.5, false",
    })
    @DisplayName("**cada ataque tiene una ventana de distancia**: ni de pecho ni al aire")
    void everyAttackHasAWindow(WardenAttack attack, double distance, boolean fits) {
        assertEquals(fits, attack.fits(distance, DESIGN),
                attack + " a " + distance + " bloques con la ventana de diseno");
    }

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
    @DisplayName("**fuera de la ventana de enganche el Warden no tira nada**, y a treinta y seis bloques no llega ninguno")
    void outsideTheEngagementWindowThereIsNoAttack() {
        assertTrue(WardenRules.canAttack(1.0F, 12.0D, DESIGN, ALL),
                "a doce bloques hay con que pelear");
        assertFalse(WardenRules.canAttack(1.0F, 36.0D, DESIGN, ALL),
                "a treinta y seis no hay ninguno que llegue");
        assertEquals(WardenAttack.NONE, WardenRules.pickAttack(1.0F, 36.0D, 50, DESIGN, ALL),
                "el selector devuelve NONE cuando la distancia no da");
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
