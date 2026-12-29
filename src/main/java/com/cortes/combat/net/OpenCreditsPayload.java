package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Servidor a cliente: el jefe cayo y salen los creditos (todos de Mateo O Algo). (o_o) */
public record OpenCreditsPayload() implements CustomPacketPayload {

    public static final OpenCreditsPayload INSTANCE = new OpenCreditsPayload();

    public static final Type<OpenCreditsPayload> TYPE = new Type<>(ResourceIds.rl("open_credits"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCreditsPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
