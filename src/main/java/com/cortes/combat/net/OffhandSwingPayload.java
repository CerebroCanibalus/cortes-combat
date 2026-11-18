package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * A swing of the <b>off hand</b>: the duel.
 *
 * <p><b>Un mensaje nuevo y no un campo nuevo en el {@code SwingPayload}.</b> El mensaje del
 * swing ya viaja a un cliente con un jar anterior, y cambiarle la forma rompe ese cliente: el
 * que recibe dos campos donde espera tres lee basura. Un mensaje nuevo, con su propio id, deja
 * al cliente viejo intacto -- no lo entiende y no lo manda.</p>
 *
 * <p><b>Es el mismo contrato que el del swing de la main, con la mano cambiada.</b> El press
 * abre, el release cierra y paga. La diferencia es que este lo resuelve la offhand: su arma,
 * su cono, su carga y su cooldown.</p>
 */
public record OffhandSwingPayload(int entityId, boolean pressed) implements CustomPacketPayload {

    /** The id sent when the swing found nothing. Zero is never a valid entity id. */
    public static final int NO_TARGET = 0;

    public static final Type<OffhandSwingPayload> TYPE = new Type<>(
            ResourceIds.rl("offhand_swing"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OffhandSwingPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, OffhandSwingPayload::entityId,
                    ByteBufCodecs.BOOL, OffhandSwingPayload::pressed,
                    OffhandSwingPayload::new);

    public boolean hasTarget() {
        return entityId != NO_TARGET;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
