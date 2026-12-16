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

    /**
     * Las lineas de texto del tooltip: solo el aviso de que no hay lente. (o_o)
     *
     * <p><b>Con lente la linea es un componente con el sprite del item</b>
     * ({@code ColimadorLensTooltip}), que se agrega en {@code GatherComponents}; por eso aca no
     * sale nada cuando el saldo es positivo. (^_^)</p>
     */
    public static List<Component> lines(ItemStack stack) {
        List<Component> lines = new ArrayList<>(1);
        if (WeaponData.colimadorLens(stack) <= 0) {
            lines.add(Component.translatable("tooltip.cortescombat.colimador.no_lens")
                    .withStyle(ChatFormatting.RED));
        }
        return lines;
    }
}
