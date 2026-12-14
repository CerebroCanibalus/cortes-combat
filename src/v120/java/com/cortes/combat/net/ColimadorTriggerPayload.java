package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo 1.20.1 del gatillo del Colimador: un booleano, mismo orden. (o_o) */
public record ColimadorTriggerPayload(boolean held) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(held);
    }

    public static ColimadorTriggerPayload decode(FriendlyByteBuf buf) {
        return new ColimadorTriggerPayload(buf.readBoolean());
    }
}
