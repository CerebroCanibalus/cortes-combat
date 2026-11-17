package com.cortes.combat.platform;

import com.cortes.combat.net.BalanceSync;
import com.cortes.combat.net.SyncedBalance;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * What the server said about this item, if it said anything.
 *
 * <p><b>The one door, and it is a door and not a helper.</b> The combat system asks the same
 * question on both sides, and the answer is different on each: the server knows the balance
 * (it applied it), the client has to be told. Without this door, the client would have to
 * know about the network, and the server would have to know about the client's cache.</p>
 *
 * <p><b>On the server it always answers "nothing".</b> The server does not need the numbers
 * from the network: it has them in the pack store it just applied. A server that asked the
 * client for its own numbers would be a server trusting a client to tell it how much damage
 * a weapon does.</p>
 */
public final class BalanceBridge {

    private BalanceBridge() {
    }

    /**
     * The balance the server resolved for this item, or {@code null} when there is none.
     *
     * @param stack the stack the question is about
     */
    public static BalanceSync synced(ItemStack stack) {
        if (FMLEnvironment.dist != Dist.CLIENT || stack == null || stack.isEmpty()) {
            return null;
        }
        return SyncedBalance.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
}
