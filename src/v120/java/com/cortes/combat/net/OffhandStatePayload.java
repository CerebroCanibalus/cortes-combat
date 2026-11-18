package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * The 1.20.1 twin of the off hand state. One float, same meaning, one source.
 *
 * <p>1.20.1 has no {@code CustomPacketPayload}, so the message is a plain record with a
 * hand-written encoder.</p>
 */
public record OffhandStatePayload(float cooldownRatio) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(cooldownRatio);
    }

    public static OffhandStatePayload decode(FriendlyByteBuf buf) {
        return new OffhandStatePayload(buf.readFloat());
    }
}
