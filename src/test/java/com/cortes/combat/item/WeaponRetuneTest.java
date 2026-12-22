package com.cortes.combat.item;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.special.LungeDamage;
import com.cortes.combat.support.SourceCode;
import com.cortes.combat.weapon.RebalanceMath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Los numeros del retune 1.7.1b, en una tabla que se lee de una vez. (o_o)
 *
 * <p>Pala, hoz, daga, shotel, hacha y ropera: radio, rango, knockback, carga, dano y el lunge
 * de la ropera. Las relaciones viejas siguen en {@code WeaponTablesTest} y {@code AxeBalanceTest}.
 * (⌒‿⌒)</p>
 */
class WeaponRetuneTest {

    /** Radio y rango de las seis armas tocadas, en grados y bloques. (o_o) */
    @ParameterizedTest
    @CsvSource({
            "SHOVEL, 3.3, 42.0, 36.0",
            "HOE, 3.36, 54.0, 45.0",
            "DAGGER, 3.335, 36.75, 23.25",
            "SABRE, 2.3625, 75.0, 25.0",
            "AXE, 3.06, 17.5, 12.5",
            "ROPERA, 3.96, 13.65, 16.8"
    })
    @DisplayName("reach y cono del retune 1.7.1b")
    void theReachRetunes(WeaponProfile profile, float distance, float horizontal, float vertical) {
        ReachProfile reach = WeaponTables.reach(profile);
        assertEquals(distance, reach.distance(), 1.0E-4F, profile + " rango");
        assertEquals(horizontal, reach.horizontalAngle(), 1.0E-4F, profile + " radio H");
        assertEquals(vertical, reach.verticalAngle(), 1.0E-4F, profile + " radio V");
    }

    /** Carga (en ticks; -1 = no carga) y knockback de las seis armas tocadas. (o_o) */
    @ParameterizedTest
    @CsvSource({
            "SHOVEL, 28, 1.5015, 0.1716",
            "AXE, 60, 0.34, 0.08",
            "SABRE, 17, 0.399, 0.063",
            "DAGGER, -1, 0.098, 0.021",
            "ROPERA, -1, 0.08, 0.015"
    })
    @DisplayName("carga y knockback del retune 1.7.1b")
    void theChargeAndKnockbackRetunes(WeaponProfile profile, int chargeTicks,
                                      float kbHorizontal, float kbVertical) {
        ChargeProfile charge = WeaponTables.charge(profile);
        if (chargeTicks < 0) {
            assertFalse(charge.canCharge(), profile + " no carga");
        } else {
            assertTrue(charge.canCharge(), profile + " tiene que cargar");
            assertEquals(chargeTicks, charge.fullChargeTicks(), profile + " ticks de carga");
        }
        KnockbackProfile knockback = WeaponTables.knockback(profile);
        assertEquals(kbHorizontal, knockback.horizontal(), 1.0E-4F, profile + " knockback H");
        assertEquals(kbVertical, knockback.vertical(), 1.0E-4F, profile + " knockback V");
    }

    /** El dano de familia y el cooldown del lunge de la ropera. (o_o) */
    @Test
    @DisplayName("dano de ropera, daga y shotel, y -25% del cooldown del lunge")
    void theDamageAndLungeRetunes() {
        assertEquals(7.0F, WeaponFamily.ROPERA.attackDamage(), 1.0E-6F,
                "ropera: 6.5 + 0.5");
        assertEquals(1.5F, WeaponFamily.DAGA.attackDamage(), 1.0E-6F,
                "daga: 1.0 + 0.5");
        assertEquals(1.5F, WeaponFamily.SHOTEL.attackDamage(), 1.0E-6F,
                "shotel: 2.0 - 0.5");
        assertEquals(6.0F, LungeDamage.COOLDOWN_FACTOR, 1.0E-6F,
                "lunge: 8.0 * 0.75 = 6.0 (80 -> 60 ticks con la ropera a 10 ticks por golpe)");
        assertEquals(60, Math.round(10 * LungeDamage.COOLDOWN_FACTOR),
                "el cooldown base del lunge es 60 ticks");
    }

    /** La pala pierde 0.5 y las dos patas lo cablean con el mismo delta. (o_o) */
    @Test
    @DisplayName("pala: -0.5 de dano en RebalanceMath y en las dos patas")
    void theShovelDamageRetune() {
        assertEquals(0.5F, RebalanceMath.SHOVEL_REMOVED, 1.0E-6F);
        assertEquals(1.0F, RebalanceMath.shovelReduced(1.5F), 1.0E-6F,
                "la pala vanilla: modificador 1.5 -> 1.0");
        assertEquals(0.0F, RebalanceMath.shovelReduced(0.25F), 1.0E-6F,
                "el piso es cero: nunca dano negativo");
        for (String leg : new String[]{"main", "v120"}) {
            String source = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "attack", "ShovelRebalance.java")).replaceAll("\\s+", "");
            assertTrue(source.contains("ItemTags.SHOVELS"),
                    leg + ": ShovelRebalance tiene que mirar el tag de palas");
            assertTrue(source.contains("shovelReduced("),
                    leg + ": ShovelRebalance tiene que delegar en RebalanceMath.shovelReduced");
        }
    }
}
