package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The state of the off hand, for the player who is holding it.
 *
 * <p><b>Un mensaje NUEVO y no un campo mas en el {@code CombatStatePayload}.</b> Ese payload
 * tiene <b>seis</b> campos, que es el techo de {@code StreamCodec.composite} en 1.21.1 (esta
 * anotado en el archivo, para que el que agregue el septimo no lo descubra con un error que no
 * nombra ni el archivo). Y aunque el techo no existiera, <b>cambiar la forma de un payload rompe
 * a un cliente con el jar anterior</b>: el mismo motivo por el que el swing de la offhand es un
 * mensaje nuevo.</p>
 *
 * <p><b>Que viaje el numero del SERVER y no la prediccion del cliente.</b> El cooldown es del
 * server, y una barra que el cliente predice sola puede mentir por un par de ticks con lag: el
 * jugador ve que el segundo arma esta lista y el click no sale.</p>
 *
 * @param cooldownRatio 0..1, readiness of the off hand's weapon; 1 means it can swing
 */
public record OffhandStatePayload(float cooldownRatio) implements CustomPacketPayload {

    public static final Type<OffhandStatePayload> TYPE = new Type<>(
            ResourceIds.rl("offhand_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OffhandStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.FLOAT, OffhandStatePayload::cooldownRatio,
                    OffhandStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
