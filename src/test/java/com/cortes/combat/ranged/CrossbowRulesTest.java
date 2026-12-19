package com.cortes.combat.ranged;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las cuentas de la ballesta, en JVM pelada: dano final, nivel de plantilla, modulos y escalas.
 */
class CrossbowRulesTest {

    private static final CrossbowTuning DESIGN = CrossbowTuning.DESIGN;

    @ParameterizedTest(name = "{0}: velocidad x dano base = el dano del diseno con nivel")
    @EnumSource(CrossbowModule.class)
    @DisplayName("the damage is the FINAL damage for every module and level")
    void theDamageIsTheFinalDamage(CrossbowModule module) {
        for (int level = 0; level <= CrossbowRules.MAX_LEVEL; level++) {
            float speed = CrossbowRules.boltSpeed(DESIGN, module, level);
            float base = CrossbowRules.baseDamage(DESIGN, module, level);
            assertEquals(CrossbowRules.finalDamage(DESIGN, module, level), speed * base, 1.0E-3F,
                    module + " nivel " + level + ": el producto tiene que ser el dano final");
        }
    }

    @ParameterizedTest(name = "{0} carga en {1} ticks")
    @CsvSource({
            "NONE, 15",
            "REPETICION, 23",
            "PERNO_PESADO, 15",
            "ARPON, 15",
            "DETONANTE, 15",
            "SIGILO, 13",
            "REBOTE, 14",
            "CARNADA, 15",
            "CEPO, 20",
            "SENUELO, 15",
            "TOTEM, 15",
    })
    @DisplayName("the charge of each module, in ticks")
    void theChargeOfEachModule(CrossbowModule module, int ticks) {
        assertEquals(ticks, CrossbowRules.chargeTicks(DESIGN, module));
    }

    @ParameterizedTest(name = "{0} con {1} de dano gasta {2}")
    @CsvSource({
            "ARPON, 0, 1", "ARPON, 1, 1", "ARPON, 2, 0", "ARPON, 3, 1",
            "DETONANTE, 2, 1", "DETONANTE, 3, 2", "DETONANTE, 7, 2",
            "NONE, 0, 1", "NONE, 5, 1",
    })
    @DisplayName("the durability pattern is stateless and deterministic")
    void theDurabilityPattern(CrossbowModule module, int damageValue, int expected) {
        assertEquals(expected, CrossbowRules.durabilityUse(DESIGN, module, damageValue));
    }

