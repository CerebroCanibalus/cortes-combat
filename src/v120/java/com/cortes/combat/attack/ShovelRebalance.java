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
 * El cableado 1.20.1 del recorte de la pala: el mismo delta, el evento viejo. (o_o)
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class ShovelRebalance {

    /** El id vanilla del modificador de dano, leido del bytecode de `Item.<clinit>`. (o_o) */
    private static final UUID BASE_ATTACK_DAMAGE_UUID =
            UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

    /** Lo que se le quita a la pala. Medio punto, el pedido del retune. (o_o) */
    public static final float REMOVED = RebalanceMath.SHOVEL_REMOVED;

    private ShovelRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }
        if (!event.getItemStack().is(ItemTags.SHOVELS)) {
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

    /** Que le hace el recorte a un modificador, sin stack. (o_o) */
    public static float reduced(float offset) {
        return RebalanceMath.shovelReduced(offset);
    }
}
