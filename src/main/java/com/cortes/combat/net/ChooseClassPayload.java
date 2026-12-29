package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente a servidor: el jugador eligio una de las cuatro clases. (o_o) */
public record ChooseClassPayload(String heroId) implements CustomPacketPayload {

    public static final Type<ChooseClassPayload> TYPE = new Type<>(ResourceIds.rl("choose_class"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseClassPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, ChooseClassPayload::heroId,
                    ChooseClassPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
