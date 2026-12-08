package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Cliente al servidor: los dos botones del par del Guardian, juntos, abajo o no. (^_^)
 *
 * <p><b>El paquete lleva la INTENCION y no un evento de press.</b> El server reconcilia el borde
 * contra el boton fisico, que es la leccion del hold pegado cuando la ventana pierde el foco: si
 * el cliente mandara "empezo" y "termino" por separado, un "termino" perdido dejaria el ataque
 * cargado para siempre.</p>
 */
public record WardenSonicPayload(boolean bothHeld) implements CustomPacketPayload {

    public static final Type<WardenSonicPayload> TYPE = new Type<>(
            ResourceIds.rl("warden_sonic"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenSonicPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, WardenSonicPayload::bothHeld,
                    WardenSonicPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
