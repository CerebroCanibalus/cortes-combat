package com.cortes.combat.attack;

import java.util.ArrayList;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

import com.cortes.combat.CortesCombat;

/**
 * Medio punto menos de dano para la pala, en todos los tiers. (o_o)
 *
 * <p>El retune 1.7.1b pidio -0.5 de dano junto con +20% de radio, +10% de rango, +10% de
 * knockback y +20% de velocidad de carga. Es un delta sobre el modificador que el item ya trae,
 * igual que el hacha y la espada: asi vale para la pala de vanilla y para la de cobre sin una
 * tabla de tiers que se desincronice.</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class ShovelRebalance {

    /** Lo que se le quita a la pala. Medio punto, el pedido del retune. (o_o) */
    public static final float REMOVED =
            com.cortes.combat.weapon.RebalanceMath.SHOVEL_REMOVED;

    private ShovelRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!event.getItemStack().is(ItemTags.SHOVELS)) {
            return;
        }
        // Sobre una copia de la lista por defecto, no sobre la del evento. (o_o)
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

    /** Que le hace el recorte a un modificador, sin stack. (o_o) */
    public static float reduced(float offset) {
        return com.cortes.combat.weapon.RebalanceMath.shovelReduced(offset);
    }

    private static float reducedOf(ItemAttributeModifiers.Entry entry) {
        return reduced((float) entry.modifier().amount());
    }
}
