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
    void theNumbersSurviveTheTrip() {
        BalanceSync sent = sample();
        ByteBuf buf = Unpooled.buffer();
        BalanceSync.encode(buf, sent);
        BalanceSync received = BalanceSync.decode(buf);

        assertEquals(sent.itemId(), received.itemId());
        assertEquals(sent.profile(), received.profile());
        assertEquals(sent.special(), received.special());
        assertEquals(sent.charge().canCharge(), received.charge().canCharge());
        assertEquals(sent.charge().bonus(), received.charge().bonus(), 1e-6F);
        assertEquals(sent.charge().fullChargeTicks(), received.charge().fullChargeTicks());
        assertEquals(sent.reach().distance(), received.reach().distance(), 1e-6F);
        assertEquals(sent.reach().horizontalAngle(), received.reach().horizontalAngle(), 1e-6F);
        assertEquals(sent.reach().verticalAngle(), received.reach().verticalAngle(), 1e-6F);
        assertEquals(sent.knockback().horizontal(), received.knockback().horizontal(), 1e-6F);
        assertEquals(sent.knockback().vertical(), received.knockback().vertical(), 1e-6F);
        assertEquals(sent.shotReach().distance(), received.shotReach().distance(), 1e-6F);
        assertEquals(sent.shotReach().horizontalAngle(), received.shotReach().horizontalAngle(), 1e-6F);
        assertEquals(sent.shotReach().verticalAngle(), received.shotReach().verticalAngle(), 1e-6F);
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
    void theClientAsksOncePerItem() {
        SyncedBalance.clear();
        assertNull(SyncedBalance.get("cortescombat:iron_ropera"));

        SyncedBalance.markPending("cortescombat:iron_ropera");
        assertTrue(SyncedBalance.isPending("cortescombat:iron_ropera"),
                "un item que ya se pregunto no se vuelve a preguntar");

        SyncedBalance.accept(sample());
        assertFalse(SyncedBalance.isPending("cortescombat:iron_ropera"),
                "la respuesta saca el item de la lista de pendientes");
        assertNotNull(SyncedBalance.get("cortescombat:iron_ropera"));
        assertEquals(1, SyncedBalance.size());
    }

    @Test
    void theCacheIsForThisWorldOnly() {
        SyncedBalance.clear();
        SyncedBalance.accept(sample());
        assertEquals(1, SyncedBalance.size());
        SyncedBalance.clear();
        assertEquals(0, SyncedBalance.size(),
                "los numeros del mundo anterior no son los de este");
        assertNull(SyncedBalance.get("cortescombat:iron_ropera"));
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
