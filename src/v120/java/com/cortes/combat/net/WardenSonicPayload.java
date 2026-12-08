package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: el mismo booleano, codificado a mano. (^_^) */
public record WardenSonicPayload(boolean bothHeld) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(bothHeld);
    }

    public static WardenSonicPayload decode(FriendlyByteBuf buf) {
        return new WardenSonicPayload(buf.readBoolean());
    }
}
