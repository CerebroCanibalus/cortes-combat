package com.cortes.combat.survival;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Puente entre un {@code ItemStack} y la tabla pura de comidas. (o_o)
 *
 * <p>El id se lee del registro; el tag opcional {@code cortescombat:no_digestion} se pregunta por
 * su location en el stream de tags de la pila, que existe igual en las dos patas y evita
 * constructor de {@code ResourceLocation} (que cambio de firma entre 1.20.1 y 1.21.1). (o_o)</p>
 */
public final class MealItems {

    private MealItems() {
    }

    /** El id de registro del item, o vacio si la pila esta vacia. (o_o) */
    public static String id(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    /** Si esa comida queda fuera de la digestion: encantada, ominosa o tag. (o_o) */
    public static boolean noDigestion(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (MealTable.noDigestion(id(stack))) {
            return true;
        }
        return stack.getTags().anyMatch(tag ->
                tag.location().toString().equals(MealTable.NO_DIGESTION_TAG));
    }
}
