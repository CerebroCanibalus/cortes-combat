package com.cortes.combat.anim;

import net.minecraft.network.FriendlyByteBuf;

/** El gemelo de 1.20.1: entidad, clip y ticks, en el mismo orden. (o_o) */
public record EntityAnimationPayload(int entityId, String clip, int ticks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeUtf(clip == null ? "" : clip);
        buf.writeVarInt(ticks);
    }

    public static EntityAnimationPayload decode(FriendlyByteBuf buf) {
        return new EntityAnimationPayload(buf.readVarInt(), buf.readUtf(), buf.readVarInt());
    }
}
