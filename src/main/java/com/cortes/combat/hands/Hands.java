package com.cortes.combat.hands;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.HandPolicy;
import com.cortes.combat.core.weapon.HandRules;
import com.cortes.combat.core.weapon.WeaponProfile;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The impure half of the hand rules: the ones that need to look at an item or at a player.
 *
 * <p><b>La tabla es de {@link HandRules} y esta clase solo la consulta.</b> Las reglas puras
 * se prueban en una JVM pelada; lo que no se puede probar ahi es que el juego las pregunte, y
 * eso es lo que esta clase hace: la llama.</p>
 *
 * <p><b>Y el servidor es el que dice.</b> El cliente puede mentir (y el juego lo sabe), asi que
 * la regla que importa es la del server: el slot de la offhand se niega, el swap se cancela y
 * la red de seguridad saca lo que sobra.</p>
 */
public final class Hands {

    private Hands() {
    }

    /**
     * The hands of an item, read from its weapon profile.
     *
     * <p><b>Del perfil y no del item.</b> La alabarda es de dos manos la sea de madera o de
     * netherite, y un pack que quiera un arma de dos manos declara el perfil que lo es: la
     * tabla de manos vive en el molde, no en la forma del objeto.</p>
     */
    public static HandPolicy policyOf(ItemStack stack) {
        // **El arco, primero y por clase de item.** No tiene perfil porque no pelea, pero si ocupa
        // las dos manos, y la politica es la misma tabla: ver `HandRules.BOW`. (o_o)
        if (stack != null && stack.getItem() instanceof net.minecraft.world.item.BowItem) {
            return HandRules.BOW;
        }
        // **El Colimador, tambien por clase de item.** No tiene perfil porque su verbo no es un
        // golpe; pero el taladro se maneja con las dos manos, y esa es una pregunta de manos. (o_o)
        if (stack != null && stack.getItem() instanceof com.cortes.combat.item.ColimadorItem) {
            return HandRules.COLIMADOR;
        }
        if (stack == null || stack.isEmpty()) {
            // **Una mano vacia no es "un arma de una mano": es una mano.** La respuesta la da la
            // tabla, que a un perfil que no existe le responde lo que no le quita una mano a
            // nadie. Y el call site no puede tener su propia opinion sobre eso.
            return HandRules.policyOf(null);
        }
        return HandRules.policyOf(WeaponStats.of(stack).profile());
    }

    /** The hands of the weapon the player is holding in the main hand. */
    public static HandPolicy mainPolicy(Player player) {
        return player == null ? HandRules.policyOf(null) : policyOf(player.getMainHandItem());
    }

    /** The hands of the item in the off hand. */
    public static HandPolicy offPolicy(Player player) {
        return player == null ? HandRules.policyOf(null) : policyOf(player.getOffhandItem());
    }

    /**
     * Whether the main hand's weapon is taking the off hand away.
     *
     * <p><b>La pregunta del indicador.</b> Un arma de dos manos en la main se lleva la
     * izquierda: no hay segunda mano libre, ni para un escudo ni para un segundo arma.</p>
     */
    public static boolean offhandOccupied(Player player) {
        return HandRules.offhandOccupied(mainPolicy(player));
    }

    /**
     * Whether the off hand may hold this item.
     *
     * <p><b>La pregunta del click y del slot.</b> Es la misma que pregunta el arbitraje de
     * las manos: un arma de dos manos en la offhand es un arma a la que le falta la mitad, y
     * con un arma de dos manos en la main no hay segunda mano libre.</p>
     */
    public static boolean offhandAccepts(Player player, ItemStack stack) {
        return HandRules.offhandAccepts(mainPolicy(player), policyOf(stack));
    }

    /**
     * Whether these two hands are holding a legal pair.
     *
     * <p><b>La red de seguridad.</b> El slot se niega y el swap se cancela, pero hay caminos
     * que no pasan por ninguno de los dos: elegir en la hotbar un arma de dos manos con un
     * escudo en la offhand deja al jugador con dos cosas, y el juego no se lo va a impedir.
     * Por eso esta pregunta existe, y por eso la red la consulta cada tick.</p>
     */
    public static boolean handsAreLegal(Player player) {
        if (player == null) {
            return true;
        }
        return HandRules.offhandAccepts(mainPolicy(player), offPolicy(player));
    }

    /**
     * Whether swapping the two hands is legal.
     *
     * <p><b>Sobre el estado de despues.</b> Ver {@link HandRules#swapIsLegal}.</p>
     */
    public static boolean swapIsLegal(Player player) {
        if (player == null) {
            return true;
        }
        return HandRules.swapIsLegal(mainPolicy(player), offPolicy(player));
    }

    /**
     * Puts the player's hands back into a legal state.
     *
     * <p><b>Sacar lo que sobra, y no tirarlo.</b> El item de la offhand se va al inventario si
     * hay lugar, y al piso si no hay: el jugador no pierde nada por haber agarrado una alabarda,
     * y un item que desaparece por una regla es la peor forma de explicar una regla.</p>
     *
     * <p><b>Y el caso de un arma de dos manos en la offhand es el que se resuelve aqui.</b> Un
     * arma de dos manos necesita las dos manos, asi que si esta en la offhand le falta la
     * main: se cambia a la main si esta libre, y si no, al inventario.</p>
     */
    public static void enforce(Player player) {
        if (player == null) {
            return;
        }
        ItemStack off = player.getOffhandItem();
        if (off.isEmpty()) {
            return;
        }
        if (HandRules.isTwoHanded(policyOf(off))) {
            // Un arma de dos manos en la offhand: a la main, o al inventario.
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
            if (player.getMainHandItem().isEmpty()) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, off);
            } else {
                give(player, off);
            }
            return;
        }
        if (HandRules.offhandOccupied(mainPolicy(player))) {
            // La main se llevo las dos manos: lo que hay en la offhand sale.
            // **El nombre se guarda ANTES de `give`**: `Inventory#add` consume el stack que
            // entra y el mensaje decia "tu Air" en vez del item que se movio. (o_o)
            var offName = off.getHoverName();
            player.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
            give(player, off);
            // **Y el jugador se entera.** Un item que desaparece sin decir nada es la peor
            // forma de explicar una regla: el jugador pierde el escudo y no sabe por que. El
            // mensaje dice las dos cosas -- que el arma se lleva las dos manos y que el item
            // esta a salvo -- porque las dos son la misma noticia.
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.cortescombat.two_handed",
                    player.getMainHandItem().getHoverName(), offName), false);
        }
    }

    /**
     * Gives an item back to the player: the inventory if there is room, the floor if not.
     *
     * <p><b>Y el piso es la ultima parte, no la primera.</b> Un item que aparece en el piso
     * porque el inventario estaba lleno se pierde de verdad si el jugador no lo ve, y por eso
     * primero se busca un lugar.</p>
     */
    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        // **El inventario primero y el piso despues.** `Inventory#add` deja en el stack lo
        // que no entra, asi que despues de la llamada el stack ES lo que sobra.
        player.getInventory().add(stack);
        if (!stack.isEmpty()) {
            player.drop(stack, false);
        }
    }
}
