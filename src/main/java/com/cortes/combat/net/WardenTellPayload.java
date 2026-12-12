package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Servidor a cliente: <b>que Warden esta cargando que ataque, y cuanto le falta</b>. (o_o)
 *
 * <p><b>Para que existe si el servidor ya manda particulas.</b> Porque el aviso tiene dos lectores
 * distintos: el que esta mirando al Warden ve el polvo en el pecho, y el cliente necesita el
 * <em>dato</em> (que ataque, cuantos ticks) para dibujar su propia version: hoy un pulso de
 * particulas que el cliente temporiza solo, mas adelante la barra de casteo. Un paquete con el
 * numero es lo que evita que la unica copia del reloj viva en el servidor y el cliente tenga que
 * adivinar. (o_o)</p>
 *
 * <p><b>Se manda cada cinco ticks, no una vez.</b> Un paquete por ataque seria mas barato y se
 * rompe distinto: si se pierde, el cliente se queda con un aviso que nunca expira. Con refresco,
 * cada mensaje es la verdad completa y el reloj local solo interpola entre dos. (o_o)</p>
 *
 * <p>{@code attack} va como <b>ordinal</b> de {@code WardenAttack} y {@code remaining} en ticks de
 * telegrafia. Un ordinal fuera de rango se lee como "sin ataque": es la respuesta segura ante un
 * mensaje de una version futura, igual que en {@link WardenSonicStatePayload}. (o_o)</p>
 */
public record WardenTellPayload(int entityId, int attack, int remaining)
        implements CustomPacketPayload {

    public static final Type<WardenTellPayload> TYPE = new Type<>(ResourceIds.rl("warden_tell"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenTellPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenTellPayload::entityId,
                    ByteBufCodecs.VAR_INT, WardenTellPayload::attack,
                    ByteBufCodecs.VAR_INT, WardenTellPayload::remaining,
                    WardenTellPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
