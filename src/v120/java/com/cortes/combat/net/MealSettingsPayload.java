package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * El gemelo de 1.20.1 de la config de comida para el cliente: un booleano y un VarInt. (o_o)
 */
public record MealSettingsPayload(boolean survivalRework, int satietyTicksPerNutrition) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(survivalRework);
        buf.writeVarInt(satietyTicksPerNutrition);
    }

    public static MealSettingsPayload decode(FriendlyByteBuf buf) {
        return new MealSettingsPayload(buf.readBoolean(), buf.readVarInt());
    }
}
