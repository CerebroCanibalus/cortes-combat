package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>que cuerpo tiene Desfase Astral y de que nivel</b>, para las replicas del
 * modelo y el aura. (o_o)
 *
 * <p><b>El cliente no puede leer esto de {@code LivingEntity#getEffect} en un mob.</b> Vanilla
 * solo manda el paquete de efecto al propio jugador y a los pasajeros; una criatura marcada por
 * el servidor NO tiene el efecto en su mapa del cliente (lo unico que se sincroniza es la
 * particula vanilla por entity data). Por eso el servidor que aplica el efecto manda este espejo
 * cada vez que el nivel cambia y una vez por segundo para que el reloj del cliente no derive.
 * {@code amplifier < 0} significa "ya no lo tiene": el cliente borra la entrada. (^_^)</p>
 */
public record DesfaseSyncPayload(int entityId, int amplifier, int durationTicks)
        implements CustomPacketPayload {

    public static final Type<DesfaseSyncPayload> TYPE = new Type<>(ResourceIds.rl("desfase_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DesfaseSyncPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, DesfaseSyncPayload::entityId,
                    ByteBufCodecs.VAR_INT, DesfaseSyncPayload::amplifier,
                    ByteBufCodecs.VAR_INT, DesfaseSyncPayload::durationTicks,
                    DesfaseSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
