package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>este infestado esta saliendo de la tierra</b>, y cuanto tarda. (o_o)
 *
 * <p><b>La animacion es del cliente; el dato es el id y la duracion.</b> El servidor congela al
 * mob mientras dura (ver {@code WardenStore#riseUntil}) y el cliente lo dibuja subiendo desde
 * debajo del suelo. Mandar frames seria mandar el render por red; mandar el id y veinte ticks deja
 * que el cliente interpole con su propio reloj. (o_o)</p>
 *
 * <p>Va como mensaje propio y no como un campo nuevo de {@code WardenInfestPayload}: la forma de un
 * payload ya enviado no se toca, porque un cliente con un jar anterior leeria los bytes de otro
 * mensaje. (o_o)</p>
 */
public record WardenEmergePayload(int entityId, int ticks) implements CustomPacketPayload {

    public static final Type<WardenEmergePayload> TYPE =
            new Type<>(ResourceIds.rl("warden_emerge"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenEmergePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenEmergePayload::entityId,
                    ByteBufCodecs.VAR_INT, WardenEmergePayload::ticks,
                    WardenEmergePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
