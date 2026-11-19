package com.cortes.combat.item;

import com.cortes.combat.registry.ModItems;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * The 1.20.1 body of the Warden's drop. Same event, same chance, same reason.
 *
 * <p>Only the imports differ: Forge's event lives in {@code net.minecraftforge.event} and its
 * bus in {@code net.minecraftforge.eventbus}. The why is in the shared twin.</p>
 */
public final class WardenCoreDrops {

    /** How often the core comes out. See the shared twin for the number and the why. */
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
