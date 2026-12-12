package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: el id y el estado, en el mismo orden que el de 1.21.1. (o_o) */
public record WardenMusicPayload(int entityId, int state) {

    public static final int CALM = 0;
    public static final int BOSS = 1;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(state);
    }

    public static WardenMusicPayload decode(FriendlyByteBuf buf) {
        return new WardenMusicPayload(buf.readVarInt(), buf.readVarInt());
    }
}
