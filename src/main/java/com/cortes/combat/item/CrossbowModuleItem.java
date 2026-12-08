package com.cortes.combat.item;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;


/**
 * <b>El Kit de Mejora de Ballesta</b>: un item, seis mejoras.
 *
 * <h2>Por que un item con un componente</h2>
 *
 * <p>Porque el dibujo es uno: el kit base con una gema encima, y la gema esta en escala de grises y
 * se tinta con el color del modulo. Seis items serian seis texturas, seis modelos, seis recetas y
 * seis entradas de creativo para decir lo que dice una tabla. El jugador sigue viendo <em>cual</em>
 * lleva: el nombre lo dice en el tooltip y el color lo dice en el icono. (o_o)</p>
 *
 * <p><b>El color lo pinta el cliente</b> ({@code CrossbowColors}): aca solo vive el dato. El
 * servidor no sabe de colores y no tiene por que. (^_^)</p>
 */
public class CrossbowModuleItem extends Item {

    public CrossbowModuleItem(Properties properties) {
        super(properties);
    }

    /** Un kit de este modulo, listo para el inventario o para el drop. (o_o) */
    public static ItemStack of(CrossbowModule module) {
        ItemStack stack = new ItemStack(ModItems.CROSSBOW_MODULE.get());
        if (module != null && module != CrossbowModule.NONE) {
            WeaponData.setCrossbowModule(stack, module);
        }
        return stack;
    }

    /** El modulo de un stack, o {@link CrossbowModule#NONE} si no lleva ninguno. (o_o) */
    public static CrossbowModule moduleOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return CrossbowModule.NONE;
        }
        CrossbowModule module = WeaponData.crossbowModule(stack);
        return module == null ? CrossbowModule.NONE : module;
    }

    /**
     * El nombre del kit, siempre el mismo.
     *
     * <p><b>No el del modulo.</b> El item se llama "Kit de Mejora de Ballesta" en las seis
     * variantes a proposito: el jugador que rebusca en un cofre aprende un nombre, y cual mejora
     * trae lo dice la primera linea del tooltip, con su color. Un nombre por modulo seria seis
     * nombres para aprender de memoria sin ninguna ganancia. (o_o)</p>
     *
     * <p><b>Y el nombre lleva su color.</b> El kit comparte un sprite y seis gemas: sin un color
     * propio en el nombre se pierde entre los items de un cofre. El color es del ITEM, no del
     * modulo -- cual mejora trae lo sigue diciendo la primera linea del tooltip. (^_^)</p>
     */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId()).withStyle(KIT_NAME);
    }

    /** El violeta del kit: distinto de los seis tintes de modulo a proposito. (o_o) */
    private static final Style KIT_NAME = Style.EMPTY.withColor(TextColor.fromRgb(0xFF8E7BFF));

    /** Un kit se apila, pero dos modulos distintos no se mezclan solos: los separa el componente. */
    @Override
    public boolean isFoil(ItemStack stack) {
        // **Brilla, y es informacion y no adorno.** Un kit se pierde en un inventario lleno, y el
        // brillo es la unica pista de que ese cuadradito es una de las seis mejoras. (o_o)
        return moduleOf(stack) != CrossbowModule.NONE;
    }
}
