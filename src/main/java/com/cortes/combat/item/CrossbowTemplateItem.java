package com.cortes.combat.item;

import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowReinforcement;
import com.cortes.combat.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * <b>La Plantilla de Refuerzo de Ballesta</b>: un item y cuatro niveles.
 *
 * <p>Se instala en la ranura de plantilla de la mesa de herreria (ballesta en la base, kit
 * opcional en la adicion). Sube la ballesta al nivel de la plantilla solo si es mayor que el que
 * ya tiene: no se degrada ni se gasta una plantilla de nivel menor. El color del nombre sale del
 * nivel; el icono tinta el pixel blanco con el mismo color. (o_o)</p>
 */
public class CrossbowTemplateItem extends Item {

    public CrossbowTemplateItem(Properties properties) {
        super(properties);
    }

    /** Una plantilla de este nivel (1..4), lista para el inventario o para el drop. (o_o) */
    public static ItemStack of(int level) {
        int clamped = Math.max(1, Math.min(CrossbowReinforcement.MAX_LEVEL, level));
        ItemStack stack = new ItemStack(ModItems.CROSSBOW_TEMPLATE.get());
        WeaponData.setCrossbowLevel(stack, clamped);
        return stack;
    }

    /** El nivel de una plantilla, 1..4; una sin dato vale 1. (o_o) */
    public static int levelOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 1;
        }
        int level = WeaponData.crossbowLevel(stack);
        return Math.max(1, Math.min(CrossbowReinforcement.MAX_LEVEL, level <= 0 ? 1 : level));
    }

    /** El nombre del item, tintado con el color de su nivel. (o_o) */
    @Override
    public Component getName(ItemStack stack) {
        int level = levelOf(stack);
        return Component.translatable(getDescriptionId())
                .withStyle(Style.EMPTY.withColor(TextColor.fromRgb(
                        0xFF000000 | CrossbowReinforcement.color(level))));
    }

    /** Brilla siempre: una plantilla no se pierde entre los items de un cofre. (o_o) */
    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }
}
