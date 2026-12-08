package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: id, fase y ticks, en el mismo orden que el de 1.21.1. (o_o) */
public record WardenSonicStatePayload(int entityId, int phase, int ticks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(phase);
        buf.writeVarInt(ticks);
    }

    public static WardenSonicStatePayload decode(FriendlyByteBuf buf) {
        return new WardenSonicStatePayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
}
