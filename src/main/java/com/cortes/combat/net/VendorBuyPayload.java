package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente a servidor: quiero comprar la oferta {@code index} del vendedor. (o_o) */
public record VendorBuyPayload(int index) implements CustomPacketPayload {

    public static final Type<VendorBuyPayload> TYPE = new Type<>(ResourceIds.rl("vendor_buy"));

    public static final StreamCodec<RegistryFriendlyByteBuf, VendorBuyPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, VendorBuyPayload::index,
                    VendorBuyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
