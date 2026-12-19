package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo 1.20.1 del movimiento propio: un booleano, mismo orden. (o_o) */
public record WardenMovePayload(boolean moving) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(moving);
    }

    public static WardenMovePayload decode(FriendlyByteBuf buf) {
        return new WardenMovePayload(buf.readBoolean());
    }
}
