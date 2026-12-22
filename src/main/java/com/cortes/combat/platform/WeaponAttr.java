package com.cortes.combat.platform;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import net.minecraft.world.item.ItemStack;

/**
 * <b>Los dos n&uacute;meros que el tooltip muestra, le&iacute;dos donde el juego los
 * calcula.</b> Da&ntilde;o = 1 + la suma de ADD_VALUE sobre <code>ATTACK_DAMAGE</code> en MAINHAND;
 * velocidad = 4 + la suma sobre <code>ATTACK_SPEED</code>. La escala del tooltip no es
 * decoraci&oacute;n: son los n&uacute;meros contra los que el due&ntilde;o calibra a ojo, y una
 * capa autom&aacute;tica que clasifique en otra escala clasifica contra un arma que no existe.
 *
 * <p>Cuerpo 1.21.1: en esta pata el <code>ItemStack</code> no devuelve un mapa propio &mdash;
 * el componente <code>ItemAttributeModifiers</code> vive dentro &mdash; y la lectura que Neo
 * ya refleja (componente + evento) es <code>forEachModifier(EquipmentSlot, ...)</code>,
 * verificada en las fuentes 21.1.250.</p>
 */
public final class WeaponAttr {

    private WeaponAttr() {
    }

    /** The two numbers, already on the tooltip scale. */
    public record Hand(float damage, float speed) {
    }

    public static Hand of(ItemStack stack) {
        float[] damage = {1.0F};
        float[] speed = {4.0F};
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attr, mod) -> {
            if (mod.operation() != AttributeModifier.Operation.ADD_VALUE) {
                return;
            }
            if (attr.is(Attributes.ATTACK_DAMAGE)) {
                damage[0] += (float) mod.amount();
            } else if (attr.is(Attributes.ATTACK_SPEED)) {
                speed[0] += (float) mod.amount();
            }
        });
        return new Hand(damage[0], speed[0]);
    }

    /**
     * <b>El empujón externo sobre la velocidad: lo que el jugador tiene por encima de su base,
     * sin el modificador del item en la mano.</b> Es el puente genérico del brazo que no lee el
     * atributo (la offhand sale del item): cualquier mod que sume a {@code ATTACK_SPEED} del
     * jugador cuenta, sin nombrarlo. Se excluye solo el modificador del item de la MAIN, que ya
     * está contado en la otra mano y no debe prestarse. (o_o)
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
            if (modifier.id().equals(net.minecraft.world.item.Item.BASE_ATTACK_SPEED_ID)) {
                continue;
            }
            switch (modifier.operation()) {
                case ADD_VALUE -> addition += modifier.amount();
                case ADD_MULTIPLIED_BASE -> multipliedBase += modifier.amount();
                case ADD_MULTIPLIED_TOTAL -> multipliedTotal *= 1.0D + modifier.amount();
            }
        }
        double withoutItem = (base + addition) * (1.0D + multipliedBase) * multipliedTotal;
        return withoutItem <= 0.0D || base <= 0.0D ? 1.0D : withoutItem / base;
    }
}
