package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>esta criatura es un infestado</b>, pintala. (o_o)
 *
 * <p><b>El cliente no puede saberlo solo.</b> La marca vive en el persistent data de la entidad,
 * que es NBT de servidor y no viaja; el polvo de sculk lo pone el servidor con particulas y por eso
 * hoy se leia sin que el cliente supiera nada. Para un tinte en el render hace falta el dato, y el
 * dato viaja por aca: un id de entidad y nada mas. (o_o)</p>
 *
 * <p><b>Se manda al convertir y al empezar a trackear.</b> Lo primero cubre al que ya esta mirando;
 * lo segundo, al que llega tarde o vuelve a entrar al mundo. El cliente guarda los ids y los tira
 * cuando el mundo se descarga: las ids de entidad se reusan entre mundos, y un mob nuevo heredaria
 * el tinte de uno viejo. (o_o)</p>
 */
public record WardenInfestPayload(int entityId) implements CustomPacketPayload {

    public static final Type<WardenInfestPayload> TYPE =
            new Type<>(ResourceIds.rl("warden_infest"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenInfestPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenInfestPayload::entityId,
                    WardenInfestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}