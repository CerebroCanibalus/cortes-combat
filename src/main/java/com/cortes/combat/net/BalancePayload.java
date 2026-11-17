package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the balance of one item, as the server resolved it.
 *
 * <p><b>Optional, like every message of this round.</b> A client with an older jar does not
 * know it, and a mandatory message the client does not know would drop the connection. Marked
 * optional, the old client ignores it and keeps playing with its own copy -- which is exactly
 * what it did before.</p>
 */
public record BalancePayload(BalanceSync balance) implements CustomPacketPayload {

    public static final Type<BalancePayload> TYPE = new Type<>(ResourceIds.rl("balance"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BalancePayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> BalanceSync.encode(buf, payload.balance()),
                    buf -> new BalancePayload(BalanceSync.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
