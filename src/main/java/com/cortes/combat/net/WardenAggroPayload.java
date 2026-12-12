package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor a cliente: <b>cuanta aggro tiene este Warden en la fase 1</b>, para el latido. (o_o)
 *
 * <p><b>El aggro vive en el servidor y el corazon late en el cliente.</b> El medidor es NBT de
 * servidor (ver {@code WardenPhase}); el sonido del pecho lo pone el cliente de vanilla con un
 * reloj que lee la furia VANILLA, que el rework apaga en el escondite. Sin este dato, el cliente no
 * tiene con que latir: el Warden se queda con el corazon mas lento posible aunque este a un punto de
 * abrir la pelea. Mandarlo es lo que convierte el aggro en algo que se OYE. (o_o)</p>
 *
 * <p><b>Se manda una vez por muestreo (cada segundo) y no en cada cambio.</b> El medidor solo cambia
 * en ese muestreo, y el refresco hace que un paquete perdido no deje al cliente con un latido viejo:
 * cada mensaje es la verdad completa. (o_o)</p>
 *
 * <p><b>{@link #VANILLA} es el valor de "no es tuyo".</b> Cuando el rework esta apagado no se manda
 * nada, y cuando la pelea de jefe empieza se manda {@code -1}: el cliente devuelve el reloj al
 * calculo de vanilla (que ahi si tiene furia de verdad). Un valor fuera de rango se lee como
 * vanilla, que es la respuesta segura ante un mensaje de una version futura. (o_o)</p>
 */
public record WardenAggroPayload(int entityId, int aggro) implements CustomPacketPayload {

    /** El latido vuelve al reloj de vanilla: rework apagado o jefe ya empezado. (o_o) */
    public static final int VANILLA = -1;

    public static final Type<WardenAggroPayload> TYPE =
            new Type<>(ResourceIds.rl("warden_aggro"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WardenAggroPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, WardenAggroPayload::entityId,
                    // Con signo a proposito: -1 es VANILLA y no un aggro negativo. (o_o)
                    ByteBufCodecs.VAR_INT, WardenAggroPayload::aggro,
                    WardenAggroPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
