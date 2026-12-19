package com.cortes.combat.survival;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Las reglas del hambre y los consumibles (docs/supervivencia-design.md, v2), preguntadas como
 * reglas sobre enteros: sin Minecraft, sin reloj, sin azar. (o_o)
 *
 * <p><b>Que se afirma:</b> que curar paga comida y respeta el piso, que el reloj de comida tiene
 * dos velocidades y que la digestion paga el punto extra mientras quede saturacion, que comer fija
 * el maximo (nunca suma), y que el efecto Hambre apaga la digestion. <b>Que no:</b> si 10 o 20 es
 * el numero lindo: eso lo decide el playtest y vive en la config. (o_o)</p>
 */
class SurvivalRulesTest {

    /** Curar cada 3 t, sin reloj de comida que estorbe. (o_o) */
    private static final SurvivalTuning FAST_HEAL = new SurvivalTuning(3, 1, 0, 1_000_000, 1_000_000, 20);

    /** Reloj lento cada 5 t, rapido cada 1 t, curacion dormida. (o_o) */
    private static final SurvivalTuning FOOD = new SurvivalTuning(1_000_000, 1, 0, 5, 1, 20);

    private static SurvivalRules.Plan step(SurvivalTuning tuning, SurvivalState state, int food,
                                           boolean hurt, boolean hungry) {
        return SurvivalRules.step(tuning, state, food, hurt, true, hungry);
    }

    @Test
    @DisplayName("**curar** paga comida en el mismo tick, respeta piso/regla y reinicia si se corta")
    void healingPaysFoodAndRespectsItsGates() {
        SurvivalRules.Plan healed = SurvivalRules.step(
                new SurvivalTuning(1, 4, 0, 1_000_000, 1_000_000, 20),
                SurvivalState.NEW, 20, true, true, false);
        assertEquals(1, healed.healAmount(), "intervalo 1: el primer tick cura");
        assertEquals(-4, healed.foodDelta(), "y paga el precio en el mismo tick");

        SurvivalState state = SurvivalState.NEW;
        for (int i = 0; i < 2; i++) {
            state = step(FAST_HEAL, state, 20, true, false).state();
        }
        assertEquals(2, state.healTicks(), "dos de tres ticks");
        state = step(FAST_HEAL, state, 20, false, false).state();
        assertEquals(0, state.healTicks(), "sin herida el reloj vuelve a cero");

        SurvivalTuning floor = new SurvivalTuning(1, 1, 6, 1_000_000, 1_000_000, 20);
        SurvivalRules.Plan below = step(floor, SurvivalState.NEW, 5, true, false);
        assertEquals(0, below.healAmount(), "bajo el piso no cura");
        assertEquals(0, below.foodDelta(), "ni gasta");

        SurvivalRules.Plan noRule = SurvivalRules.step(floor, SurvivalState.NEW, 20, true,
                false, false);
        assertEquals(0, noRule.healAmount(), "sin la gamerule no cura");

        int food = 20;
        int heals = 0;
        state = SurvivalState.NEW;
        SurvivalTuning pay = new SurvivalTuning(2, 3, 6, 1_000_000, 1_000_000, 20);
        for (int i = 0; i < 400; i++) {
            SurvivalRules.Plan plan = step(pay, state, food, true, false);
            state = plan.state();
            food += plan.foodDelta();
            heals += plan.healAmount();
        }
        assertTrue(heals > 0, "la pelea tuvo que pasar");
        assertEquals(20 - pay.healFoodCost() * heals, food,
                "comida gastada = precio x curaciones");
        assertTrue(food < pay.minFoodToHeal(), "y se detiene en el piso");
    }

