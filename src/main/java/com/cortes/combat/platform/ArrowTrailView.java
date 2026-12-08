package com.cortes.combat.platform;

import com.cortes.combat.ranged.ArrowTrailRules;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * El color de pocion de una flecha, detras de una fachada.
 *
 * <p><b>Por que existe.</b> En 1.21.1 una flecha de pocion es un {@code Arrow} con el componente
 * {@code POTION_CONTENTS}; en 1.20.1 es una {@code TippedArrow} con su propio {@code getColor()}.
 * El rastro necesita el numero, no el mecanismo, asi que el mecanismo vive aca y el cliente lo
 * pregunta sin saber en que version corre. (o_o)</p>
 */
public final class ArrowTrailView {

    private ArrowTrailView() {
    }

    /**
     * El color de la pocion que lleva la flecha, o {@link ArrowTrailRules#NO_POTION}.
     *
     * <p>Se lee de la pila de recogida y no del tirador: la flecha lleva encima lo que es, y el
     * tirador puede estar muerto o desconectado mientras la flecha sigue volando. (^_^)</p>
     */
    public static int potionColor(AbstractArrow arrow) {
        ItemStack stack = arrow.getPickupItemStackOrigin();
        if (stack.isEmpty()) {
            return ArrowTrailRules.NO_POTION;
        }
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents == null ? ArrowTrailRules.NO_POTION : contents.getColor();
    }

    /**
     * El color de la pocion que lleva un lanzable, o {@link ArrowTrailRules#NO_POTION}.
     *
     * <p>La misma pregunta que la flecha, sobre otro tipo: una pocion lanzada tambien deja estela,
     * y su color tiene que ser el de la pocion. (o_o)</p>
     */
    public static int potionColor(ThrownPotion potion) {
        PotionContents contents = potion.getItem().get(DataComponents.POTION_CONTENTS);
        return contents == null ? ArrowTrailRules.NO_POTION : contents.getColor();
    }

    /**
     * Si el arma que la disparo estaba encantada.
     *
     * <p>En 1.21.1 la flecha guarda el arma (sobrevive a que el tirador cambie de item), asi que la
     * pregunta es exacta. En 1.20.1 no hay ese dato y la fachada mira la mano del tirador. (o_o)</p>
     */
    public static boolean fromEnchantedWeapon(AbstractArrow arrow) {
        ItemStack weapon = arrow.getWeaponItem();
        return weapon != null && !weapon.isEmpty() && weapon.isEnchanted();
    }
}
