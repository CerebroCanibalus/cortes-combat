package com.cortes.combat.stance;

import com.cortes.combat.platform.ItemStances;
import com.cortes.combat.platform.WeaponData;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * El cambiador de stance, del lado del server. (o_o)
 *
 * <p><b>El server es el dueño del modo.</b> El cliente manda el intent y este resuelve: valida
 * que el stack sea el de la mano, que el arma tenga modos, y recien ahi escribe el componente.
 * El cliente no puede poner una postura que el arma no ofrezca porque el {@link StanceSet} es la
 * unica puerta de entrada.</p>
 */
public final class StanceHandler {

    private StanceHandler() {
    }

    /** Avanza la stance del arma en la mano, si tiene modos. (o_o) */
    public static void toggle(ServerPlayer player, ItemStack claimed) {
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty() || !WeaponData.sameStack(held, claimed)) {
            return;
        }
        StanceSet set = ItemStances.of(held);
        if (set.isEmpty()) {
            return;
        }
        ActiveStance active = WeaponData.activeStance(held);
        if (active == null) {
            active = set.start();
        }
        if (active == null) {
            return;
        }
        ActiveStance next = set.next(active.modeId(), active.stanceId());
        if (next == null || next.equals(active)) {
            return;
        }
        // **El componente viaja solo.** Escribirlo sobre el stack de la mano lo sincroniza el
        // contenedor; no hay payload de vuelta que mantener en paridad. (o_o)
        WeaponData.setActiveStance(held, next);
    }
}
