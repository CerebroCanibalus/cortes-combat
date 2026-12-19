package com.cortes.combat.attack;

import java.util.ArrayList;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.weapon.RebalanceMath;

/**
 * El rework de la azada: velocidad media-lenta y dano por tier. (o_o)
 *
 * <h2>Que estaba mal</h2>
 *
 * <p>La azada de vanilla tiene el modificador de dano en <b>0 en todos los tiers</b> (el
 * {@code attackDamage} negativo y el bonus del tier se cancelan), y el delta viejo le sumaba lo
 * mismo a todas: 4 de dano para todas, con una velocidad que subia por tier hasta 4 golpes por
 * segundo en diamante y netherite. Ahora el dano sale del <b>tier</b> (4 + 2 * bonus: wood/gold
 * 4, cobre 5, stone 6, iron 8, diamond 10, netherite 12) y la velocidad es una sola para todas:
 * {@link RebalanceMath#HOE_ATTACK_SPEED} (1,2 golpes por segundo). (o_o)</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class HoeRebalance {

    /** El delta viejo, conservado para azadas ajenas que no son TieredItem. (o_o) */
    public static final float ADDED = RebalanceMath.HOE_ADDED;

    private HoeRebalance() {
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        if (!event.getItemStack().is(ItemTags.HOES)) {
            return;
        }
        float tierBonus = event.getItemStack().getItem() instanceof TieredItem tiered
                ? tiered.getTier().getAttackDamageBonus()
                : Float.NaN;
        // Over a copy of the default list, not the event's own: removing from a list the caller is
        // iterating is a concurrent modification with no useful message. (o_o)
        for (ItemAttributeModifiers.Entry entry
                : new ArrayList<>(event.getDefaultModifiers().modifiers())) {
            if (entry.attribute() == Attributes.ATTACK_DAMAGE
                    && entry.modifier().id() == Item.BASE_ATTACK_DAMAGE_ID) {
                event.removeModifier(Attributes.ATTACK_DAMAGE, Item.BASE_ATTACK_DAMAGE_ID);
                // **Dano absoluto por tier; delta viejo solo si el item no declara tier.** (o_o)
                float amount = Float.isNaN(tierBonus)
                        ? raised((float) entry.modifier().amount())
                        : RebalanceMath.hoeDamageModifier(tierBonus);
                event.addModifier(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, amount,
                                AttributeModifier.Operation.ADD_VALUE),
                        entry.slot());
            } else if (entry.attribute() == Attributes.ATTACK_SPEED
                    && entry.modifier().id() == Item.BASE_ATTACK_SPEED_ID) {
                // **Una sola velocidad, media-lenta, para todos los tiers.** (o_o)
                event.removeModifier(Attributes.ATTACK_SPEED, Item.BASE_ATTACK_SPEED_ID);
                event.addModifier(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID,
                                RebalanceMath.hoeAttackSpeedOffset(),
                                AttributeModifier.Operation.ADD_VALUE),
                        entry.slot());
            }
        }
    }

    /** El delta viejo, sin stack: +3 al modificador. (o_o) */
    public static float raised(float offset) {
        return RebalanceMath.hoeRaised(offset);
    }
}
