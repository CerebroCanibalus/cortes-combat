package com.cortes.combat.survival;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * El cooldown de item tras comer o beber: <b>la "carga" que aparece en la ranura</b>, igual que
 * el escudo deshabilitado de vanilla. (o_o)
 *
 * <p>Va por {@code Player#getCooldowns()} ({@code ItemCooldowns}) y no por un reloj propio: es el
 * mismo embudo que consultan {@code ServerPlayerGameMode#useItem} (servidor) y
 * {@code MultiPlayerGameMode#useItem} (cliente) antes de dejar usar un item, el overlay gris de la
 * ranura lo dibuja vanilla solo, y el servidor lo sincroniza con {@code ClientboundCooldownPacket}.
 * Comer 2 s / 6 s / 10 s segun el curso y beber una pocion 3 s. (o_o)</p>
 *
 * <p>El cooldown es por <b>item</b> (como el de vanilla): despues de comer una manzana, la
 * siguiente manzana espera 2 s; otra comida distinta no esta bloqueada. (o_o)</p>
 */
public final class MealCooldown {

    private MealCooldown() {
    }

    /** Aplica el cooldown de la comida recien terminada; los ids fuera de la tabla no lo tienen. (o_o) */
    public static void afterEat(Player player, ItemStack stack) {
        int ticks = MealTable.cooldownTicks(MealItems.id(stack));
        if (ticks > 0) {
            player.getCooldowns().addCooldown(stack.getItem(), ticks);
        }
    }

    /** Aplica el cooldown de la pocion recien bebida: 3 s. (o_o) */
    public static void afterDrinkPotion(Player player, Item item) {
        player.getCooldowns().addCooldown(item, MealTable.POTION_COOLDOWN_TICKS);
    }
}
