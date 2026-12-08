package com.cortes.combat.attack;

import java.util.ArrayList;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

import com.cortes.combat.CortesCombat;

/**
 * One and a half points off every axe.
 *
 * <p>The axe was the weapon reported as doing ridiculous damage with few drawbacks.
 * Vanilla's axe is seven damage at one attack per second, and the mod's own copper axe
 * sits on the same baseline. Subtracting one and a half from whatever the item already
 * says cannot drift: it is a delta, and a delta has no opinion about what it is a delta
 * of.</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class AxeRebalance {

    /** The points taken off. One and a half: the design's number. */
    public static final float REMOVED =
            com.cortes.combat.weapon.RebalanceMath.AXE_REMOVED;

    private AxeRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!event.getItemStack().is(ItemTags.AXES)) {
            return;
        }
        // Over a copy of the default list, not the event's own.
        for (ItemAttributeModifiers.Entry entry
                : new ArrayList<>(event.getDefaultModifiers().modifiers())) {
            if (entry.attribute() != Attributes.ATTACK_DAMAGE
                    || entry.modifier().id() != Item.BASE_ATTACK_DAMAGE_ID) {
                continue;
            }
            event.removeModifier(Attributes.ATTACK_DAMAGE, Item.BASE_ATTACK_DAMAGE_ID);
            event.addModifier(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, reducedOf(entry),
                            AttributeModifier.Operation.ADD_VALUE),
                    entry.slot());
            return;
        }
    }

    /**
     * What the reduction does to a given offset, without a stack.
     */
    public static float reduced(float offset) {
        return com.cortes.combat.weapon.RebalanceMath.axeReduced(offset);
    }

    /** The same, off a modifier. The one the event uses, so there is only one of them. */
    private static float reducedOf(ItemAttributeModifiers.Entry entry) {
        return reduced((float) entry.modifier().amount());
    }
}