    @Test
    @DisplayName("scaling, sigilo, rebote, arpon, carro y apagado")
    void theScalingAndTheSwitch() {
        assertEquals(2, CrossbowRules.bolts(CrossbowModule.REPETICION, 0));
        assertEquals(6, CrossbowRules.bolts(CrossbowModule.REPETICION, 4));
        assertEquals(1, CrossbowRules.bolts(CrossbowModule.NONE, 4));
        assertEquals(2, CrossbowRules.pierce(CrossbowModule.PERNO_PESADO, 0));
        assertEquals(6, CrossbowRules.pierce(CrossbowModule.PERNO_PESADO, 4));
        assertEquals(1.25F, CrossbowRules.pierceRamp(CrossbowModule.PERNO_PESADO, 0), 1.0E-5F);
        assertEquals(1.45F, CrossbowRules.pierceRamp(CrossbowModule.PERNO_PESADO, 4), 1.0E-5F);
        assertEquals(1.4F, CrossbowRules.ambushMultiplier(CrossbowModule.SIGILO, 0), 1.0E-5F);
        assertEquals(1.8F, CrossbowRules.ambushMultiplier(CrossbowModule.SIGILO, 4), 1.0E-5F);
        assertEquals(1.10F, CrossbowRules.crouchDamageMultiplier(CrossbowModule.SIGILO, 0), 1.0E-5F);
        assertEquals(1.30F, CrossbowRules.crouchDamageMultiplier(CrossbowModule.SIGILO, 4), 1.0E-5F);
        assertEquals(0.6F, CrossbowRules.crouchInaccuracy(0), 1.0E-5F);
        assertEquals(0.0F, CrossbowRules.crouchInaccuracy(4), 1.0E-5F);
        assertEquals(1.15D, CrossbowRules.pullStrength(CrossbowModule.ARPON, 0), 1.0E-5D);
        assertEquals(1.75D, CrossbowRules.pullStrength(CrossbowModule.ARPON, 4), 1.0E-5D);
        assertEquals(80, CrossbowRules.HARPOON_PULL_MAX_TICKS);
        assertEquals(0.39D, CrossbowRules.selfPullSpeed(0), 1.0E-5D);
        assertEquals(0.57D, CrossbowRules.selfPullSpeed(4), 1.0E-5D);
        assertEquals(0.65D, CrossbowRules.HARPOON_RELEASE_CARRY, 1.0E-5D);
        assertEquals(10, CrossbowRules.HARPOON_ROPE_SOUND_TICKS);
        assertEquals(4, CrossbowRules.REPETITION_INTERVAL_TICKS);
        assertEquals(5, CrossbowRules.repetitionLockTicks(0));
        assertEquals(21, CrossbowRules.repetitionLockTicks(4));
        assertEquals(5.0F, CrossbowRules.finalDamage(DESIGN, CrossbowModule.NONE, 0), 1.0E-4F,
                "el debuff general deja el perno en 5");
        assertEquals(1.25F, CrossbowModule.DETONANTE.damage(), 1.0E-6F,
                "+25% de dano de flecha al Detonante");
        assertEquals(0.70F, CrossbowModule.REBOTE.speed(), 1.0E-6F, "-30% alcance al Rebote");
        assertEquals(1.10F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.REPETICION, 0, false),
                1.0E-6F, "+10% de dispersion a la Repeticion");
        assertEquals(2.0F, CrossbowRules.explosionRadius(CrossbowModule.DETONANTE, 0), 1.0E-5F);
        assertEquals(3.0F, CrossbowRules.explosionRadius(CrossbowModule.DETONANTE, 4), 1.0E-5F);
        assertTrue(CrossbowRules.detonatorInRange(4.0D, 2.0F));
        assertFalse(CrossbowRules.detonatorInRange(4.1D, 2.0F));
        assertEquals(0.5F, CrossbowRules.detonatorSelfDamage(0.1F), 1.0E-5F);
        assertEquals(2.0F, CrossbowRules.detonatorSelfDamage(100.0F), 1.0E-5F);
        assertEquals(1.0D, CrossbowRules.stealthDetection(0), 1.0E-6D);
        assertEquals(0.8D, CrossbowRules.stealthDetection(4), 1.0E-6D);
        assertEquals(1.5F, CrossbowRules.lureAnimalDamage(), 1.0E-6F);
        assertEquals(1, CrossbowRules.blockBounces(CrossbowModule.REBOTE, 0));
        assertEquals(5, CrossbowRules.entityBounces(CrossbowModule.REBOTE, 4));
        assertEquals(4, CrossbowRules.fangCount(CrossbowModule.CARNADA, 0));
        assertEquals(12, CrossbowRules.fangCount(CrossbowModule.CARNADA, 4));
        assertEquals(20, CrossbowRules.rootTicks(CrossbowModule.CEPO, 0));
        assertEquals(60, CrossbowRules.rootTicks(CrossbowModule.CEPO, 4));
        assertEquals(16.0D, CrossbowRules.lureRadius(CrossbowModule.SENUELO, 0), 1.0E-5D);
        assertEquals(32.0D, CrossbowRules.lureRadius(CrossbowModule.SENUELO, 4), 1.0E-5D);
        assertEquals(80, CrossbowRules.totemTicks(CrossbowModule.TOTEM, 0));
        assertEquals(200, CrossbowRules.totemTicks(CrossbowModule.TOTEM, 4));
        double[] straight = CrossbowRules.assist(0.0D, 0.0D, 1.0D, 1.0D, 0.0D, 5.0D);
        assertTrue(straight[0] > 0.0D, "el rebote se gira un poco hacia la entidad del cono");
        double[] away = CrossbowRules.assist(0.0D, 0.0D, 1.0D, 0.0D, 0.0D, -1.0D);
        assertEquals(0.0D, away[0], 1.0E-6D, "fuera del cono no hay asistencia");

        assertEquals(25, CrossbowRules.chargeTicks(CrossbowTuning.VANILLA, CrossbowModule.SIGILO),
                "apagado, la carga es la de vanilla aunque el stack tenga un modulo");
        assertEquals(3.15F, CrossbowRules.boltSpeed(CrossbowTuning.VANILLA, CrossbowModule.SIGILO, 4),
                0.0F);
        assertEquals(2.0F, CrossbowRules.baseDamage(CrossbowTuning.VANILLA, CrossbowModule.SIGILO, 4),
                1.0E-6F, "y el dano base es el de una flecha");
        assertEquals(1.0F, CrossbowRules.moveCorrection(CrossbowTuning.VANILLA), 0.0F);
        assertFalse(CrossbowRules.cursed(CrossbowTuning.VANILLA), "apagado, se encanta como siempre");
        assertTrue(CrossbowRules.cursed(DESIGN), "encendido, la maldicion Illager esta puesta");
        assertEquals(5.0F, CrossbowRules.moveCorrection(DESIGN), 1.0E-6F);
        assertEquals(1.0F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.NONE, 0, false), 0.0F);
        assertEquals(0.6F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.SIGILO, 0, true),
                1.0E-5F, "agachado el Sigilo gana precision");
        assertEquals(1.0F, CrossbowRules.inaccuracy(DESIGN, CrossbowModule.SIGILO, 0, false), 0.0F);
    }
}
