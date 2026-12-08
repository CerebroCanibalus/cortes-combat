package com.cortes.combat.client;

import com.cortes.combat.ranged.CrossbowDuelRules;
import com.cortes.combat.ranged.CrossbowDuelRules.Action;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

/**
 * Con una ballesta en cada mano, <b>quien usa el boton derecho</b>: la parte que toca el juego.
 *
 * <p>La tabla vive en {@link CrossbowDuelRules} y se prueba en una JVM pelada. Aca solo se leen
 * las dos manos y se ejecuta la accion que la tabla eligio -- y {@code FIRE_BOTH} es la unica que
 * necesita dos llamadas en la misma apretada. (o_o)</p>
 *
 * <h2>Por que redirigir el {@code useItem} y no reescribir la tecla</h2>
 *
 * <p>Porque {@code Minecraft#startUseItem} resuelve el click en un orden que no se puede perder:
 * entidad, bloque, item. Reescribir el metodo entero seria reescribir ese orden, y con el se irian
 * abrir cofres y colocar bloques. Redirigir la ultima llamada -- la que usa el item -- cambia
 * <b>solo</b> que mano lo usa, y deja el mundo como estaba. (^_^)</p>
 *
 * <p><b>Las dos a la vez son dos paquetes, no un paquete nuevo.</b> Vanilla ya sabe disparar una
 * hand por vez; el duelo solo manda las dos en el mismo tick, y el server procesa cada una con su
 * propia mano. Un payload nuevo para "disparar las dos" tendria que reimplementar el disparo. (o_o)</p>
 */
public final class CrossbowDuel {

    private CrossbowDuel() {
    }

    /**
     * El click derecho sobre un item, con la mano (o las manos) que correspondan.
     *
     * @param hand la mano que vanilla iba a usar en esta vuelta del bucle
     */
    public static InteractionResult press(MultiPlayerGameMode mode, Player player,
                                          InteractionHand hand) {
        if (!(player instanceof LocalPlayer) || hand == InteractionHand.OFF_HAND) {
            // **La segunda vuelta del bucle es de vanilla.** Si la accion elegida fallo, dejar
            // que la offhand intente lo suyo es lo que ya hacia el juego; volver a enrutar aca
            // seria pedirle dos veces lo mismo. (o_o)
            return mode.useItem(player, hand);
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        boolean mainBow = main.getItem() instanceof CrossbowItem;
        boolean offBow = off.getItem() instanceof CrossbowItem;
        if (!mainBow && !offBow) {
            return mode.useItem(player, hand);
        }
        boolean mainLoaded = mainBow && CrossbowItem.isCharged(main);
        boolean offLoaded = offBow && CrossbowItem.isCharged(off);
        boolean mainAmmo = mainBow && !player.getProjectile(main).isEmpty();
        boolean offAmmo = offBow && !player.getProjectile(off).isEmpty();
        Action action = CrossbowDuelRules.decide(mainBow, mainLoaded, mainAmmo,
                offBow, offLoaded, offAmmo, player.isShiftKeyDown());
        return switch (action) {
            case FIRE_BOTH -> {
                // **Primero la main y despues la off, y la segunda solo si la primera salio.**
                // Un disparo que el cliente predijo y el server rechazo no debe llevarse la
                // segunda mano en el mismo click. (o_o)
                InteractionResult first = mode.useItem(player, InteractionHand.MAIN_HAND);
                if (first.consumesAction()) {
                    mode.useItem(player, InteractionHand.OFF_HAND);
                }
                yield first;
            }
            case FIRE_MAIN, LOAD_MAIN -> mode.useItem(player, InteractionHand.MAIN_HAND);
            case FIRE_OFF, LOAD_OFF -> mode.useItem(player, InteractionHand.OFF_HAND);
            case NONE -> mode.useItem(player, hand);
        };
    }
}
