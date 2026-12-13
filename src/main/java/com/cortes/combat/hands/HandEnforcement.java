package com.cortes.combat.hands;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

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
        // **Un par de guantes se pone con un solo F.** Ver HandRules#splitsGloveSwap: el stack de
        // dos se parte (uno a la offhand, el resto se queda) en vez de saltar entero y dejar una
        // mano cargada y la otra vacia. El estado que deja -- guante y guante -- es la pareja, que
        // es legal, asi que no pasa por la puerta de legalidad de abajo. (o_o)
        if (splitGloveSwap(event, player)) {
            return;
        }
        if (!Hands.swapIsLegal(player)) {
            event.setCanceled(true);
        }
    }

    /**
     * Si este F parte un stack de guantes, reescribe el swap y devuelve {@code true}. (o_o)
     *
     * <p>El evento trae lo que va a cada mano; se le entrega <b>un</b> guante a la offhand y
     * el resto (el mismo stack menos uno) a la main. Los dos salen de {@code copyWithCount}, asi
     * que los componentes -- el encantamiento, el tier -- viajan intactos y no se duplica nada:
     * la suma sigue siendo la del stack original.</p>
     */
    private static boolean splitGloveSwap(LivingSwapItemsEvent.Hands event, Player player) {
        ItemStack main = player.getMainHandItem();
        if (WeaponStats.of(main).profile() != WeaponProfile.GUANTES) {
            return false;
        }
        if (!HandRules.splitsGloveSwap(main.getCount(), player.getOffhandItem().isEmpty())) {
            return false;
        }
        ItemStack one = main.copyWithCount(1);
        ItemStack rest = main.copyWithCount(main.getCount() - 1);
        event.setItemSwappedToOffHand(one);
        event.setItemSwappedToMainHand(rest);
        CortesCombat.LOGGER.info("[guantes] F parte el stack: uno a la offhand, {} en la main",
                rest.getCount());
        return true;
    }
}
