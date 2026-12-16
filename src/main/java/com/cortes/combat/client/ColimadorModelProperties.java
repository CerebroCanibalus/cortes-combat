package com.cortes.combat.client;

import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.platform.WeaponData;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

/**
 * El interruptor del modelo del Colimador: con lente dibuja el arma entera, sin lente la version
 * a la que le falta el cristal. (o_o)
 *
 * <p><b>Una propiedad de item y un override.</b> {@code cortescombat:empty} vale uno cuando el
 * saldo de la lente es cero; {@code models/item/colimador.json} lo consulta para cambiar al modelo
 * {@code colimador_nolente}. El saldo es un componente del stack, asi que la mano, la GUI y la
 * tercera persona leen el mismo estado. (^_^)</p>
 */
public final class ColimadorModelProperties {

    /** La propiedad que el item model de {@code colimador.json} nombra. (o_o) */
    public static final ResourceLocation EMPTY = ResourceIds.rl("empty");

    private ColimadorModelProperties() {
    }

    /** Registra el predicado una vez, despues del cliente. (o_o) */
    public static void register() {
        ItemProperties.register(com.cortes.combat.registry.ModItems.COLIMADOR.get(), EMPTY,
                (stack, level, entity, seed) ->
                        WeaponData.colimadorLens(stack) <= 0 ? 1.0F : 0.0F);
    }
}
