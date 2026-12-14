package com.cortes.combat.net;

import com.cortes.combat.attack.WeaponStats;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * The server's answer to "what does this item fight with?".
 *
 * <p><b>Only for the items the player can see.</b> The client asks about the weapon in its
 * hand and about the one under the cursor in the inventory, and the server checks: is there
 * an item with that id in the player's hands or in its inventory? Without the check, the
 * message would be a way to ask about the whole registry, one item at a time.</p>
 *
 * <p><b>The answer is what the server resolved</b>, which is the same object the server
 * applies to the swing. That is the whole point: the tooltip and the hit read the same
 * numbers, so they cannot disagree.</p>
 */
public final class BalanceAnswers {

    private BalanceAnswers() {
    }

    /**
     * The balance of an item the player can see, or {@code null} when it cannot see it.
     *
     * @param player the one asking
     * @param itemId the registry id it is asking about
     */
    public static BalanceSync of(ServerPlayer player, String itemId) {
        ItemStack stack = visible(player, itemId);
        if (stack == null) {
            return null;
        }
        WeaponStats stats = WeaponStats.of(stack);
        // **`declaredShotReach` y no `shotReach`.** El accessor cae al cono de melee cuando el arma
        // no tiene uno, y mandarlo por la red le dice al cliente que CADA arma tiene un segundo
        // cono con el alcance que tenia en ese instante: el marcador del cliente lo usa antes que
        // al alcance real y no lo mueve ninguna postura. (o_o)
        return new BalanceSync(itemId, stats.profile(), stats.reach(), stats.charge(),
                stats.special(), stats.knockback(), stats.declaredShotReach());
    }

    /** The stack with that id, if the player is holding or carrying it. */
    private static ItemStack visible(ServerPlayer player, String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return null;
        }
        ItemStack main = player.getMainHandItem();
        if (matches(main, itemId)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (matches(off, itemId)) {
            return off;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (matches(stack, itemId)) {
                return stack;
            }
        }
        return null;
    }

    private static boolean matches(ItemStack stack, String itemId) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(itemId);
    }
}
