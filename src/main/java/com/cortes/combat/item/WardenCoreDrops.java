package com.cortes.combat.item;

import com.cortes.combat.registry.ModItems;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * The Warden drops the core of the Warden, and that core is the whole reason the gloves have a
 * tier that is not metal.
 *
 * <p><b>An event and not a loot table.</b> The vanilla Warden's table is not empty -- it drops a
 * sculk catalyst -- so writing our own table would have <em>replaced</em> that drop, and the
 * player would have lost a vanilla thing to get one of ours. The event adds to what the table
 * produced, so both drops happen.</p>
 *
 * <p><b>The roll is the Warden's own random</b>, not a static one: the project's rules forbid
 * mutable static state in gameplay, and the entity already has a random that the world seeds.</p>
 */
public final class WardenCoreDrops {

    /**
     * How often the core comes out.
     *
     * <p><b>Thirty five percent.</b> The Warden is a five hundred heart mob that can kill a
     * player in three hits, so a guaranteed drop would make it a farm and a rare one would make
     * the tier a rumour. A third of the kills is a price: three Wardens on average, and the
     * player remembers each one.</p>
     */
    public static final float CHANCE = 0.35F;

    private WardenCoreDrops() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Warden)) {
            return;
        }
        if (event.getEntity().getRandom().nextFloat() >= CHANCE) {
            return;
        }
        event.getEntity().spawnAtLocation(new ItemStack(ModItems.WARDEN_CORE.get()));
    }
}
