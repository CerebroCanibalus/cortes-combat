package com.cortes.combat.ranged;

import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.item.CrossbowTemplateItem;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * De donde salen los kits y las plantillas: <b>los Illagers los sueltan, como rareza</b>.
 *
 * <h2>Dos drops independientes</h2>
 *
 * <p>El kit sigue saliendo al 3% de cualquier {@code #minecraft:raiders} con el pool parejo de los
 * diez modulos. La plantilla de refuerzo tiene su propia tabla por tipo de Illager: cuanto mas
 * dificil, mas chance y mejor nivel (1 a 4); el capitan de la incursion duplica la chance y suma
 * un nivel (tope 4). Un mismo Illager puede soltar las dos cosas. (o_o)</p>
 *
 * <p><b>El capitan se reconoce por el estandarte en la cabeza</b>, que es el unico dato igual en
 * las dos patas (1.21.1 no tiene el metodo {@code Raider#isCaptain} en 1.20.1). Se pregunta si el
 * item del casco es un {@code BannerItem}. (o_o)</p>
 */
public final class CrossbowDrops {

    /** La probabilidad del kit por Illager, tal como la cerro el diseno. (o_o) */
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
        boolean captain = mob.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof BannerItem;
        // **El kit: 3% parejo entre los diez.** (o_o)
        if (mob.getRandom().nextFloat() < CHANCE) {
            CrossbowModule module = CrossbowModule.DROPS.get(
                    mob.getRandom().nextInt(CrossbowModule.DROPS.size()));
            ItemStack kit = CrossbowModuleItem.of(module);
            event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY() + 0.5D, mob.getZ(), kit));
        }
        // **La plantilla: tabla por tipo, con el capitan duplicando y subiendo un nivel.** (o_o)
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getPath();
        CrossbowReinforcement.IllagerKind kind = CrossbowReinforcement.kindOf(path);
        if (kind != null
                && mob.getRandom().nextFloat() < CrossbowReinforcement.chance(kind, captain)) {
            int templateLevel = CrossbowReinforcement.rollLevel(kind,
                    mob.getRandom().nextFloat(), captain);
            ItemStack template = CrossbowTemplateItem.of(templateLevel);
            event.getDrops().add(new ItemEntity(level, mob.getX(), mob.getY() + 0.5D, mob.getZ(),
                    template));
        }
    }
}
