package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * El gemelo 1.20.1 del espejo del Desfase: id de entidad, amplifier y duracion en ticks. (o_o)
 *
 * <p>{@code amplifier < 0} borra la entrada en el cliente, igual que en la otra pata. (^_^)</p>
 */
public record DesfaseSyncPayload(int entityId, int amplifier, int durationTicks) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(amplifier);
        buf.writeVarInt(durationTicks);
    }

    public static DesfaseSyncPayload decode(FriendlyByteBuf buf) {
        return new DesfaseSyncPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }
}
