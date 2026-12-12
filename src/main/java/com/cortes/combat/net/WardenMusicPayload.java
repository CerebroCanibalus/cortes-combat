package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>que musica le toca a este Warden</b>, calma o pelea. (o_o)
 *
 * <p><b>La fase vive en el servidor y el cliente la necesita igual.</b> El estado del Warden es NBT
 * de servidor; el cliente no sabe si ese cuerpo esta escondido o en plena pelea. Para elegir entre
 * la musica de calma y la de jefe, el cliente solo necesita <em>un</em> dato por Warden, y ese dato
 * viaja por aca: {@code entityId} y el estado. (o_o)</p>
 *
 * <p><b>Se manda al empezar a trackear y al abrirse la pelea.</b> Lo primero cubre al que llega y ve
 * un Warden ya escondido (calma); lo segundo, el rugido que arranca el jefe. Las dos musicas van en
 * loop y el cliente hace el crossfade; el servidor no manda volumen ni tiempos. (o_o)</p>
 *
 * <p>{@code state} es {@link #CALM} o {@link #BOSS}; un valor fuera de rango se lee como calma, que
 * es la respuesta segura ante un mensaje de una version futura. (o_o)</p>
 */
public record WardenMusicPayload(int entityId, int state) implements CustomPacketPayload {

    /** El Warden esta escondido: suena la musica tranquila. (o_o) */
    public static final int CALM = 0;

    /** Empezo la pelea de jefe (y solo por aggro de jugador): suena la musica de jefe. (o_o) */
    public static final int BOSS = 1;

    public static final Type<WardenMusicPayload> TYPE =
            new Type<>(ResourceIds.rl("warden_music"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenMusicPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenMusicPayload::entityId,
                    ByteBufCodecs.VAR_INT, WardenMusicPayload::state,
                    WardenMusicPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
