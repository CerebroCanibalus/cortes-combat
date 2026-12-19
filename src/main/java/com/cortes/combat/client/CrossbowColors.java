package com.cortes.combat.client;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * <b>El color del modulo y del nivel</b>: la punta de la ballesta, la gema del kit, la capa de
 * nivel de la ballesta y la de la plantilla.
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
 *
 * <p><b>El nivel es la capa dos</b> ({@code layer2}, {@code tintindex} 2, {@code crossbow_level}):
 * la ballesta de vanilla dibuja su franja de nivel en el arma misma, igual que la punta del modulo.
 * Sin plantilla devuelve alfa cero; con nivel, el color del nivel. La plantilla tiene su propia
 * capa uno ({@code crossbow_template_level}) con el mismo color. (o_o)</p>
 */
public final class CrossbowColors {

    /** El indice de la capa de la punta (el modulo). Cero es la base y no lleva tinte. (o_o) */
    private static final int TIP_LAYER = 1;

    /** El indice de la capa del nivel de refuerzo en la ballesta. (o_o) */
    private static final int LEVEL_LAYER = 2;

    private CrossbowColors() {
    }

    /** Se registra desde {@code CortesCombatClient}, en el bus del mod. (o_o) */
    public static void register(RegisterColorHandlersEvent.Item event) {
        event.register(CrossbowColors::crossbowTip, Items.CROSSBOW);
        event.register(CrossbowColors::kitGem, ModItems.CROSSBOW_MODULE.get());
        event.register(CrossbowColors::templateLevel, ModItems.CROSSBOW_TEMPLATE.get());
    }

    private static int crossbowTip(ItemStack stack, int tint) {
        if (tint == TIP_LAYER) {
            CrossbowModule module = WeaponData.crossbowModule(stack);
            if (module == null || module == CrossbowModule.NONE) {
                return 0x00FFFFFF;
            }
            return 0xFF000000 | module.tint();
        }
        if (tint == LEVEL_LAYER) {
            int level = WeaponData.crossbowLevel(stack);
            if (level <= 0) {
                return 0x00FFFFFF;
            }
            return 0xFF000000 | com.cortes.combat.ranged.CrossbowReinforcement.color(level);
        }
        return -1;
    }

    private static int kitGem(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        CrossbowModule module = CrossbowModuleItem.moduleOf(stack);
        int rgb = module == CrossbowModule.NONE ? 0xFFFFFF : module.tint();
        return 0xFF000000 | rgb;
    }

    /** La capa de nivel de la plantilla se tinta con el color de su nivel. (o_o) */
    private static int templateLevel(ItemStack stack, int tint) {
        if (tint != TIP_LAYER) {
            return -1;
        }
        int level = com.cortes.combat.item.CrossbowTemplateItem.levelOf(stack);
        return 0xFF000000 | com.cortes.combat.ranged.CrossbowReinforcement.color(level);
    }
}
