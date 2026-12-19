package com.cortes.combat.platform;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * The 1.20.1 body of the meal view: same question, older FoodProperties accessors. (o_o)
 *
 * <p>La saturacion se calcula con la formula vanilla {@code nutrition * modifier * 2}, que en
 * 1.21.1 ya viene resuelta por {@code FoodProperties#saturation()}. (o_o)</p>
 */
public final class MealView {

    private MealView() {
    }

    /** Las propiedades de comida de la pila, o null si no es comida. (o_o) */
    public static FoodProperties food(ItemStack stack, LivingEntity entity) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return stack.getFoodProperties(entity);
    }

    /** La nutricion de la pila, 0 si no es comida. (o_o) */
    public static int nutrition(ItemStack stack) {
        FoodProperties food = food(stack, null);
        return food == null ? 0 : food.getNutrition();
    }

    /** El valor de saturacion vanilla de la pila, 0 si no es comida. (o_o) */
    public static float saturation(ItemStack stack) {
        FoodProperties food = food(stack, null);
        if (food == null) {
            return 0.0F;
        }
        return food.getNutrition() * food.getSaturationModifier() * 2.0F;
    }

    /** Si la comida se puede comer siempre (manzana dorada, fruta del coro...). (o_o) */
    public static boolean alwaysEdible(ItemStack stack) {
        FoodProperties food = food(stack, null);
        return food != null && food.canAlwaysEat();
    }
}
