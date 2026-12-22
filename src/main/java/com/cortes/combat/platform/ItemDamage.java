package com.cortes.combat.platform;

/**
 * The one durability payment this mod makes, named once, here.
 *
 * <p>Vanilla's sword rule generalised: one point per landed hit, through vanilla's own
 * {@code hurtAndBreak} so Unbreaking rolls, the break event, the sound and the statistics
 * all behave. 1.20.1 spells the slot as a break callback and 1.21.1 as a slot argument;
 * the call sites pay the same point either way and never spell the difference. (⌒‿⌒)</p>
 */
public final class ItemDamage {

    private ItemDamage() {
    }

    /**
     * Damages the item of the hand that threw the hit by {@code amount}, broadcasting the
     * break in that same hand if it snaps. (o_o)
     *
     * <p><b>La mano es la del golpe, no la del boton.</b> El duelo pega con las dos manos y cada
     * arma tiene que pagar su propio golpe: desgastar siempre la main dejaba a la offhand con la
     * barra intacta para siempre.</p>
     */
    public static void damage(net.minecraft.world.entity.player.Player player, int amount,
                              com.cortes.combat.core.weapon.Hand hand) {
        if (hand == com.cortes.combat.core.weapon.Hand.OFF) {
            player.getOffhandItem().hurtAndBreak(amount, player,
                    net.minecraft.world.entity.EquipmentSlot.OFFHAND);
        } else {
            damageMainHand(player, amount);
        }
    }

    /**
     * Damages the player's held item by {@code amount}, broadcasting the break in the
     * main hand if it snaps.
     */
    public static void damageMainHand(net.minecraft.world.entity.player.Player player, int amount) {
        player.getMainHandItem().hurtAndBreak(amount, player,
                net.minecraft.world.entity.EquipmentSlot.MAINHAND);
    }
}
