package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

/**
 * The 1.20.1 twin of the stance toggle: the stack travels with {@code writeItemStack}, same
 * contract as the shared twin. (o_o)
 */
public record StanceTogglePayload(ItemStack stack) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeItem(stack);
    }

    public static StanceTogglePayload decode(FriendlyByteBuf buf) {
        return new StanceTogglePayload(buf.readItem());
    }
}
