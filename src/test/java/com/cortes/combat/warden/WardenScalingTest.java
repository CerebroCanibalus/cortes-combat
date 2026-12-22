package com.cortes.combat.warden;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las curvas por vida del jefe: <b>paso, dano, rafagas y rango</b>. (o_o)
 *
 * <p><b>Son cuatro escaladas distintas y comparten una sola idea.</b> La vida no decide "que
 * ataques existen" (eso es {@code unlocksAtHealthRatio}); decide <em>cuanto</em>: el jefe camina
 * menos, pega mas, tira mas gobs y mas paredes, y las paredes llegan mas lejos. Cada curva vive aca,
 * pura, porque las cuatro se van a rebalancear juntas y ninguna tiene que depender de una entidad
 * para probarse.</p>
 */
class WardenScalingTest {

private static final WardenTuning DESIGN = WardenTuning.DESIGN;

/** Todos los bits: la mascara con cada ataque disponible. (o_o) */
    private static final int ALL = 0x1FF;

@ParameterizedTest(name = "vida {0} -> velocidad x{1}, dano x{2}")
    @CsvSource({
            // A vida llena no cambia nada; a cero conserva tres cuartos del paso y pega 1,5. (o_o)
            "1.0, 1.000, 1.00",
            "0.5, 0.875, 1.25",
            "0.0, 0.750, 1.50",
            // Y la curva clampea: una vida fuera de rango no puede inventar un jefe mas rapido. (o_o)
            "-0.5, 0.750, 1.50",
            "2.0, 1.000, 1.00",
    })
    @DisplayName("**la velocidad baja con la vida y el dano sube**, con piso y techo")
    void speedFallsAndDamageRises(float health, float speed, float damage) {
        assertEquals(speed, WardenRules.speedScale(health), 1.0E-4F, "escala de velocidad");
        assertEquals(damage, WardenRules.damageScale(health), 1.0E-4F, "escala de dano");
    }

@Test
    @DisplayName("**la embestida es la unica que prefiere al jefe sano**, y el selector lo refleja")
    void theChargePrefersAHealthyWarden() {
        // Entra a los dos tercios: con mas vida que eso no existe, y de ahi para abajo cae. (o_o)
        assertEquals(0.66D, WardenAttack.CHARGE.unlockRatio(), 1.0E-6D);
        assertTrue(WardenAttack.CHARGE.weightAt(false, 0.66F)
                        > WardenAttack.CHARGE.weightAt(false, 0.10F),
                "la embestida no baja con la vida");
        assertTrue(WardenAttack.CHARGE.weightAt(true, 0.66F)
                        > WardenAttack.CHARGE.weightAt(true, 0.10F),
                "la embestida no baja con la vida a distancia");
        // Y ninguna otra se mueve: si dos curvas se mezclaran, el balance de la tabla se rompe. (o_o)
        for (WardenAttack attack : WardenAttack.values()) {
            if (attack == WardenAttack.CHARGE || attack == WardenAttack.NONE) {
                continue;
            }
            assertEquals(attack.weightAt(true, 1.0F), attack.weightAt(true, 0.0F),
                    attack + " escala con la vida sin que nadie lo pidiera");
        }
        // El selector, medido: mas apariciones con el jefe sano que moribundo. (o_o)
        Map<Float, Integer> count = new HashMap<>();
        for (float health : new float[] { 0.66F, 0.10F }) {
            int hits = 0;
            for (int roll = 0; roll < 1000; roll++) {
                if (WardenRules.pickAttack(health, 10.0D, roll, DESIGN, ALL)
                        == WardenAttack.CHARGE) {
                    hits++;
                }
            }
            count.put(health, hits);
        }
        assertTrue(count.get(0.66F) > count.get(0.10F),
                "el selector no prefiere la embestida con la vida alta: "
                        + count.get(0.66F) + " vs " + count.get(0.10F));
    }
}
