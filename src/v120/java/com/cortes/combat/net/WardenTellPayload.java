package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: id, ataque y ticks, en el mismo orden que el de 1.21.1. (o_o) */
public record WardenTellPayload(int entityId, int attack, int remaining) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(attack);
        buf.writeVarInt(remaining);
    }

    public static WardenTellPayload decode(FriendlyByteBuf buf) {
        return new WardenTellPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
}
