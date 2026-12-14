package com.cortes.combat.item.tooltip;

import com.cortes.combat.item.ColimadorItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.special.AstralRules;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * El tooltip del Colimador: <b>si tiene lente y cuanta le queda</b>. (o_o)
 *
 * <p>El saldo de la lente vive en el componente del arma y no se ve en el icono: sin esta linea un
 * Colimador descargado y uno lleno se ven identicos hasta que aprietas el boton y no pasa nada.
 * Se lee del mismo lugar que lo lee el disparo ({@code WeaponData.colimadorLens}), asi que el
 * numero del tooltip y el del gasto no pueden discrepar. (^_^)</p>
 */
public final class ColimadorTooltip {

    private ColimadorTooltip() {
    }

    /** Si este stack es un Colimador. (o_o) */
    public static boolean handles(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ColimadorItem;
    }

    /** Las lineas del tooltip, en orden: el estado de la lente. (o_o) */
    public static List<Component> lines(ItemStack stack) {
        List<Component> lines = new ArrayList<>(1);
        int lens = WeaponData.colimadorLens(stack);
        if (lens <= 0) {
            lines.add(Component.translatable("tooltip.cortescombat.colimador.no_lens")
                    .withStyle(ChatFormatting.RED));
        } else {
            lines.add(Component.translatable("tooltip.cortescombat.colimador.lens",
                            lens, AstralRules.LENS_USES)
                    .withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }
}
