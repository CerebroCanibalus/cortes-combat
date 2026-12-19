package com.cortes.combat.survival;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * La tabla de comidas (docs/supervivencia-design.md §5): tiempos de masticar por coste, comidas
 * sin digestion y efectos compensatorios, sobre ids de texto y sin Minecraft. (o_o)
 */
class MealTableTest {

    @ParameterizedTest(name = "{0}: {1} t, cooldown {2} t, pila {3}")
    @CsvSource({
            "minecraft:dried_kelp,           19, 40,  24",
            "minecraft:apple,                19, 40,  24",
            "minecraft:golden_carrot,        29, 120, 16",
            "minecraft:beef,                 29, 120, 16",
            "minecraft:cooked_beef,          38, 200, 6",
            "minecraft:golden_apple,         38, 200, 6",
            "minecraft:rabbit_stew,          48, 200, 6",
            "minecraft:enchanted_golden_apple, 19, 40, 24",
            "othermod:custom_food,           32, 0,  0",
    })
    @DisplayName("**cada comida tiene su tiempo de masticar (+20 %), cooldown y pila**; lo que no esta queda vanilla")
    void eachFoodHasItsEatingTimeAndLimits(String id, int expectedTicks, int expectedCooldown,
                                            int expectedStack) {
        assertEquals(expectedTicks, MealTable.eatTicks(id, 32));
        assertEquals(expectedCooldown, MealTable.cooldownTicks(id));
        assertEquals(expectedStack, MealTable.stackLimit(id));
    }

    @ParameterizedTest(name = "{0}: no digestion={1}, pocion={2}, miel={3}, leche={4}")
    @CsvSource({
            "minecraft:enchanted_golden_apple, true,  false, false, false",
            "minecraft:ominous_bottle,         true,  false, false, false",
            "minecraft:golden_apple,           false, false, false, false",
            "minecraft:potion,                 false, true,  false, false",
            "minecraft:honey_bottle,           false, false, true,  false",
            "minecraft:milk_bucket,            false, false, false, true",
    })
    @DisplayName("**sin digestion y las bebidas** se reconocen por su id")
    void exceptionsAndDrinks(String id, boolean noDigestion, boolean potion, boolean honey,
                             boolean milk) {
        assertEquals(noDigestion, MealTable.noDigestion(id));
        assertEquals(potion, MealTable.isPotion(id));
        assertEquals(honey, MealTable.isHoney(id));
        assertEquals(milk, MealTable.isMilk(id));
    }

    @ParameterizedTest(name = "{0} -> {1} ({2} t, amp {3})")
    @CsvSource({
            "minecraft:golden_carrot, minecraft:night_vision, 900, 0",
            "minecraft:pumpkin_pie,   minecraft:absorption,   400, 0",
            "minecraft:rabbit_stew,   minecraft:regeneration, 100, 0",
    })
    @DisplayName("**tres comidas especiales dan su efecto compensatorio**")
    void specialFoodsCarryACompensatingBuff(String id, String effect, int ticks, int amplifier) {
        List<MealTable.Buff> buffs = MealTable.buffs(id);
        assertEquals(1, buffs.size());
        assertEquals(effect, buffs.get(0).effect());
        assertEquals(ticks, buffs.get(0).ticks());
        assertEquals(amplifier, buffs.get(0).amplifier());
        assertTrue(MealTable.buffs("minecraft:apple").isEmpty(), "una manzana no da efecto");
        assertFalse(MealTable.buffs("minecraft:bread").contains(buffs.get(0)));
    }
}
