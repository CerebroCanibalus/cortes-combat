package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>los dos numeros de la comida que el cliente necesita para sus textos</b>
 * (tooltip y subrayado plateado). (o_o)
 *
 * <p><b>Mensaje NUEVO y no un campo mas de {@code ServerSettingsPayload}.</b> Cambiar la forma de
 * un payload existente rompe a un cliente con el jar anterior; uno nuevo, opcional y al final de
 * la lista del canal, lo ignora un cliente viejo y no mueve ningun id de Forge. (o_o)</p>
 *
 * @param survivalRework           si el rework de comida esta activo en el server (o_o)
 * @param satietyTicksPerNutrition ticks de digestion por punto de nutricion (para los segundos del
 *                                 tooltip y la fraccion del subrayado) (o_o)
 */
public record MealSettingsPayload(boolean survivalRework, int satietyTicksPerNutrition)
        implements CustomPacketPayload {

    public static final Type<MealSettingsPayload> TYPE =
            new Type<>(ResourceIds.rl("meal_settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MealSettingsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, MealSettingsPayload::survivalRework,
                    ByteBufCodecs.VAR_INT, MealSettingsPayload::satietyTicksPerNutrition,
                    MealSettingsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
