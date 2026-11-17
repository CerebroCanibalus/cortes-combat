package com.cortes.combat.client;

import com.cortes.combat.net.BalanceRequestPayload;
import com.cortes.combat.net.SyncedBalance;
import com.cortes.combat.platform.CombatPackets;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * The client asks the server what a weapon does.
 *
 * <p><b>Why the client does not read its own files.</b> The balance lives in the server's
 * config. A client that reads its own copy shows the defaults while the server applies the
 * edited ones, and the tooltip is the only place where the player can check what a weapon
 * does before swinging it.</p>
 *
 * <p><b>It asks once per item.</b> The request is remembered as pending, so the tooltip
 * event -- which fires every frame the mouse rests on an item -- does not send a packet per
 * frame. The answer takes the item off the pending list.</p>
 */
public final class BalanceAsk {

    private BalanceAsk() {
    }

    /**
     * Ask about this item, unless the server already said.
     *
     * @param stack the item the client is about to show
     */
    public static void ask(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (SyncedBalance.get(id) != null || SyncedBalance.isPending(id)) {
            return;
        }
        SyncedBalance.markPending(id);
        CombatPackets.sendToServer(new BalanceRequestPayload(id));
    }
}
