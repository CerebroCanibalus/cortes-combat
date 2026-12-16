package com.cortes.combat.item;

import com.cortes.combat.special.AnimatedName;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * El item del Residuo Astral: el mismo nombre letra a letra que la Larvikita. (o_o)
 *
 * <p><b>El bloque no tiene nombre; el item si.</b> Se envuelve el {@code getName} del
 * {@code BlockItem} con {@link AnimatedName} para que la barra, el tooltip y el inventario
 * compartan el pulso de color del cosmos. (^_^)</p>
 */
public final class AnimatedNameBlockItem extends BlockItem {

    private final String fallback;

    public AnimatedNameBlockItem(Block block, Properties properties, String fallback) {
        super(block, properties);
        this.fallback = fallback;
    }

    @Override
    public Component getName(ItemStack stack) {
        return AnimatedName.localized(getDescriptionId(), fallback, "block.");
    }
}
