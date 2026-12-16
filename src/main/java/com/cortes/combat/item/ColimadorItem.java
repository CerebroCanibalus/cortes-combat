package com.cortes.combat.item;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * El Colimador: el taladro laser de Larvikita. (o_o)
 *
 * <p><b>Sin perfil de arma y a proposito.</b> Su verbo no es un golpe izquierdo: es el boton
 * derecho sostenido, y se resuelve en {@code Colimador}. Lo unico que la clase aporta es ser un
 * item encantable: la mesa exige pila de uno y valor de encantamiento, y el valor por defecto de
 * un item comun es cero. (^_^)</p>
 */
public final class ColimadorItem extends Item {

    /** La durabilidad del arma: se gasta muy lento, el precio real es la lente. (o_o) */
    public static final int USES = 2000;

    private ColimadorItem(Item.Properties properties) {
        super(properties);
    }

    /**
     * La unica forma de construir uno, con durabilidad. (o_o)
     * <b>Sin {@code stacksTo}: en 1.20.1 lanza si el item tiene dano</b>, y durabilidad ya
     * deja la pila en uno en las dos patas. Las propiedades llegan del registro para que la
     * pata 1.21.1 pueda colgarles el componente del viewmodel. (^_^)
     */
    public static ColimadorItem of(Item.Properties properties) {
        Item.Properties base = properties == null ? new Item.Properties() : properties;
        return new ColimadorItem(base.durability(USES));
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    /** El nombre del arma en su propio magenta astral: un color que no usa ningun otro item. (o_o) */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId()).withStyle(COLIMADOR_NAME);
    }

    private static final Style COLIMADOR_NAME =
            Style.EMPTY.withColor(TextColor.fromRgb(0xFFD14EE6));
}
