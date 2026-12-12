package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Client to server: el boton derecho sobre un arma con modos. (o_o)
 *
 * <p>El stack viaja por la misma razon que en {@link SpecialPayload}: el server lo compara con
 * lo que hay de verdad en la mano antes de cambiar nada. Un arma sin modos que llegue aca se
 * ignora en silencio, que es la respuesta correcta a un intent sobre algo que no lo admite.</p>
 */
public record StanceTogglePayload(ItemStack stack) implements CustomPacketPayload {

    public static final Type<StanceTogglePayload> TYPE = new Type<>(
            ResourceIds.rl("stance_toggle"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StanceTogglePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ItemStack.STREAM_CODEC, StanceTogglePayload::stack,
                    StanceTogglePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
