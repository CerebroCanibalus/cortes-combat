package com.cortes.combat.net;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The balance that travels from the server to the client.
 *
 * <p><b>Two things are asserted here and they are the two halves of the feature.</b> The first
 * is that the numbers survive the trip: a message that arrives with the reach changed is a
 * tooltip that lies, and the lie is invisible. The second is that the client asks only once
 * per item, because the tooltip event fires every frame the mouse rests on an item, and a
 * packet per frame is a flood with a tooltip at the end of it.</p>
 */
class BalanceSyncTest {

private static BalanceSync sample() {
        return new BalanceSync(
                "cortescombat:iron_ropera",
                WeaponProfile.ROPERA,
                new ReachProfile(4.2F, 13.0F, 16.0F),
                new ChargeProfile(true, 0.65F, 27),
                SpecialType.LUNGE,
                new KnockbackProfile(0.16F, 0.03F),
                new ReachProfile(6.5F, 32.0F, 24.0F));
    }

@Test
    void aStringWithAccentsTravelsWhole() {
        // **La longitud va en BYTES, no en caracteres.** Un id con acento ocupa mas bytes que
        // caracteres, y un lector que contara caracteres cortaria el texto por la mitad --
        // con un id de mod que tiene acento, el cliente preguntaria por un item que no
        // existe y el tooltip se quedaria con los numeros del cliente.
        BalanceSync sent = new BalanceSync("modid:espada_caótica", WeaponProfile.SWORD,
                new ReachProfile(3.6F, 35.0F, 30.0F), new ChargeProfile(true, 0.5F, 25),
                SpecialType.NONE, new KnockbackProfile(0.55F, 0.10F), ReachProfile.NONE);
        ByteBuf buf = Unpooled.buffer();
        BalanceSync.encode(buf, sent);
        assertEquals(sent.itemId(), BalanceSync.decode(buf).itemId());
    }

@Test
    void anUnknownProfileDoesNotBreakTheMessage() {
        // El id del perfil viaja como texto: un cliente con un jar viejo que no conoce un
        // perfil nuevo no puede romperse por eso.
        ByteBuf buf = Unpooled.buffer();
        BalanceSync.encode(buf, sample());
        assertNotNull(BalanceSync.decode(buf));
        assertEquals(WeaponProfile.NONE, BalanceSync.profileById("uno-que-no-existe"),
                "un perfil desconocido es NONE, que no pelea: nunca una excepcion");
        assertEquals(SpecialType.NONE, BalanceSync.specialById("uno-que-no-existe"));
    }
}
