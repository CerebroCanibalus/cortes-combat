package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a cliente: abri la pantalla para elegir clase. (o_o) */
public record OpenClassPayload() implements CustomPacketPayload {

    public static final OpenClassPayload INSTANCE = new OpenClassPayload();

    public static final Type<OpenClassPayload> TYPE = new Type<>(ResourceIds.rl("open_class"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenClassPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
