package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>este jugador esta bajo el control mental del Warden</b>, y cuanto le queda.
 * (o_o)
 *
 * <p><b>El ruido no hace dano: te obliga a caminar hacia el.</b> Ese veredicto es del servidor (el
 * haz tiene que alcanzarte con linea de vision y lejos de la cobertura), pero el que ejecuta el
 * paseo es el cuerpo del jugador: el empuje se aplica sobre su <em>input</em>, porque la direccion
 * de la camara y las teclas viven en el cliente. El servidor manda el estado y la duracion; el
 * cliente mueve. (o_o)</p>
 *
 * <p><b>{@code ticks <= 0} o {@code wardenId <= 0} es la liberacion.</b> Llega por tres caminos:
 * se acabo el reloj, el jugador recibio dano, o parreo un ataque. Un cliente que se pierde el
 * mensaje de liberacion se suelta solo al terminar su copia del reloj, asi que el peor caso es un
 * paseo que dura lo que ya iba a durar. (o_o)</p>
 */
public record WardenMindPayload(int wardenId, int ticks) implements CustomPacketPayload {

    public static final Type<WardenMindPayload> TYPE =
            new Type<>(ResourceIds.rl("warden_mind"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenMindPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenMindPayload::wardenId,
                    ByteBufCodecs.VAR_INT, WardenMindPayload::ticks,
                    WardenMindPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
