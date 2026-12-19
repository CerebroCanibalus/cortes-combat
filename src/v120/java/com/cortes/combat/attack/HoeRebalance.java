package com.cortes.combat.attack;

import java.util.ArrayList;
import java.util.UUID;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.TieredItem;

import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.weapon.RebalanceMath;

/**
 * El rework de la azada en la pata 1.20.1: dano por tier y una velocidad media-lenta. (o_o)
 *
 * <p>Mismo reparto que la pata 1.21.1: dano absoluto segun el tier (4 + 2 * bonus) y una sola
 * velocidad de ataque ({@link RebalanceMath#HOE_ATTACK_SPEED}). (o_o)</p>
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID)
public final class HoeRebalance {

    /** Vanilla's damage modifier id, read out of `Item.<clinit>` bytecode: the field is protected on 1.20.1. */
    private static final UUID BASE_ATTACK_DAMAGE_UUID =
            UUID.fromString("CB3F55D3-645C-4F38-A497-9C13A33DB5CF");

    /** Vanilla's attack speed modifier id, same reason. (o_o) */
    private static final UUID BASE_ATTACK_SPEED_UUID =
            UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    /** El delta viejo, conservado para azadas ajenas que no son TieredItem. (o_o) */
    public static final float ADDED = RebalanceMath.HOE_ADDED;

    private HoeRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() != EquipmentSlot.MAINHAND) {
            return;
        }
        if (!event.getItemStack().is(ItemTags.HOES)) {
            return;
        }
        float tierBonus = event.getItemStack().getItem() instanceof TieredItem tiered
                ? tiered.getTier().getAttackDamageBonus()
                : Float.NaN;
        for (AttributeModifier modifier
                : new ArrayList<>(event.getModifiers().get(Attributes.ATTACK_DAMAGE))) {
            if (!modifier.getId().equals(BASE_ATTACK_DAMAGE_UUID)) {
                continue;
            }
            event.removeModifier(Attributes.ATTACK_DAMAGE, modifier);
            float amount = Float.isNaN(tierBonus)
                    ? raised((float) modifier.getAmount())
                    : RebalanceMath.hoeDamageModifier(tierBonus);
            event.addModifier(Attributes.ATTACK_DAMAGE,
                    new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                            amount, AttributeModifier.Operation.ADDITION));
            break;
        }
        for (AttributeModifier modifier
                : new ArrayList<>(event.getModifiers().get(Attributes.ATTACK_SPEED))) {
            if (!modifier.getId().equals(BASE_ATTACK_SPEED_UUID)) {
                continue;
            }
            event.removeModifier(Attributes.ATTACK_SPEED, modifier);
            event.addModifier(Attributes.ATTACK_SPEED,
                    new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                            RebalanceMath.hoeAttackSpeedOffset(),
                            AttributeModifier.Operation.ADDITION));
            break;
        }
    }

    /** El delta viejo, sin stack: +3 al modificador. (o_o) */
    public static float raised(float offset) {
        return RebalanceMath.hoeRaised(offset);
    }
}
