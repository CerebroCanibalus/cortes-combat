package com.cortes.combat.item;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

/**
 * Las dos preguntas sobre el oro que comparten los mixins de la barra y de la mina. (o_o)
 *
 * <p>Una sola pregunta de "es de oro" para los dos: el tier es {@code Tiers.GOLD}, el mismo que
 * mira {@code GoldDurabilityMixin} para darle los 190 usos a las herramientas de oro. (o_o)</p>
 */
public final class GoldTools {

    private GoldTools() {
    }

    /** Si la pila es una herramienta de oro de vanilla (tier GOLD). (o_o) */
    public static boolean isGoldTiered(ItemStack stack) {
        return stack != null && stack.getItem() instanceof TieredItem tiered
                && tiered.getTier() == Tiers.GOLD;
    }

    /** Si la pila es el pico de oro: el unico que gana las menas del tag. (o_o) */
    public static boolean isGoldPickaxe(ItemStack stack) {
        return stack != null && stack.getItem() instanceof PickaxeItem
                && isGoldTiered(stack);
    }
}
