package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * The 1.20.1 twin of the balance answer. Same numbers, same order, one source.
 *
 * <p><b>And an unknown message id does not disconnect.</b> Verified in the Forge 47.4.28
 * source ({@code IndexedMessageCodec#consume}): a discriminator the receiver does not know is
 * logged and dropped. That is why this message goes at the end of the channel's list without
 * breaking a client that runs an older jar.</p>
 */
public record BalancePayload(BalanceSync balance) {

    public void encode(FriendlyByteBuf buf) {
        BalanceSync.encode(buf, balance);
    }

    public static BalancePayload decode(FriendlyByteBuf buf) {
        return new BalancePayload(BalanceSync.decode(buf));
    }
}
