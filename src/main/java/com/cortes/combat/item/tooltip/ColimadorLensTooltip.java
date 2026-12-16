package com.cortes.combat.item.tooltip;

import net.minecraft.world.inventory.tooltip.TooltipComponent;

/**
 * La linea del lente del Colimador con su sprite: los datos que viajan al componente del cliente.
 * (o_o)
 *
 * <p>El sprite se dibuja en el cliente al lado del texto ({@code ColimadorLensTooltipClient}),
 * del tamano de un icono de inventario, para que la lente colocada se vea junto al numero. (^_^)</p>
 */
public record ColimadorLensTooltip(int lens, int max) implements TooltipComponent {
}
