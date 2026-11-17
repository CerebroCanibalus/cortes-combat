package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: "what does this item fight with?"
 *
 * <p><b>One item per message, and only the ones the client is about to show.</b> The client
 * asks for the weapon in its hand and for the one the player is hovering in the inventory;
 * the server answers with the numbers it resolved. Asking for everything would be a copy of
 * the whole configuration on every login, and most of it would never be looked at.</p>
 *
 * <p><b>The server does not answer blind.</b> It only answers for items the player can see
 * (in its hands or in its inventory), so the message cannot be used to ask about the whole
 * registry.</p>
 */
public record BalanceRequestPayload(String itemId) implements CustomPacketPayload {

    public static final Type<BalanceRequestPayload> TYPE = new Type<>(
            ResourceIds.rl("balance_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BalanceRequestPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> BalanceSync.encodeId(buf, payload.itemId()),
                    buf -> new BalanceRequestPayload(BalanceSync.decodeId(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
