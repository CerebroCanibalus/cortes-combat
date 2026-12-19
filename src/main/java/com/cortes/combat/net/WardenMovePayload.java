package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Cliente a servidor: el jugador esta pulsando una tecla de movimiento. (o_o)
 *
 * <p><b>Se manda solo en los bordes</b> (empezar y dejar de moverse), como
 * {@code SpecialHeldPayload}. El servidor no recibe el input de jugador a pie por vanilla
 * ({@code ServerboundPlayerInputPacket} solo se envia montado), y esta senal separa el paso propio
 * de girar la camara o ser empujado por otra causa. (o_o)</p>
 */
public record WardenMovePayload(boolean moving) implements CustomPacketPayload {

    public static final Type<WardenMovePayload> TYPE = new Type<>(ResourceIds.rl("warden_move"));

    public static final StreamCodec<ByteBuf, WardenMovePayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeBoolean(payload.moving()),
                    buf -> new WardenMovePayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
