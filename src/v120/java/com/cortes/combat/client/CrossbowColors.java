package com.cortes.combat.client;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;

/**
 * <b>El color del modulo y del nivel</b> en 1.20.1: gemelo del de 1.21.1, mismo tinte y mismo truco.
 *
 * <p>La unica diferencia es el paquete del evento ({@code net.minecraftforge.client.event} en vez
 * de {@code net.neoforged.neoforge.client.event}); el registro, el indice de las capas y el alfa
 * cero son identicos. Ver el gemelo para el porque. (o_o)</p>
 */
public final class CrossbowColors {

    private static final int TIP_LAYER = 1;

    private static final int LEVEL_LAYER = 2;

    private CrossbowColors() {
    }

    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(CrossbowColors::crossbowTip, Items.CROSSBOW);
        event.register(CrossbowColors::kitGem, ModItems.CROSSBOW_MODULE.get());
        event.register(CrossbowColors::templateLevel, ModItems.CROSSBOW_TEMPLATE.get());
    }

    private static int crossbowTip(ItemStack stack, int tint) {
        if (tint == TIP_LAYER) {
            CrossbowModule module = WeaponData.crossbowModule(stack);
            if (module == null || module == CrossbowModule.NONE) {
                return 0x00FFFFFF;
            }
            return 0xFF000000 | module.tint();
        }
        if (tint == LEVEL_LAYER) {
            int level = WeaponData.crossbowLevel(stack);
            if (level <= 0) {
                return 0x00FFFFFF;
            }
            return 0xFF000000 | com.cortes.combat.ranged.CrossbowReinforcement.color(level);
        }
        return -1;
    }

    private static int kitGem(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = CrossbowModuleItem.moduleOf(stack);
        int rgb = module == CrossbowModule.NONE ? 0xFFFFFF : module.tint();
        return 0xFF000000 | rgb;
    }

    /** La capa de nivel de la plantilla se tinta con el color de su nivel. (o_o) */
    private static int templateLevel(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        int level = com.cortes.combat.item.CrossbowTemplateItem.levelOf(stack);
        return 0xFF000000 | com.cortes.combat.ranged.CrossbowReinforcement.color(level);
    }
}
