package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>la foto del Warden para el debug visual</b>, dibujada en el cliente con
 * lineas y no con particulas. (o_o)
 *
 * <p><b>Por que existe.</b> El debug vivo mandaba una particula por nodo de ruta, mas las marcas
 * del objetivo, la tabla y la barra: decenas de paquetes de particulas cada 5 ticks por cada
 * jugador mirando, y el cliente las simulaba como entidades. Un solo paquete con los datos y un
 * solo buffer de lineas por frame cuesta una fraccion y se ve limpio: ruta continua, cajas y barra.
 * (^_^)</p>
 *
 * <p><b>Se refresca cada 5 ticks.</b> Cada mensaje es la verdad completa; el cliente lo guarda por
 * id de Warden y lo vence solo si deja de llegar (el jugador apago el modo o salio de rango). (o_o)</p>
 *
 * <p>{@code targetId} y {@code lockId} valen {@link #NO_ENTITY} si no hay; {@code walkTarget} es un
 * {@code BlockPos} empaquetado o {@link #NO_WALK}; {@code path} son los {@code BlockPos}
 * empaquetados de la ruta desde el nodo siguiente; {@code threatIds}/{@code threatAmount} son el
 * tope de la tabla de amenaza. Todo se acota al leer: un mensaje roto no puede inflar memoria.
 * (o_o)</p>
 */
public record WardenDebugPayload(
        int wardenId,
        int targetId,
        int lockId,
        int aggro,
        int mobAggro,
        int stage,
        int attack,
        long walkTarget,
        long[] path,
        int[] threatIds,
        int[] threatAmount) implements CustomPacketPayload {

    /** Sin entidad: ni objetivo ni lock. (o_o) */
    public static final int NO_ENTITY = -1;

    /** Sin destino de caminata. (o_o) */
    public static final long NO_WALK = Long.MAX_VALUE;

    /** Tope de nodos de ruta que viajan en un paquete. (o_o) */
    public static final int MAX_PATH = 64;

    /** Tope de entradas de la tabla de amenaza. (o_o) */
    public static final int MAX_THREATS = 8;

    public static final Type<WardenDebugPayload> TYPE =
            new Type<>(ResourceIds.rl("warden_debug"));

    public static final StreamCodec<ByteBuf, WardenDebugPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {
                buf.writeInt(payload.wardenId);
                buf.writeInt(payload.targetId);
                buf.writeInt(payload.lockId);
                ByteBufCodecs.VAR_INT.encode(buf, payload.aggro);
                ByteBufCodecs.VAR_INT.encode(buf, payload.mobAggro);
                buf.writeByte(payload.stage);
                buf.writeByte(payload.attack);
                buf.writeLong(payload.walkTarget);
                int pathCount = Math.min(payload.path.length, MAX_PATH);
                ByteBufCodecs.VAR_INT.encode(buf, pathCount);
                for (int i = 0; i < pathCount; i++) {
                    buf.writeLong(payload.path[i]);
                }
                int threatCount = Math.min(payload.threatIds.length, MAX_THREATS);
                ByteBufCodecs.VAR_INT.encode(buf, threatCount);
                for (int i = 0; i < threatCount; i++) {
                    ByteBufCodecs.VAR_INT.encode(buf, payload.threatIds[i]);
                    ByteBufCodecs.VAR_INT.encode(buf, i < payload.threatAmount.length ? payload.threatAmount[i] : 0);
                }
            }, buf -> {
                int wardenId = buf.readInt();
                int targetId = buf.readInt();
                int lockId = buf.readInt();
                int aggro = ByteBufCodecs.VAR_INT.decode(buf);
                int mobAggro = ByteBufCodecs.VAR_INT.decode(buf);
                int stage = buf.readByte();
                int attack = buf.readByte();
                long walk = buf.readLong();
                int pathCount = Math.max(0, Math.min(ByteBufCodecs.VAR_INT.decode(buf), MAX_PATH));
                long[] path = new long[pathCount];
                for (int i = 0; i < pathCount; i++) {
                    path[i] = buf.readLong();
                }
                int threatCount = Math.max(0, Math.min(ByteBufCodecs.VAR_INT.decode(buf), MAX_THREATS));
                int[] ids = new int[threatCount];
                int[] amounts = new int[threatCount];
                for (int i = 0; i < threatCount; i++) {
                    ids[i] = ByteBufCodecs.VAR_INT.decode(buf);
                    amounts[i] = ByteBufCodecs.VAR_INT.decode(buf);
                }
                return new WardenDebugPayload(wardenId, targetId, lockId, aggro, mobAggro,
                        stage, attack, walk, path, ids, amounts);
            });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
