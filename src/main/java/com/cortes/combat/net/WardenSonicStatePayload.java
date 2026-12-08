package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Servidor a cliente: en que fase va el golpe sonico de ESE jugador, y cuanto lleva. (o_o)
 *
 * <p><b>El paquete va al dueno ademas de a los que miran.</b> La carga la predice el cliente para
 * que la pose responda en el mismo tick del boton, pero el haz y el enfriamiento los manda el
 * server: soltar los botones no apaga el haz, y sin esta mitad el cliente no tendria como saber
 * cuando empezo a salir. El dueno lo usa para el haz y el castigo; los demas, para los brazos.</p>
 *
 * <p>La fase viaja como <b>ordinal</b> y no como nombre: es un enum de cuatro y el id estable es
 * el que comparten las dos patas. Un ordinal fuera de rango se lee como {@code IDLE}, que es la
 * respuesta segura ante un mensaje de una version futura.</p>
 */
public record WardenSonicStatePayload(int entityId, int phase, int ticks)
        implements CustomPacketPayload {

    public static final Type<WardenSonicStatePayload> TYPE = new Type<>(
            ResourceIds.rl("warden_sonic_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenSonicStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenSonicStatePayload::entityId,
                    ByteBufCodecs.VAR_INT, WardenSonicStatePayload::phase,
                    ByteBufCodecs.VAR_INT, WardenSonicStatePayload::ticks,
                    WardenSonicStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
