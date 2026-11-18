package com.cortes.combat.hands;

import com.cortes.combat.CortesCombat;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;

/**
 * The server's half of the rule: a weapon of two hands takes both, and the game is told.
 *
 * <p><b>Tres puertas y una sola regla.</b> El slot de la offhand se niega ({@code
 * OffhandSlotMixin}), el swap se cancela (este evento) y la red de seguridad revisa las manos
 * de cada jugador ({@code CombatTicker}). Las tres preguntan lo mismo a
 * {@link com.cortes.combat.core.weapon.HandRules}, y por eso no pueden discrepar.</p>
 *
 * <p><b>El server es el que decide.</b> El cliente puede mentir y el juego lo sabe: un slot
 * que se grisara en el cliente y no en el server dejaria pasar el item con un cliente
 * modificado. Por eso la red de seguridad esta aqui y no en el cliente.</p>
 *
 * <p><b>Y la red de seguridad no es un extra.</b> Hay caminos que no pasan por el slot ni por
 * el swap: elegir en la hotbar un arma de dos manos con un escudo en la offhand deja al
 * jugador con dos cosas, y el juego no lo va a impedir por si solo. Por eso el equipo cambia
 * dispara la comprobacion.</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class HandEnforcement {

    private HandEnforcement() {
    }

    /**
     * The equipment of a living entity changed.
     *
     * <p><b>Solo la main.</b> La offhand cambiada la mira el slot (que ya la refuse) y la
     * red; lo que la red no puede ver es el cambio de la MAIN: elegir una alabarda en la
     * hotbar con un escudo en la offhand es un cambio de equipo que no pasa por ningun slot.</p>
     */
    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.MAINHAND) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        Hands.enforce(player);
    }

    /**
     * The player is swapping the two hands.
     *
     * <p><b>La pregunta es sobre el estado de despues.</b> Una alabarda en la main y un
     * escudo en la offhand no son un estado legal, asi que el swap tampoco lo es: el item
     * saltaria de mano y dejaria al jugador con dos cosas.</p>
     */
    @SubscribeEvent
    public static void onSwap(LivingSwapItemsEvent.Hands event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!Hands.swapIsLegal(player)) {
            event.setCanceled(true);
        }
    }
}
