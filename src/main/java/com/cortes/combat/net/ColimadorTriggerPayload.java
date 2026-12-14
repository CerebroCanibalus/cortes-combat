package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Cliente a servidor: el boton IZQUIERDO del jugador con el Colimador en la mano. (o_o)
 *
 * <p><b>Un mensaje propio y no {@code SpecialHeldPayload}.</b> Ese es el boton derecho (usar), y
 * el Colimador se dispara con el izquierdo para no abrir cofres por accidente; compartir el
 * paquete haria que soltar el derecho cortara el rayo que sostiene el izquierdo. Es opcional y
 * va al final del canal, como todo lo que se agrega. (^_^)</p>
 */
public record ColimadorTriggerPayload(boolean held) implements CustomPacketPayload {

    public static final Type<ColimadorTriggerPayload> TYPE = new Type<>(
            ResourceIds.rl("colimador_trigger"));

    public static final StreamCodec<ByteBuf, ColimadorTriggerPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> buf.writeBoolean(payload.held()),
                    buf -> new ColimadorTriggerPayload(buf.readBoolean()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
