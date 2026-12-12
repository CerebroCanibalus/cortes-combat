package com.cortes.combat.anim;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>esta entidad arranca tal animacion</b>, y cuanto dura. (o_o)
 *
 * <p><b>Pieza compartida de la libreria de animaciones por entidad.</b> El id del clip es una
 * cadena con namespace ({@code mod:path}): el servidor no necesita conocer la definicion, solo el
 * nombre, y el cliente la busca en su registro. La duracion en ticks le dice al cliente cuando
 * tirar el estado; el largo real de la animacion vive en la definicion. (o_o)</p>
 *
 * <p>Un {@code ticks} de cero (o negativo) es la orden de <b>cortar</b>: el cliente borra la
 * entrada y la entidad vuelve a su pose normal. (o_o)</p>
 */
public record EntityAnimationPayload(int entityId, String clip, int ticks)
        implements CustomPacketPayload {

    /**
     * El id del mensaje. Un proyecto que copie la libreria cambia esta linea y nada mas: es el
     * unico nombre de recurso que la libreria posee. (o_o)
     */
    public static final Type<EntityAnimationPayload> TYPE =
            new Type<>(ResourceIds.rl("entity_animation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EntityAnimationPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, EntityAnimationPayload::entityId,
                    ByteBufCodecs.STRING_UTF8, EntityAnimationPayload::clip,
                    ByteBufCodecs.VAR_INT, EntityAnimationPayload::ticks,
                    EntityAnimationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
