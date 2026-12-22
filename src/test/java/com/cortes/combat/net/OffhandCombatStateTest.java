package com.cortes.combat.net;

import com.cortes.combat.core.weapon.WeaponProfile;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That {@link OffhandCombatState}'s wire format says what it means, field for field.
 *
 * <p><b>El mismo bug que el del estado de la main, y por el mismo motivo.</b> Un campo
 * transpuesto compila, corre y anima la cosa equivocada: no es un crash ni un valor
 * imposible, son cuatro numeros plausibles cada uno en el campo del vecino. Y es invisible en
 * la unica forma en que este proyecto ha probado: nada decodifica el estado de un segundo
 * jugador hasta que hay un segundo jugador.</p>
 *
 * <p><b>Por eso este lee el buffer crudo, un campo a la vez</b>, y no hace un viaje de ida y
 * vuelta: un round trip concuerda consigo mismo sea cual sea el orden de los campos, y no
 * encuentra una transposicion.</p>
 */
class OffhandCombatStateTest {

/** Four fields, each one carrying a number no other field could carry. */
    private static OffhandCombatState everyFieldItsOwnNumber() {
        return new OffhandCombatState(4242, WeaponProfile.SABRE, true, 31);
    }

@Test
    @DisplayName("each field lands on the wire where its own name says it should")
    void eachFieldLandsWhereItsNameSays() {
        ByteBuf buf = Unpooled.buffer();
        OffhandCombatState.encode(buf, everyFieldItsOwnNumber());

        assertEquals(4242, buf.readInt(), "entityId");
        assertEquals(WeaponProfile.SABRE.ordinal(), buf.readByte(), "weapon");
        assertTrue(buf.readBoolean(), "holding");
        assertEquals(31, buf.readInt(), "holdTicks");
        assertEquals(0, buf.readableBytes(), "and nothing after it");
    }

@Test
    @DisplayName("the decoder puts every field back on the one it came from")
    void theDecoderPutsEveryFieldBack() {
        OffhandCombatState state = everyFieldItsOwnNumber();
        ByteBuf buf = Unpooled.buffer();
        OffhandCombatState.encode(buf, state);
        OffhandCombatState back = OffhandCombatState.decode(buf);

        assertEquals(0, buf.readableBytes(),
                "the codec left " + buf.readableBytes() + " bytes unread. A codec that writes more "
                        + "than it reads grows the buffer on every packet until the connection "
                        + "stalls, and nothing about it throws");
        assertEquals(state.entityId(), back.entityId(), "entityId");
        assertEquals(state.weapon(), back.weapon(), "weapon");
        assertEquals(state.holding(), back.holding(), "holding");
        assertEquals(state.holdTicks(), back.holdTicks(), "holdTicks");
    }
}
