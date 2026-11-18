package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * The 1.20.1 twin of the off hand swing. Same three values, same order, one source.
 *
 * <p>1.20.1 has no {@code CustomPacketPayload}, so the message is a plain record with a
 * hand-written encoder, and the shape is the same as the 1.21.1 one on purpose: the two legs
 * have to agree on what a swing of the off hand is.</p>
 *
 * <p><b>And an unknown message id does not disconnect.</b> Verified in the Forge 47.4.28 source
 * ({@code IndexedMessageCodec#consume}): a discriminator the receiver does not know is logged
 * and dropped. That is why this message goes at the end of the channel's list without breaking
 * a client that runs an older jar.</p>
 */
public record OffhandSwingPayload(int entityId, boolean pressed) {

    /** The id sent when the swing found nothing. Zero is never a valid entity id. */
    public static final int NO_TARGET = 0;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBoolean(pressed);
    }

    public static OffhandSwingPayload decode(FriendlyByteBuf buf) {
        return new OffhandSwingPayload(buf.readVarInt(), buf.readBoolean());
    }

    public boolean hasTarget() {
        return entityId != NO_TARGET;
    }
}
