package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: el id y los ticks, en el mismo orden que el de 1.21.1. (o_o) */
public record WardenEmergePayload(int entityId, int ticks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(ticks);
    }

    public static WardenEmergePayload decode(FriendlyByteBuf buf) {
        return new WardenEmergePayload(buf.readVarInt(), buf.readVarInt());
    }
}
