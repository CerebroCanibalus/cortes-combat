package com.cortes.combat.client;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * <b>El color del modulo</b>: la punta de la ballesta y la gema del kit.
 *
 * <h2>Una textura y seis colores</h2>
 *
 * <p>La punta ({@code upgraded_crossbow_tip}) y la gema ({@code crossbow_module_gem}) estan dibujadas
 * <b>en escala de grises</b> y el color se multiplica encima. Es la unica forma de que un modulo
 * nuevo no pida una textura nueva -- y la razon de que el jugador reconozca el modulo por el color
 * sin leer nada. (o_o)</p>
 *
 * <p><b>La segunda capa del modelo es la que se tinta</b> ({@code layer1}, {@code tintindex} 1):
 * {@code ItemModelGenerator} numera las capas en orden y el tinte se pregunta por indice. La capa
 * cero contesta {@code -1}, que es "sin tinte", y por eso la ballesta base se ve tal como se
 * dibujo. (^_^)</p>
 *
 * <p><b>Y una ballesta sin modulo devuelve alfa cero.</b> El tinte multiplica RGB y ignora el alfa,
 * asi que no habia forma de apagar la capa con el color... salvo devolver un color con alfa cero:
 * {@code ItemRenderer} lo lee con {@code FastColor.ARGB32} y escribe los cuatro canales, asi que
 * cero alfa es una capa invisible sin inventar un segundo modelo "sin punta". (o_O)</p>
 */
public final class CrossbowColors {

    /** El indice de la capa que se tinta. Cero es la base y no lleva tinte. (o_o) */
    private static final int TIP_LAYER = 1;

    private CrossbowColors() {
    }

    /** Se registra desde {@code CortesCombatClient}, en el bus del mod. (o_o) */
    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(CrossbowColors::crossbowTip, Items.CROSSBOW);
        event.register(CrossbowColors::kitGem, ModItems.CROSSBOW_MODULE.get());
    }

    private static int crossbowTip(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = WeaponData.crossbowModule(stack);
        if (module == null || module == CrossbowModule.NONE) {
            return 0x00FFFFFF;
        }
        return 0xFF000000 | module.tint();
    }

    private static int kitGem(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = CrossbowModuleItem.moduleOf(stack);
        int rgb = module == CrossbowModule.NONE ? 0xFFFFFF : module.tint();
        return 0xFF000000 | rgb;
    }
}
