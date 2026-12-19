package com.cortes.combat.item.tooltip;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * El tooltip de la ballesta y del kit: <b>que mejora es y que no se puede encantar</b>.
 *
 * <p><b>Dos hechos que el jugador no puede deducir del dibujo.</b> El color de la punta dice cual de
 * los seis kits lleva, pero el color no tiene nombre: sin esta linea, "anaranjado" es un dato que el
 * jugador tiene que aprenderse de una tabla que no esta en el juego. Y la maldicion es invisible
 * hasta que el jugador gasta una mesa de encantamientos para descubrirla -- el diseno pide que se
 * lea antes, no despues. (o_o)</p>
 *
 * <p><b>El mismo metodo contesta por el kit.</b> Un kit es "una mejora con su nombre y su porque", y
 * una ballesta con kit es "el arma y la mejora que lleva": el texto del kit es el mismo en los dos
 * lados, que es lo que hace que el jugador reconozca el nombre en el arma sin haberlo leido en el
 * cofre. (^_^)</p>
 */
public final class CrossbowTooltip {

    /**
     * El color de "no acepta encantamientos".
     *
     * <p><b>No es una maldicion, y el rojo oscuro lo hacia leer como una.</b> Es una regla del
     * arma -- la moneda con la que paga los seis kits -- y por eso tiene su propio ambar y un
     * simbolo delante, en vez del rojo de castigo. (o_o)</p>
     */
    private static final Style NO_ENCHANTMENTS = Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFC247));

    private CrossbowTooltip() {
    }

    /** Si este stack tiene lineas nuestras. (o_o) */
    public static boolean handles(ItemStack stack) {
        return stack.is(Items.CROSSBOW) || stack.is(ModItems.CROSSBOW_MODULE.get())
                || stack.is(ModItems.CROSSBOW_TEMPLATE.get());
    }

    /** Las lineas, en orden: la mejora y despues la maldicion. (o_o) */
    public static List<Component> lines(ItemStack stack) {
        List<Component> lines = new ArrayList<>(3);
        if (stack.is(ModItems.CROSSBOW_MODULE.get())) {
            CrossbowModule kit = CrossbowModuleItem.moduleOf(stack);
            if (kit == CrossbowModule.NONE) {
                lines.add(Component.translatable("tooltip.cortescombat.module.empty")
                        .withStyle(ChatFormatting.DARK_GRAY));
            } else {
                lines.add(Component.translatable(kit.nameKey())
                        .withStyle(style -> style.withColor(kit.tint() & 0xFFFFFF)));
                lines.add(Component.translatable(kit.descriptionKey())
                        .withStyle(ChatFormatting.GRAY));
            }
            return lines;
        }
        if (stack.is(ModItems.CROSSBOW_TEMPLATE.get())) {
            int level = com.cortes.combat.item.CrossbowTemplateItem.levelOf(stack);
            lines.add(Component.translatable("tooltip.cortescombat.template.level", level)
                    .withStyle(style -> style.withColor(
                            com.cortes.combat.ranged.CrossbowReinforcement.color(level))));
            lines.add(Component.translatable("tooltip.cortescombat.template.desc", level)
                    .withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (!stack.is(Items.CROSSBOW)) {
            return lines;
        }
        int level = WeaponData.crossbowLevel(stack);
        if (level > 0) {
            lines.add(Component.translatable("tooltip.cortescombat.crossbow_level", level)
                    .withStyle(style -> style.withColor(
                            com.cortes.combat.ranged.CrossbowReinforcement.color(level))));
        }
        CrossbowModule module = WeaponData.crossbowModule(stack);
        if (module != null && module != CrossbowModule.NONE) {
            lines.add(Component.translatable("tooltip.cortescombat.module_line",
                            Component.translatable(module.nameKey())
                                    .withStyle(style -> style.withColor(module.tint() & 0xFFFFFF)))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (CrossbowRules.cursed(CrossbowRework.tuning())) {
            lines.add(Component.translatable("tooltip.cortescombat.crossbow_cursed")
                    .withStyle(NO_ENCHANTMENTS));
        }
        return lines;
    }
}
