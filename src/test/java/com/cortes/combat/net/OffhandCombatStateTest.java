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

    /**
     * A weapon this build does not have is a still weapon, not a crash.
     *
     * <p><b>El caso de version skew.</b> Un server con un arma que este cliente no tiene manda
     * un ordinal pasado el fin del enum. Tirar ahi tira el paquete y con el la conexion; la
     * respuesta honesta es el perfil sin tracks, asi que el jugador se queda quieto en vez de
     * desaparecer del mundo.</p>
     */
    @Test
    @DisplayName("a weapon from a newer build is read as a weapon that does nothing")
    void anUnknownWeaponBecomesNone() {
        ByteBuf buf = Unpooled.buffer();
        buf.writeInt(7);
        buf.writeByte(200);
        buf.writeBoolean(false);
        buf.writeInt(0);

        OffhandCombatState back = OffhandCombatState.decode(buf);

        assertEquals(WeaponProfile.NONE, back.weapon(),
                "un ordinal que este build no tiene es el perfil sin tracks: un jugador cuyo arma "
                        + "no podemos nombrar sigue siendo un jugador");
    }

    /**
     * The tick count is clamped on the way in, because the clock divides by it.
     *
     * <p><b>Igual que en el estado de la main.</b> Un numero de ticks negativo hace que el
     * wind-up corra al reves, y ningun productor puede mandarlo: lo que lo puede es un packet
     * a mano o corrupto. El clamp vive en el constructor, asi que lo obtiene el lector de la
     * red y lo obtiene tambien un test.</p>
     */
    @Test
    @DisplayName("a nonsense tick count is clamped rather than believed")
    void nonsenseIsClamped() {
        ByteBuf buf = Unpooled.buffer();
        OffhandCombatState.encode(buf, new OffhandCombatState(7, WeaponProfile.SABRE, true, -50));
        OffhandCombatState back = OffhandCombatState.decode(buf);

        assertEquals(0, back.holdTicks(),
                "un hold negativo no es un hold: el wind-up divide por la duracion de la carga y "
                        + "multiplica por este, y un numero negativo hace que el arma se cogue al "
                        + "reves");
    }

    @Test
    @DisplayName("a player who is doing nothing says so")
    void aStillPlayerSaysNothing() {
        ByteBuf buf = Unpooled.buffer();
        OffhandCombatState.encode(buf, OffhandCombatState.STILL);
        OffhandCombatState back = OffhandCombatState.decode(buf);

        assertEquals(WeaponProfile.NONE, back.weapon());
        assertFalse(back.holding(), "el boton esta arriba");
        assertEquals(0, back.holdTicks(), "y no lleva ticks arriba");
    }
}
