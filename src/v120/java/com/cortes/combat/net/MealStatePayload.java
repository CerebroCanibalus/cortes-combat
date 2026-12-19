package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * El gemelo de 1.20.1 de la digestión para el HUD: dos VarInt, mismo orden. (o_o)
 */
public record MealStatePayload(int satietyTicks, int saturationUnits) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(satietyTicks);
        buf.writeVarInt(saturationUnits);
    }

    public static MealStatePayload decode(FriendlyByteBuf buf) {
        return new MealStatePayload(buf.readVarInt(), buf.readVarInt());
    }
}
