package com.cortes.combat.net;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the server told this client about the weapons it is showing.
 *
 * <p><b>The client asks, it does not guess.</b> The balance lives in the server's config, and
 * a client that reads its own copy shows the defaults while the server applies something
 * else -- and the tooltip is the only place the player can check what a weapon does.</p>
 *
 * <p><b>One message per item, and only for the items the client is about to show.</b> The
 * player swaps weapons and the client asks about the new one; the player hovers a sword in the
 * inventory and the client asks about that one. Most of the traffic is one small message per
 * weapon swap.</p>
 *
 * <p><b>The pending set is what keeps the request from repeating.</b> Without it, the tooltip
 * event -- which fires every frame the mouse rests on an item -- would send a packet per
 * frame. The item is remembered as asked for, and the answer takes it off the list.</p>
 */
public final class SyncedBalance {

    private static final Map<String, BalanceSync> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();

    private SyncedBalance() {
    }

    /** The answer arrived: remember it and stop asking. */
    public static void accept(BalanceSync sync) {
        if (sync == null || sync.itemId() == null) {
            return;
        }
        CACHE.put(sync.itemId(), sync);
        PENDING.remove(sync.itemId());
    }

    /** What the server said about this item, or {@code null} if it said nothing. */
    public static BalanceSync get(String itemId) {
        return itemId == null ? null : CACHE.get(itemId);
    }

    /** Whether this item was already asked for and has not answered yet. */
    public static boolean isPending(String itemId) {
        return itemId != null && PENDING.contains(itemId);
    }

    /** The item is now on its way: do not ask again until the answer comes. */
    public static void markPending(String itemId) {
        if (itemId != null) {
            PENDING.add(itemId);
        }
    }

    /** The world changed: what the last world said about the weapons is not about these. */
    public static void clear() {
        CACHE.clear();
        PENDING.clear();
    }

    /** How many items the cache holds. For the tests and the debug command. */
    public static int size() {
        return CACHE.size();
    }

    /** The numbers, as the combat system wants them. */
    public static com.cortes.combat.attack.WeaponStats toStats(BalanceSync sync) {
        return com.cortes.combat.attack.WeaponStats.ofSynced(
                sync.profile(), sync.reach(), sync.charge(), sync.special(),
                sync.knockback(), sync.shotReach());
    }
}
