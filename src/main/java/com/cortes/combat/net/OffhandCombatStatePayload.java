package com.cortes.combat.net;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: <b>one other player's</b> off hand state, so the duel can be seen.
 *
 * <p><b>Un mensaje NUEVO, y no dos campos mas en el estado de la main.</b> Cambiar la forma
 * de un payload rompe a un cliente con el jar anterior: no un crash, sino numeros plausibles
 * en los campos equivocados, que es peor. Y la pregunta es otra: esta es la <em>otra</em>
 * mano, la del duelo.</p>
 *
 * <p><b>Y es opcional.</b> Un cliente con el jar anterior no lo conoce, y si el server lo
 * mandara como obligatorio la conexion se caeria. Registrado con el registrar que DEVUELVE
 * {@code optional()}, que es una copia (verificado en el fuente de NeoForge 21.1.250,
 * {@code PayloadRegistrar#optional}).</p>
 *
 * <p>Los cuatro campos son de {@link OffhandCombatState} y no hay nada mas adentro: el record
 * tiene el estado y el codec lo envuelve en una linea.</p>
 */
public record OffhandCombatStatePayload(OffhandCombatState state) implements CustomPacketPayload {

    public static final Type<OffhandCombatStatePayload> TYPE = new Type<>(
            ResourceIds.rl("offhand_combat_state"));

    /**
     * Hand-written, for the same reason {@code PlayerCombatStatePayload} is.
     *
     * <p><b>Los cuatro campos los escribe y los lee una sola clase</b>, asi que esta linea es
     * el unico lugar donde los dos extremos podrian discrepar sobre el orden.</p>
     *
     * <p>{@code RegistryFriendlyByteBuf} es un {@code ByteBuf}, asi que pasarlo a
     * {@code OffhandCombatState.encode} es una ampliacion y no una conversion.</p>
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, OffhandCombatStatePayload>
            STREAM_CODEC = StreamCodec.of(
            // **Buffer first.** `StreamEncoder<O, T>` declara `encode(O buffer, T value)`, and
            // backwards does not fail in an obvious way -- it binds, and the error surfaces as a
            // missing method on the state.
            (buf, payload) -> OffhandCombatState.encode(buf, payload.state()),
            buf -> new OffhandCombatStatePayload(OffhandCombatState.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