    @Test
    @DisplayName("**reloj de comida**: lento sin digestion, rapido con ella, +1 por saturacion")
    void theFoodClockHasTwoSpeedsAndSaturationPaysTheExtraPoint() {
        // Sin digestion: 1 punto cada 5 ticks, y la barra llena descansa sin mover nada. (o_o)
        SurvivalState state = survivalTicks(FOOD, SurvivalState.NEW, 4, 10, false, false);
        SurvivalRules.Plan slowPulse = step(FOOD, state, 10, false, false);
        assertEquals(1, slowPulse.foodDelta(), "el quinto tick devuelve un punto");
        assertSame(SurvivalState.NEW,
                step(FOOD, SurvivalState.NEW, SurvivalTuning.MAX_FOOD, false, false).state(),
                "una barra llena no mueve el estado");

        // Con digestion: reloj rapido y +1 mientras quede saturacion; se gasta de a uno. (o_o)
        SurvivalState digesting = new SurvivalState(0, 0, 20, 1);
        SurvivalRules.Plan fast = step(FOOD, digesting, 10, false, false);
        assertEquals(2, fast.foodDelta(), "pulso rapido paga 1 + 1");
        assertEquals(0, fast.state().saturationUnits(), "y gasta la unidad extra");
        assertEquals(19, fast.state().satietyTicks(), "la saciedad baja 1 por tick");
        SurvivalRules.Plan after = step(FOOD, fast.state(), 12, false, false);
        assertEquals(1, after.foodDelta(), "sin saturacion el pulso rapido paga 1");

        // Al acabarse la saciedad se limpia la saturacion. (o_o)
        SurvivalRules.Plan ended = step(FOOD, new SurvivalState(0, 0, 1, 5), 10, false, false);
        assertEquals(0, ended.state().satietyTicks(), "la saciedad llego a cero");
        assertEquals(0, ended.state().saturationUnits(), "y la saturacion se limpia con ella");

        // Con la barra llena el reloj descansa y no gasta saturacion; la saciedad si corre. (o_o)
        SurvivalRules.Plan full = step(FOOD, new SurvivalState(0, 0, 20, 5),
                SurvivalTuning.MAX_FOOD, false, false);
        assertEquals(0, full.foodDelta(), "barra llena no gana puntos");
        assertEquals(5, full.state().saturationUnits(), "ni gasta saturacion");
        assertEquals(19, full.state().satietyTicks(), "pero la saciedad corre por tiempo real");

        // El efecto Hambre apaga la digestion y drena la saciedad al doble. (o_o)
        SurvivalState hungry = new SurvivalState(0, 0, 20, 5);
        SurvivalRules.Plan hungryTick = step(FOOD, hungry, 10, false, true);
        assertEquals(18, hungryTick.state().satietyTicks(), "Hambre drena 2 por tick");
        for (int i = 0; i < 4; i++) {
            hungryTick = step(FOOD, hungryTick.state(), 10, false, true);
        }
        assertEquals(1, hungryTick.foodDelta(),
                "con Hambre el pulso es lento y no paga el extra");
    }

    @ParameterizedTest(name = "n={0} sat={1} -> saciedad {2} t, saturacion {3}")
    @CsvSource({
            "4, 2.4,  80,  2",
            "10, 12.0, 200, 12",
            "2, 0.4,  40,  0",
            "6, 14.4, 120, 14",
    })
    @DisplayName("**comer** fija saciedad y saturacion por maximo (no suma) y la puerta del full")
    void eatingSetsMaximumSatietyAndSaturation(int nutrition, float vanillaSaturation,
                                               int expectedSatiety, int expectedSaturation) {
        SurvivalTuning tuning = SurvivalTuning.DEFAULTS;
        SurvivalState meal = SurvivalRules.eat(tuning, SurvivalState.NEW, nutrition,
                vanillaSaturation);
        assertEquals(expectedSatiety, meal.satietyTicks());
        assertEquals(expectedSaturation, meal.saturationUnits());
        assertEquals(0, meal.healTicks(), "comer no toca los relojes");

        // Maximo, no suma: una galleta no estira un bistec y un bistec pisa una galleta. (o_o)
        SurvivalState steak = SurvivalRules.eat(tuning, SurvivalState.NEW, 8, 12.8F);
        SurvivalState cookie = SurvivalRules.eat(tuning, steak, 2, 0.4F);
        assertSame(steak, cookie, "un bocado peor no cambia nadie");
        assertFalse(SurvivalRules.mealHelps(tuning, steak, 2, 0.4F),
                "por eso con la barra llena una galleta no se puede comer");
        SurvivalState upgraded = SurvivalRules.eat(tuning, SurvivalState.NEW, 2, 0.4F);
        assertTrue(SurvivalRules.mealHelps(tuning, upgraded, 8, 12.8F),
                "y un bistec sobre una galleta si");
        assertEquals(160, SurvivalRules.eat(tuning, upgraded, 8, 12.8F).satietyTicks());
    }

