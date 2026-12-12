package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: un solo id, en el mismo orden que el de 1.21.1. (o_o) */
public record WardenInfestPayload(int entityId) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
    }

    public static WardenInfestPayload decode(FriendlyByteBuf buf) {
        return new WardenInfestPayload(buf.readVarInt());
    }
}
