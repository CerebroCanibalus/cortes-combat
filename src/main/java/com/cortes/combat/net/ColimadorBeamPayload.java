package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Servidor a cliente: el trazo del haz del Colimador de un jugador. (o_o)
 *
 * <p>Ocho campos y un codigo de flujo a mano para no pelear con el tope de seis pares de
 * {@code composite}: el orden de escritura y lectura es el mismo y se lee de un vistazo. Un
 * {@code width} en cero apaga el haz de ese jugador. (^_^)</p>
 */
public record ColimadorBeamPayload(int owner, double fx, double fy, double fz,
                                   double tx, double ty, double tz, float width)
        implements CustomPacketPayload {

    public static final Type<ColimadorBeamPayload> TYPE = new Type<>(
            ResourceIds.rl("colimador_beam"));

    public static final StreamCodec<ByteBuf, ColimadorBeamPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {
                buf.writeInt(payload.owner);
                buf.writeDouble(payload.fx);
                buf.writeDouble(payload.fy);
                buf.writeDouble(payload.fz);
                buf.writeDouble(payload.tx);
                buf.writeDouble(payload.ty);
                buf.writeDouble(payload.tz);
                buf.writeFloat(payload.width);
            }, buf -> new ColimadorBeamPayload(
                    buf.readInt(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
