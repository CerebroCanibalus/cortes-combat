package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: la digestión del jugador (saciiedad y saturación) para el HUD. (o_o)
 *
 * <p><b>El estado vive en FoodData y el cliente no lo recibe por vanilla.</b> El paquete de salud
 * de vanilla solo viaja hambre, saturación de vanilla y exhaustion; los dos números de la digestión
 * del rework son campos únicos del mixin. Este mensaje es el que los lleva, cada 5 ticks mientras
 * dura la digestión y un cero al terminar. (o_o)</p>
 *
 * <p>Mensaje nuevo y opcional al final del canal: un cliente con el jar anterior no lo conoce y
 * sigue sin subrayado, sin romper la conexión. (o_o)</p>
 */
public record MealStatePayload(int satietyTicks, int saturationUnits) implements CustomPacketPayload {

    public static final Type<MealStatePayload> TYPE = new Type<>(ResourceIds.rl("meal_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MealStatePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, MealStatePayload::satietyTicks,
                    ByteBufCodecs.VAR_INT, MealStatePayload::saturationUnits,
                    MealStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
