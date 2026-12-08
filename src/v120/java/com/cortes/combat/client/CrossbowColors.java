package com.cortes.combat.client;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;

/**
 * <b>El color del modulo</b> en 1.20.1: gemelo del de 1.21.1, mismo tinte y mismo truco.
 *
 * <p>La unica diferencia es el paquete del evento ({@code net.minecraftforge.client.event} en vez
 * de {@code net.neoforged.neoforge.client.event}); el registro, el indice de la capa y el alfa cero
 * son identicos. Ver el gemelo para el porque. (o_o)</p>
 */
public final class CrossbowColors {

    private static final int TIP_LAYER = 1;

    private CrossbowColors() {
    }

    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(CrossbowColors::crossbowTip, Items.CROSSBOW);
        event.register(CrossbowColors::kitGem, ModItems.CROSSBOW_MODULE.get());
    }

    private static int crossbowTip(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = WeaponData.crossbowModule(stack);
        if (module == null || module == CrossbowModule.NONE) {
            return 0x00FFFFFF;
        }
        return 0xFF000000 | module.tint();
    }

    private static int kitGem(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = CrossbowModuleItem.moduleOf(stack);
        int rgb = module == CrossbowModule.NONE ? 0xFFFFFF : module.tint();
        return 0xFF000000 | rgb;
    }
}
