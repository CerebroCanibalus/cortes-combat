package com.cortes.combat.item;

import com.cortes.combat.special.LarvikitaName;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * La Larvikita: la piedra de los cofres de cueva y el nombre que cambia de color letra a letra.
 * (o_o)
 *
 * <p><b>El nombre se recalcula al pedirlo.</b> Cada caracter lleva su propio estilo con el color
 * que {@link LarvikitaName} pide para el instante actual, asi el tooltip y la barra del item
 * animan gris oscuro, rojo y naranja sin un renderer ni un ticker propio. (^_^)</p>
 */
public final class LarvikitaItem extends Item {

    private static final String FALLBACK = "Larvikita";

    public LarvikitaItem(Item.Properties properties) {
        super(properties);
    }

    /** La forma de construirlo en las dos patas. (o_o) */
    public static LarvikitaItem of(Item.Properties properties) {
        return new LarvikitaItem(properties == null ? new Item.Properties() : properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        String text = Component.translatable(getDescriptionId()).getString();
        if (text == null || text.isEmpty() || text.startsWith("item.")) {
            text = FALLBACK;
        }
        MutableComponent out = Component.empty();
        long now = System.currentTimeMillis();
        for (int i = 0; i < text.length(); i++) {
            out.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(
                            TextColor.fromRgb(LarvikitaName.colorAt(i, now)))));
        }
        return out;
    }
}
