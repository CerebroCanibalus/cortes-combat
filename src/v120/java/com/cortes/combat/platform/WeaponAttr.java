package com.cortes.combat.platform;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.item.ItemStack;

import com.google.common.collect.Multimap;
import java.util.Map;

/**
 * <b>Los dos n&uacute;meros que el tooltip muestra, le&iacute;dos donde el juego los
 * calcula.</b> Da&ntilde;o = 1 + la suma de ADDITION sobre <code>ATTACK_DAMAGE</code> en MAINHAND;
 * velocidad = 4 + la suma sobre <code>ATTACK_SPEED</code>. La escala del tooltip no es
 * decoraci&oacute;n: son los n&uacute;meros contra los que el due&ntilde;o calibra a ojo, y una
 * capa autom&aacute;tica que clasifique en otra escala clasifica contra un arma que no existe.
 *
 * <p>Cuerpo 1.20.1: ac&aacute; el <code>ItemStack</code> s&iacute; devuelve un Multimap propio
 * (<code>getAttributeModifiers(EquipmentSlot)</code>, verificado con javap sobre el jar mapeado
 * 47.4.28) y las operaciones todav&iacute;a se llaman ADDITION.</p>
 */
public final class WeaponAttr {

    /** El id del modificador de velocidad del item en la MAIN: en esta pata es un UUID y el campo de vanilla es protected. (o_o) */
    private static final java.util.UUID BASE_ATTACK_SPEED_UUID =
            java.util.UUID.fromString("FA233E1C-4180-4865-B01B-BCCE9785ACA3");

    private WeaponAttr() {
    }

    /** The two numbers, already on the tooltip scale. */
    public record Hand(float damage, float speed) {
    }

    public static Hand of(ItemStack stack) {
        float damage = 1.0F;
        float speed = 4.0F;
        Multimap<Attribute, AttributeModifier> mods = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);
        for (Map.Entry<Attribute, AttributeModifier> entry : mods.entries()) {
            if (entry.getValue().getOperation() != AttributeModifier.Operation.ADDITION) {
                continue;
            }
            Attribute attribute = entry.getKey();
            if (attribute == Attributes.ATTACK_DAMAGE) {
                damage += (float) entry.getValue().getAmount();
            } else if (attribute == Attributes.ATTACK_SPEED) {
                speed += (float) entry.getValue().getAmount();
            }
        }
        return new Hand(damage, speed);
    }

    /**
     * <b>El empujón externo sobre la velocidad: lo que el jugador tiene por encima de su base,
     * sin el modificador del item en la mano.</b> Es el puente genérico del brazo que no lee el
     * atributo (la offhand sale del item): cualquier mod que sume a {@code ATTACK_SPEED} del
     * jugador cuenta, sin nombrarlo. Se excluye solo el modificador del item de la MAIN, que ya
     * está contado en la otra mano y no debe prestarse. En esta pata el id del modificador base
     * es un UUID, no un ResourceLocation. (o_o)
     */
    public static double externalSpeedup(net.minecraft.world.entity.player.Player player) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance instance =
                player.getAttribute(Attributes.ATTACK_SPEED);
        if (instance == null) {
            return 1.0D;
        }
        double base = instance.getBaseValue();
        double addition = 0.0D;
        double multipliedBase = 0.0D;
        double multipliedTotal = 1.0D;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getId().equals(BASE_ATTACK_SPEED_UUID)) {
                continue;
            }
            switch (modifier.getOperation()) {
                case ADDITION -> addition += modifier.getAmount();
                case MULTIPLY_BASE -> multipliedBase += modifier.getAmount();
                case MULTIPLY_TOTAL -> multipliedTotal *= 1.0D + modifier.getAmount();
            }
        }
        double withoutItem = (base + addition) * (1.0D + multipliedBase) * multipliedTotal;
        return withoutItem <= 0.0D || base <= 0.0D ? 1.0D : withoutItem / base;
    }
}
