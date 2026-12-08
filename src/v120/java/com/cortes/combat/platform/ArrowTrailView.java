package com.cortes.combat.platform;

import com.cortes.combat.ranged.ArrowTrailRules;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownPotion;

/**
 * The 1.20.1 body of the arrow potion colour.
 *
 * <p>1.20.1 has no data components: an {@code Arrow} carries its potion and answers
 * {@code getColor()} itself, with {@code -1} ({@code Arrow.NO_EFFECT_COLOR}, private) meaning "no
 * potion". Same question, older API -- see the shared twin. (o_o)</p>
 */
public final class ArrowTrailView {

    /** {@code Arrow.NO_EFFECT_COLOR} en 1.20.1: privado, asi que se repite aca. */
    private static final int NO_EFFECT_COLOR = -1;

    private ArrowTrailView() {
    }

    /** El color de la pocion que lleva la flecha, o {@code NO_POTION}. */
    public static int potionColor(AbstractArrow arrow) {
        int color = arrow instanceof Arrow plain ? plain.getColor() : NO_EFFECT_COLOR;
        return color == NO_EFFECT_COLOR ? ArrowTrailRules.NO_POTION : color;
    }

    /** El color de la pocion que lleva un lanzable, o {@code NO_POTION}. */
    public static int potionColor(ThrownPotion potion) {
        int color = net.minecraft.world.item.alchemy.PotionUtils.getColor(potion.getItem());
        return color == NO_EFFECT_COLOR ? ArrowTrailRules.NO_POTION : color;
    }

    /**
     * Si el arma que la disparo estaba encantada, mirada en la mano del tirador.
     *
     * <p><b>Es una aproximacion y se dice.</b> 1.20.1 no guarda el arma en la flecha; lo mas cerca
     * que hay es el cuerpo que la tiro. Si cambio de item mientras la flecha vuela, las chispas
     * pueden faltar o sobrar -- un detalle cosmetico, y la alternativa era un componente nuevo que
     * esta pata no tiene. (o_o)</p>
     */
    public static boolean fromEnchantedWeapon(AbstractArrow arrow) {
        net.minecraft.world.item.ItemStack weapon = arrow.getOwner()
                instanceof net.minecraft.world.entity.LivingEntity living
                ? living.getMainHandItem() : net.minecraft.world.item.ItemStack.EMPTY;
        return !weapon.isEmpty() && weapon.isEnchanted();
    }
}
