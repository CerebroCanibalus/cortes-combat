package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * El gemelo de 1.20.1 del paquete del debug visual del Warden: los mismos campos, en el mismo
 * orden y con los mismos topes. (o_o)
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
        int[] threatAmount) {

    /** Sin entidad: ni objetivo ni lock. (o_o) */
    public static final int NO_ENTITY = -1;

    /** Sin destino de caminata. (o_o) */
    public static final long NO_WALK = Long.MAX_VALUE;

    /** Tope de nodos de ruta que viajan en un paquete. (o_o) */
    public static final int MAX_PATH = 64;

    /** Tope de entradas de la tabla de amenaza. (o_o) */
    public static final int MAX_THREATS = 8;

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(wardenId);
        buf.writeInt(targetId);
        buf.writeInt(lockId);
        buf.writeVarInt(aggro);
        buf.writeVarInt(mobAggro);
        buf.writeByte(stage);
        buf.writeByte(attack);
        buf.writeLong(walkTarget);
        int pathCount = Math.min(path.length, MAX_PATH);
        buf.writeVarInt(pathCount);
        for (int i = 0; i < pathCount; i++) {
            buf.writeLong(path[i]);
        }
        int threatCount = Math.min(threatIds.length, MAX_THREATS);
        buf.writeVarInt(threatCount);
        for (int i = 0; i < threatCount; i++) {
            buf.writeVarInt(threatIds[i]);
            buf.writeVarInt(i < threatAmount.length ? threatAmount[i] : 0);
        }
    }

    public static WardenDebugPayload decode(FriendlyByteBuf buf) {
        int wardenId = buf.readInt();
        int targetId = buf.readInt();
        int lockId = buf.readInt();
        int aggro = buf.readVarInt();
        int mobAggro = buf.readVarInt();
        int stage = buf.readByte();
        int attack = buf.readByte();
        long walk = buf.readLong();
        int pathCount = Math.max(0, Math.min(buf.readVarInt(), MAX_PATH));
        long[] path = new long[pathCount];
        for (int i = 0; i < pathCount; i++) {
            path[i] = buf.readLong();
        }
        int threatCount = Math.max(0, Math.min(buf.readVarInt(), MAX_THREATS));
        int[] ids = new int[threatCount];
        int[] amounts = new int[threatCount];
        for (int i = 0; i < threatCount; i++) {
            ids[i] = buf.readVarInt();
            amounts[i] = buf.readVarInt();
        }
        return new WardenDebugPayload(wardenId, targetId, lockId, aggro, mobAggro,
                stage, attack, walk, path, ids, amounts);
    }
}
