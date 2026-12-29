package com.cortes.combat.furfun;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * El Sombrero de Ali BaBa: mientras este en el inventario, todo lo que vende el robot cuesta un
 * 25% menos. (o_o)
 */
public class SombreroAlibabaItem extends Item {

    public SombreroAlibabaItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.cortescombat.sombrero_alibaba")
                .withStyle(ChatFormatting.GOLD));
    }
}
