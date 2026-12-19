package com.cortes.combat.platform;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * La vista de los valores de comida de una pila, detras de una fachada. (o_o)
 *
 * <p><b>Por que existe.</b> 1.21.1 lee {@code FoodProperties#nutrition()/saturation()/canAlwaysEat()};
 * 1.20.1 lee {@code getNutrition()/getSaturationModifier()/canAlwaysEat()} y calcula la saturacion
 * como {@code nutrition * modifier * 2}. El tooltip y la puerta de comer necesitan los numeros, no
 * el mecanismo. (o_o)</p>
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
        return food == null ? 0 : food.nutrition();
    }

    /** El valor de saturacion vanilla de la pila ({@code nutrition * modifier * 2}), 0 si no es comida. (o_o) */
    public static float saturation(ItemStack stack) {
        FoodProperties food = food(stack, null);
        return food == null ? 0.0F : food.saturation();
    }

    /** Si la comida se puede comer siempre (manzana dorada, fruta del coro...). (o_o) */
    public static boolean alwaysEdible(ItemStack stack) {
        FoodProperties food = food(stack, null);
        return food != null && food.canAlwaysEat();
    }
}
