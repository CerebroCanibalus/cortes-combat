package com.cortes.combat.furfun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las reglas del amor: llenar, explotar y convertir daño en corazones. (o_o)
 */
class LoveRulesTest {

    @ParameterizedTest(name = "{0} + {1} con tope {2} -> {3}")
    @CsvSource({
            "0, 1, 10, 1",
            "9, 1, 10, 10",
            "10, 3, 10, 10",
            "5, -9, 10, 0",
            "-4, 2, 10, 0",
    })
    @DisplayName("el amor se suma con tope entre cero y el maximo")
    void loveClampsBetweenZeroAndMax(int love, int delta, int max, int expected) {
        assertEquals(expected, LoveRules.add(love, delta, max));
    }

    @ParameterizedTest(name = "{0} de daño -> {1} corazones")
    @CsvSource({
            "0.0, 0",
            "-2.0, 0",
            "0.5, 1",
            "2.0, 1",
            "3.0, 2",
            "20.0, 10",
    })
    @DisplayName("el daño se traduce a corazones de amor")
    void damageBecomesHearts(float damage, int expected) {
        assertEquals(expected, LoveRules.loveFromDamage(damage));
    }

    @Test
    @DisplayName("solo explota al llegar al maximo y el balsamo baja sin pasar de cero")
    void explodesAtMaxAndBalsamoLowers() {
        assertFalse(LoveRules.explodes(9, 10));
        assertTrue(LoveRules.explodes(10, 10));
        assertTrue(LoveRules.explodes(11, 10));
        assertFalse(LoveRules.explodes(0, 0));
        assertEquals(7, LoveRules.lower(10, LoveRules.BALSAMO_HEARTS));
        assertEquals(0, LoveRules.lower(2, LoveRules.BALSAMO_HEARTS));
    }

    @Test
    @DisplayName("los estados de amor y clase se copian y el contador desbloquea a Bunlith")
    void statesAreImmutableAndUnlockBunlith() {
        LoveState love = LoveState.EMPTY.with(4);
        assertEquals(4, love.love());
        assertEquals(0, LoveState.EMPTY.love());
        HeroState hero = HeroState.EMPTY.withHero(HeroClass.PINGUS);
        assertEquals(HeroClass.PINGUS, hero.heroClass());
        HeroState afterKill = hero.withFurroKill();
        assertEquals(1, afterKill.furroKills());
        assertFalse(hero.bunlithSummoned());
        assertTrue(afterKill.withBunlithSummoned().bunlithSummoned());
        assertFalse(FurFunRules.bunlithUnlocks(FurFunRules.BUNLITH_KILLS - 1));
        assertTrue(FurFunRules.bunlithUnlocks(FurFunRules.BUNLITH_KILLS));
    }
}
