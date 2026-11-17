package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * The 1.20.1 twin of the balance question. Same id, same meaning, one source.
 *
 * <p>1.20.1 has no {@code CustomPacketPayload}, so the message is a plain record with a
 * hand-written encoder, and the body of the message lives in the shared {@link BalanceSync}.</p>
 */
public record BalanceRequestPayload(String itemId) {

    public void encode(FriendlyByteBuf buf) {
        BalanceSync.encodeId(buf, itemId);
    }

    public static BalanceRequestPayload decode(FriendlyByteBuf buf) {
        return new BalanceRequestPayload(BalanceSync.decodeId(buf));
    }
}
