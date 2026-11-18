package com.cortes.combat.net;

import net.minecraft.network.FriendlyByteBuf;

/**
 * The 1.20.1 twin of the off hand combat state. Four fields, delegated to the shared
 * {@code OffhandCombatState} encode/decode.
 *
 * <p>1.20.1 has no {@code CustomPacketPayload}, so the message is a plain record with a
 * hand-written encoder. <b>No hay una segunda opinion sobre el orden de los campos</b>, porque
 * hay una sola implementacion de el.</p>
 */
public record OffhandCombatStatePayload(OffhandCombatState state) {

    public void encode(FriendlyByteBuf buf) {
        OffhandCombatState.encode(buf, state);
    }

    public static OffhandCombatStatePayload decode(FriendlyByteBuf buf) {
        return new OffhandCombatStatePayload(OffhandCombatState.decode(buf));
    }
}