    @Test
    @DisplayName("**inanicion, condicion vanilla y tuning**: el piso y los topes se sostienen")
    void starvationVanillaConditionAndTuningClamps() {
        SurvivalTuning slow = new SurvivalTuning(1_000_000, 1, 0, 5, 1, 20);
        SurvivalTuning quick = new SurvivalTuning(1_000_000, 1, 0, 1, 1, 20);
        assertTrue(step(quick, SurvivalState.NEW, 0, false, false).starve(),
                "cero comida y sin digestion: inanicion");
        SurvivalRules.Plan rescued = step(slow, new SurvivalState(0, 0, 10, 1), 0, false, false);
        assertFalse(rescued.starve(), "con digestion el reloj repara en vez de matar");
        assertEquals(2, rescued.foodDelta(), "un pulso rapido con saturacion da 2 puntos");
        assertEquals(1, step(quick, SurvivalState.NEW, 1, false, false).foodDelta(),
                "con un punto el reloj vuelve a llenar");

        assertTrue(SurvivalRules.starveFires(11.0F, false, false), "arriba de 10 en easy");
        assertFalse(SurvivalRules.starveFires(10.0F, false, false), "10 exacto no");
        assertFalse(SurvivalRules.starveFires(2.0F, false, false), "easy corta en 10");
        assertTrue(SurvivalRules.starveFires(2.0F, false, true), "normal sigue hasta 1");
        assertFalse(SurvivalRules.starveFires(1.0F, false, true), "1 exacto no");
        assertTrue(SurvivalRules.starveFires(0.5F, true, false), "hard siempre");

        SurvivalTuning broken = new SurvivalTuning(0, 0, -5, -1, 0, 0);
        assertTrue(broken.healInterval() >= 1, "intervalo de curar con piso 1");
        assertTrue(broken.healFoodCost() >= 1, "precio minimo 1");
        assertTrue(broken.minFoodToHeal() >= 0, "piso de comida no negativo");
        assertTrue(broken.foodCycleInterval() >= 1, "reloj lento con piso 1");
        assertTrue(broken.digestionInterval() >= 1, "reloj rapido con piso 1");
        assertTrue(broken.satietyTicksPerNutrition() >= 1, "saciedad con piso 1");
        SurvivalTuning tooBig = new SurvivalTuning(10, 1, 99, 20, 10, 20);
        assertEquals(SurvivalTuning.MAX_FOOD, tooBig.minFoodToHeal(),
                "un piso sobre la barra es como no curar");

        SurvivalTuning defaults = SurvivalTuning.DEFAULTS;
        assertEquals(10, defaults.healInterval(), "2 hp/s (design v2)");
        assertEquals(1, defaults.healFoodCost(), "1 comida por hp");
        assertEquals(6, defaults.minFoodToHeal(), "piso 6");
        assertEquals(40, defaults.foodCycleInterval(), "reloj lento 1 punto cada 2 s");
        assertEquals(10, defaults.digestionInterval(), "reloj rapido 2 puntos/s");
        assertEquals(20, defaults.satietyTicksPerNutrition(), "1 s de digestion por punto");
    }

    /** Avanza N ticks sin herida y devuelve el estado. (o_o) */
    private static SurvivalState survivalTicks(SurvivalTuning tuning, SurvivalState state,
                                               int ticks, int food, boolean hurt, boolean hungry) {
        SurvivalState current = state;
        for (int i = 0; i < ticks; i++) {
            current = step(tuning, current, food, hurt, hungry).state();
        }
        return current;
    }
}
