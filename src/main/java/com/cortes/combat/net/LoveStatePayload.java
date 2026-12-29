package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: amor actual, maximo de la clase y clase elegida (Dia de los Inocentes). (o_o)
 */
public record LoveStatePayload(int love, int max, String heroId) implements CustomPacketPayload {

    public static final Type<LoveStatePayload> TYPE = new Type<>(ResourceIds.rl("love_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LoveStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, LoveStatePayload::love,
                    ByteBufCodecs.VAR_INT, LoveStatePayload::max,
                    ByteBufCodecs.STRING_UTF8, LoveStatePayload::heroId,
                    LoveStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
