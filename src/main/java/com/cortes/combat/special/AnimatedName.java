package com.cortes.combat.special;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * El nombre animado de las cosas del cosmos: una letra por componente, con el color que
 * {@link LarvikitaName} pide para el instante actual. (o_o)
 *
 * <p><b>Mismo efecto que la Larvikita, en un solo lugar.</b> El nombre se recalcula cada vez que
 * el juego lo pide, asi que el tooltip, la barra y la mochila animan sin ticker ni renderer
 * propio. (^_^)</p>
 */
public final class AnimatedName {

    private AnimatedName() {
    }

    /** Un componente con una letra de color por caracter. (o_o) */
    public static Component of(String text) {
        String safe = text == null ? "" : text;
        MutableComponent out = Component.empty();
        long now = System.currentTimeMillis();
        for (int i = 0; i < safe.length(); i++) {
            out.append(Component.literal(String.valueOf(safe.charAt(i)))
                    .withStyle(Style.EMPTY.withColor(
                            TextColor.fromRgb(LarvikitaName.colorAt(i, now)))));
        }
        return out;
    }

    /**
     * El texto traducido de una clave, con un respaldo si el idioma todavia no cargo. (o_o)
     * Un nombre que devuelve la clave cruda es peor que un respaldo honesto. (^_^)
     */
    public static Component localized(String key, String fallback, String missingPrefix) {
        String text = Component.translatable(key).getString();
        if (text == null || text.isEmpty() || text.startsWith(missingPrefix)) {
            text = fallback;
        }
        return of(text);
    }
}
