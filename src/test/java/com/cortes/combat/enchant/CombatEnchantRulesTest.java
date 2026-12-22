package com.cortes.combat.enchant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los números de la tabla de encantamientos, en JVM pelada.
 *
 * <p>Lo que se afirma acá no son "los tres valores" sino la <b>forma</b>: que el nivel cero devuelve
 * el número de siempre (un encantamiento que cambiara algo sin estar es una tabla con un default
 * mentiroso), que subir de nivel siempre mueve el número para el lado que promete, y que ningún
 * nivel puede llevar un cooldown a cero -- el piso es lo que impide que un nivel fuera de rango
 * convierta un botón en gratis.</p>
 *
 * <p>Los valores van en tablas {@code @CsvSource} y las invariantes en métodos sueltos: el número
 * exacto es una fila, el "para qué sirve" es una aserción con nombre propio. (o_o)</p>
 */
class CombatEnchantRulesTest {

@Test
    @DisplayName("**la forma de los cooldowns**: subir de nivel baja, nunca llega a cero, el parry resta ticks")
    void theCooldownShape() {
        for (int level = 1; level <= CombatEnchantRules.STEEL_REFLEX_MAX_LEVEL; level++) {
            assertTrue(CombatEnchantRules.parryCooldown(100, level)
                            < CombatEnchantRules.parryCooldown(100, level - 1),
                    "Reflejo de Acero " + level + ": el cooldown baja");
        }
        for (int level = 1; level <= CombatEnchantRules.AUDACITY_MAX_LEVEL; level++) {
            assertTrue(CombatEnchantRules.lungeCooldown(80, level)
                            < CombatEnchantRules.lungeCooldown(80, level - 1),
                    "Audacia " + level + ": el cooldown baja");
        }
        // El piso se prueba con una base chica, que es donde una resta sin guarda lo cruza.
        for (int level = 0; level <= 10; level++) {
            assertTrue(CombatEnchantRules.parryCooldown(5, level) >= 1,
                    "parry con base 5 y nivel " + level + ": nunca cero");
            assertTrue(CombatEnchantRules.lungeCooldown(1, level) >= 1,
                    "lunge con base 1 y nivel " + level + ": nunca cero");
        }
        // Audacia es proporcional y Reflejo de Acero no: es la diferencia de diseño.
        assertEquals(100 - CombatEnchantRules.STEEL_REFLEX_TICKS_PER_LEVEL,
                CombatEnchantRules.parryCooldown(100, 1),
                "el parry descuenta ticks: su base no depende del arma");
    }

@Test
    @DisplayName("Ritmo de Hierro y Contragolpe: tablas, tope, clamp y el techo del 100 %")
    void rhythmAndRiposte() {
        assertEquals(64, CombatEnchantRules.streakWindow(0),
                "sin el encantamiento son los 3,2 segundos del diseno");
        assertEquals(84, CombatEnchantRules.streakWindow(1));
        assertEquals(104, CombatEnchantRules.streakWindow(2));
        assertEquals(104, CombatEnchantRules.streakWindow(9), "un nivel de mas vale el maximo");
        assertEquals(64, CombatEnchantRules.streakWindow(-1), "y uno negativo, lo de siempre");

        assertEquals(0.0F, CombatEnchantRules.riposteArmourIgnored(0), 1.0E-6F,
                "sin el encantamiento no ignora nada");
        assertEquals(0.25F, CombatEnchantRules.riposteArmourIgnored(1), 1.0E-6F);
        assertEquals(0.50F, CombatEnchantRules.riposteArmourIgnored(2), 1.0E-6F);
        assertEquals(0.50F, CombatEnchantRules.riposteArmourIgnored(9), 1.0E-6F);
        assertEquals(0.0F, CombatEnchantRules.riposteArmourIgnored(-1), 1.0E-6F);
        for (int level = 0; level <= CombatEnchantRules.RIPOSTE_MAX_LEVEL; level++) {
            assertTrue(CombatEnchantRules.riposteArmourIgnored(level) < 1.0F,
                    "nivel " + level + ": Contragolpe baja la armadura, no la saltea");
        }
    }

@Test
    @DisplayName("Polvora Seca: 50/40/30, tope, clamp y piso de recarga")
    void dryPowder() {
        assertEquals(50, CombatEnchantRules.reloadTicks(50, 0),
                "sin el encantamiento son los dos segundos y medio del diseno");
        assertEquals(40, CombatEnchantRules.reloadTicks(50, 1),
                "**-10 ticks por nivel**, no el -0,25 s absoluto de Quick Charge");
        assertEquals(30, CombatEnchantRules.reloadTicks(50, 2));
        assertEquals(30, CombatEnchantRules.reloadTicks(50, 9), "un nivel de mas vale el maximo");
        assertEquals(50, CombatEnchantRules.reloadTicks(50, -1), "y uno negativo, lo de siempre");
        for (int level = 0; level <= 10; level++) {
            assertTrue(CombatEnchantRules.reloadTicks(25, level)
                            >= com.cortes.combat.state.ArcabuzState.MIN_RELOAD_TICKS,
                    "recarga con base 25 y nivel " + level + ": nunca por debajo del piso");
        }
    }
}
