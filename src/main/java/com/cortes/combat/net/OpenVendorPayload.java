package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a cliente: el vendedor te atendio, abri la tienda. (o_o) */
public record OpenVendorPayload() implements CustomPacketPayload {

    public static final OpenVendorPayload INSTANCE = new OpenVendorPayload();

    public static final Type<OpenVendorPayload> TYPE = new Type<>(ResourceIds.rl("open_vendor"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenVendorPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
