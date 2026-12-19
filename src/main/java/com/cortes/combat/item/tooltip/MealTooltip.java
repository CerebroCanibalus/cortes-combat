package com.cortes.combat.item.tooltip;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * Una linea del tooltip de comida con su sprite: saciedad o saturacion. (o_o)
 *
 * <p>El sprite se dibuja en el cliente al lado del texto ({@code MealTooltipClient}), del tamano
 * de un icono de inventario, igual que la linea de la lente del Colimador. (o_o)</p>
 *
 * @param kind  {@link #SATIETY} o {@link #SATURATION}
 * @param value segundos de digestion o puntos extra
 */
public record MealTooltip(int kind, int value) implements TooltipComponent {

    public static final int SATIETY = 0;
    public static final int SATURATION = 1;
}
