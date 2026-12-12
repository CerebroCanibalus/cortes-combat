package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * El gemelo de 1.20.1: el id y el aggro, en el mismo orden que el de 1.21.1. (o_o)
 *
 * <p>{@code entityId} va como {@code VarInt} y {@code aggro} tambien, con signo: {@code -1} es
 * "vuelve al reloj de vanilla". Mismo contrato que la otra pata, distinta puerta. (o_o)</p>
 */
public record WardenAggroPayload(int entityId, int aggro) {

    /** El latido vuelve al reloj de vanilla: rework apagado o jefe ya empezado. (o_o) */
    public static final int VANILLA = -1;

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(aggro);
    }

    public static WardenAggroPayload decode(FriendlyByteBuf buf) {
        return new WardenAggroPayload(buf.readVarInt(), buf.readVarInt());
    }
}
