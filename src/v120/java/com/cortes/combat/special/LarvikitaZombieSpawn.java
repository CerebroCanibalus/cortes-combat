package com.cortes.combat.special;

import com.cortes.combat.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Gemelo 1.20.1 del zombie rarisimo de la Larvikita. (o_o)
 *
 * <p>Mismo azar y mismo equipo; cambian el paquete del evento y la forma de encantar, que en
 * 1.20.1 es directa sobre el stack. La explicacion vive en el gemelo compartido. (^_^)</p>
 */
public final class LarvikitaZombieSpawn {

    private static final String MARK = "cortescombat_larvikita_zombie";

    private LarvikitaZombieSpawn() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof Zombie zombie)) {
            return;
        }
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel)) {
            return;
        }
        if (zombie.getPersistentData().getBoolean(MARK)) {
            return;
        }
        if (zombie.getRandom().nextFloat() >= LarvikitaZombie.CHANCE) {
            return;
        }
        zombie.getPersistentData().putBoolean(MARK, true);

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(Enchantments.KNOCKBACK, LarvikitaZombie.KNOCKBACK_LEVEL);
        equip(zombie, EquipmentSlot.MAINHAND, sword);
        equip(zombie, EquipmentSlot.OFFHAND, new ItemStack(ModItems.LARVIKITA.get()));

        ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
        helmet.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        helmet.enchant(Enchantments.RESPIRATION, 3);
        helmet.enchant(Enchantments.UNBREAKING, 3);
        equip(zombie, EquipmentSlot.HEAD, helmet);

        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chest.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        chest.enchant(Enchantments.UNBREAKING, 3);
        equip(zombie, EquipmentSlot.CHEST, chest);

        ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
        legs.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        legs.enchant(Enchantments.UNBREAKING, 3);
        equip(zombie, EquipmentSlot.LEGS, legs);

        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        boots.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 4);
        boots.enchant(Enchantments.FALL_PROTECTION, 4);
        boots.enchant(Enchantments.UNBREAKING, 3);
        boots.enchant(Enchantments.DEPTH_STRIDER, 3);
        equip(zombie, EquipmentSlot.FEET, boots);

        zombie.setPersistenceRequired();
    }

    private static void equip(Zombie zombie, EquipmentSlot slot, ItemStack stack) {
        zombie.setItemSlot(slot, stack);
        zombie.setDropChance(slot, 1.0F);
    }
}
