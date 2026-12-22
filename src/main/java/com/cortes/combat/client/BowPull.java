package com.cortes.combat.client;

import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.BowRules;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import com.cortes.combat.platform.ResourceIds;
import net.minecraft.world.item.Items;

/**
 * La cuerda del arco, <b>al ritmo de la ventana del arco</b>.
 *
 * <p><b>El bug que evita.</b> El modelo del arco se tesa con la propiedad {@code pull}, que
 * vanilla calcula como {@code ticks / 20}. Con una ventana de 12 ticks y ese denominador, el arco
 * se ve a media tension cuando el server ya cobra la potencia plena: el jugador sostiene de mas
 * porque la cuerda le miente, y el numero del diseno no se siente. (o_o)</p>
 *
 * <p><b>Se re-registra la propiedad y no se toca el modelo.</b> {@code ItemProperties.register}
 * guarda en un mapa por item: la segunda llamada reemplaza la de vanilla, y el JSON del modelo
 * ({@code item/bow.json}, con sus tres cuadros de {@code pull}) queda igual. Es el mismo mecanismo
 * con el que vanilla arma sus predicados, y corre tarde a proposito (client setup), despues de que
 * el bloque estatico de {@code ItemProperties} haya registrado el de siempre.</p>
 *
 * <p>Cliente y no comun: la propiedad la lee el modelo, y el modelo lo pide el render.</p>
 */
public final class BowPull {

    private BowPull() {
    }

    /** La puerta: se llama una vez, desde el client setup de la pata. */
    public static void install() {
        ItemProperties.register(Items.BOW, ResourceIds.mc("pull"),
                (stack, level, entity, seed) -> {
                    if (entity == null || entity.getUseItem() != stack) {
                        return 0.0F;
                    }
                    return BowRules.pullFraction(entity.getTicksUsingItem(), BowRework.tuning());
                });
    }
}
