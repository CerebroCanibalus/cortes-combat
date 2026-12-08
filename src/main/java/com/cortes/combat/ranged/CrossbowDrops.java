package com.cortes.combat.ranged;

import com.cortes.combat.item.CrossbowModuleItem;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * De donde salen los kits: <b>los Illagers los sueltan, como rareza</b>.
 *
 * <h2>Por que el mismo pool para los seis</h2>
 *
 * <p>Porque el diseno no tiene un "modulo raro": los seis son la misma clase de objeto y la gracia
 * es que el jugador no elige cual le toca. Un pool ponderado convertiria la suerte en una jerarquia
 * que el jugador no puede leer en ningun lado. (o_o)</p>
 *
 * <h2>El grupo, y el detalle que casi lo arruina</h2>
 *
 * <p>Se pregunta por {@code EntityTypeTags.RAIDERS}, que existe en las dos patas. <b>Ojo: el tag
 * incluye al Ravager y a la Bruja</b>, que no son Illagers; el diseno lo deja anotado y la respuesta
 * es que los dos son parte de la incursion, asi que soltar un kit esta bien contado. Filtrar por
 * {@code Illager} no se puede en 1.20.1 porque ese tag no existe. (o_o)</p>
 *
 * <p><b>El capitan no tiene bonus todavia.</b> El diseno pide +3% para el que lleva el estandarte
 * ominoso, y el estandarte no es el mismo objeto en las dos patas (en 1.21.1 hay
 * {@code Items.OMINOUS_BANNER}; en 1.20.1 es un estandarte con patron). Queda anotado como deuda
 * antes que adivinarlo, que es la regla del §14 del diseno. (mu)</p>
 */
public final class CrossbowDrops {

    /** La probabilidad por Illager, tal como la cerro el diseno. (o_o) */
    public static final float CHANCE = 0.03F;

    private CrossbowDrops() {
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        if (!mob.getType().is(EntityTypeTags.RAIDERS)) {
            return;
        }
        if (mob.getRandom().nextFloat() >= CHANCE) {
            return;
        }
        CrossbowModule module = CrossbowModule.DROPS.get(
                mob.getRandom().nextInt(CrossbowModule.DROPS.size()));
        ItemStack kit = CrossbowModuleItem.of(module);
        event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY() + 0.5D, mob.getZ(), kit));
    }
}
