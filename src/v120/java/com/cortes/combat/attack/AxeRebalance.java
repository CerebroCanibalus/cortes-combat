package com.cortes.combat.attack;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.weapon.RebalanceMath;

/**
 * The 1.20.1 wiring of the axe's reduction. Same delta, older event.
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class AxeRebalance {

    /** Vanilla's damage modifier id, read out of `Item.<clinit>` bytecode. */
    private static final UUID BASE_ATTACK_DAMAGE_UUID =
            UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

    /** The points taken off. One and a half: the design's number. */
    public static final float REMOVED = RebalanceMath.AXE_REMOVED;

    private AxeRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }
        if (!event.getItemStack().is(ItemTags.AXES)) {
            return;
        }
        for (AttributeModifier modifier
                : new ArrayList<>(event.getModifiers().get(Attributes.ATTACK_DAMAGE))) {
            if (!modifier.getId().equals(BASE_ATTACK_DAMAGE_UUID)) {
                continue;
            }
            event.removeModifier(Attributes.ATTACK_DAMAGE, modifier);
            event.addModifier(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                            reduced((float) modifier.getAmount()),
                            AttributeModifier.Operation.ADDITION));
            return;
        }
    }

    /**
     * What the reduction does to a given offset, without a stack.
     */
    public static float reduced(float offset) {
        return RebalanceMath.axeReduced(offset);
    }
}