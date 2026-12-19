package com.cortes.combat.attack;

import com.cortes.combat.support.SourceCode;
import com.cortes.combat.weapon.RebalanceMath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * El rework de la azada: velocidad media-lenta y dano que crece con cada tier. (o_o)
 */
class HoeRebalanceTest {

    @ParameterizedTest(name = "bonus {0} -> {1} de dano")
    @CsvSource({
            "0.0, 4.0",   // wood, gold
            "0.5, 5.0",   // cobre (nuestro tier)
            "1.0, 6.0",   // stone
            "2.0, 8.0",   // iron
            "3.0, 10.0",  // diamond
            "4.0, 12.0",  // netherite
    })
    @DisplayName("el dano de la azada crece con cada tier y no se capea en iron")
    void theDamageGrowsWithEveryTier(float bonus, float total) {
        assertEquals(total, RebalanceMath.hoeTotalDamage(bonus), 1.0E-6F,
                "dano total para el bonus de tier " + bonus);
        assertEquals(total - 1.0F, RebalanceMath.hoeDamageModifier(bonus), 1.0E-6F,
                "el modificador del item es el total menos la base 1 del jugador");
    }

    @Test
    @DisplayName("la velocidad es media-lenta y la misma para todos los tiers")
    void theSpeedIsMediumSlow() {
        assertEquals(0.9F, RebalanceMath.HOE_ATTACK_SPEED, 1.0E-6F,
                "velocidad media-lenta pedida en el playtest");
        assertEquals(0.9F - 4.0F, RebalanceMath.hoeAttackSpeedOffset(), 1.0E-6F,
                "el modificador es un offset de la base 4 del jugador");
    }

    @Test
    @DisplayName("las dos patas reescriben dano y velocidad por tier")
    void bothLegsWireDamageAndSpeed() {
        for (String leg : new String[]{"main", "v120"}) {
            String code = SourceCode.strip(Path.of("src", leg, "java", "com", "cortes", "combat",
                    "attack", "HoeRebalance.java")).replaceAll("\\s+", "");
            assertTrue(code.contains("ItemTags.HOES"), leg + ": el gate de la azada no es el tag");
            assertTrue(code.contains("instanceofTieredItem"), leg + ": el dano no sale del tier");
            assertTrue(code.contains("hoeDamageModifier("), leg + ": el dano no usa la tabla por tier");
            assertTrue(code.contains("hoeAttackSpeedOffset("), leg + ": la velocidad no se reescribe");
        }
    }
}
