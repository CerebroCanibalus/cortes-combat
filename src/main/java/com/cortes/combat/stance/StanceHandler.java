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
            stance("ignorado: el stack de la mano no es el que viajo (" + held.getItem() + ")");
            return;
        }
        StanceSet set = ItemStances.of(held);
        if (set.isEmpty()) {
            stance("ignorado: " + held.getItem() + " no declara modos");
            return;
        }
        ActiveStance active = WeaponData.activeStance(held);
        if (active == null) {
            active = set.start();
        }
        if (active == null) {
            stance("ignorado: el set no tiene stance de nacimiento");
            return;
        }
        ActiveStance next = set.next(active.modeId(), active.stanceId());
        if (next == null || next.equals(active)) {
            stance("sin cambio: " + active + " -> " + next);
            return;
        }
        // **El componente viaja solo.** Escribirlo sobre el stack de la mano lo sincroniza el
        // contenedor; no hay payload de vuelta que mantener en paridad. (o_o)
        WeaponData.setActiveStance(held, next);
        // **Cambiar de postura no es gratis.** La ventana de 8 ticks frena y bloquea el ataque;
        // ver StanceSwitch. Va despues de escribir el componente: el coste describe un cambio
        // que ya ocurrio. (o_o)
        StanceSwitch.begin(player);
        // **La linea queda siempre, no solo con `/cc trace`**: cambiar de stance es raro y esta
        // es la unica evidencia de si el paquete llego, cual set se resolvio y a donde fue. El
        // "la pose no cambia" del playtest se diagnostica con esta linea o no se diagnostica.
        // Y ahora imprime las cifras aplicadas: "cambia de postura pero el cono no" se resuelve
        // leyendo si el spec resolvio los numeros de la stance o cayo al molde. (o_o)
        com.cortes.combat.attack.WeaponStats applied =
                com.cortes.combat.attack.WeaponStats.of(held);
        stance("modos=" + set.modes().size() + " " + active + " -> " + next
                + " alcance=" + applied.reach().distance() + "/" + applied.reach().horizontalAngle()
                + "x" + applied.reach().verticalAngle()
                + " intervalo=" + com.cortes.combat.attack.WeaponStats.stanceIntervalOrNull(held)
                + " verbos=" + set.modes().stream().map(m -> m.id() + ":" + m.verb()).toList());
    }

    private static void stance(String message) {
        org.slf4j.LoggerFactory.getLogger("cortescombat").info("[stance] {}", message);
    }
}
