package com.cortes.combat.special;

import com.cortes.combat.registry.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * El zombie rarisimo de la Larvikita: aparece con la piedra en la mano izquierda, netherite
 * encantada y una espada de hierro con Empuje IV. (o_o)
 *
 * <p><b>Un dado por zombie nuevo, no por carga.</b> {@code loadedFromDisk} corta el azar de un
 * guardado y una marca en los datos persistentes evita repetirlo si el evento entra dos veces;
 * el resto es equipar. La espada va en la mano principal para que el zombie de verdad la use y
 * la Larvikita en la otra. (^_^)</p>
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
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel level)) {
            return;
        }
        if (zombie.getPersistentData().getBoolean(MARK)) {
            return;
        }
        if (zombie.getRandom().nextFloat() >= LarvikitaZombie.CHANCE) {
            return;
        }
        zombie.getPersistentData().putBoolean(MARK, true);
        var access = level.registryAccess();

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(access.holderOrThrow(Enchantments.KNOCKBACK),
                LarvikitaZombie.KNOCKBACK_LEVEL);
        equip(zombie, EquipmentSlot.MAINHAND, sword);
        equip(zombie, EquipmentSlot.OFFHAND, new ItemStack(ModItems.LARVIKITA.get()));

        ItemStack helmet = new ItemStack(Items.NETHERITE_HELMET);
        helmet.enchant(access.holderOrThrow(Enchantments.PROTECTION), 4);
        helmet.enchant(access.holderOrThrow(Enchantments.RESPIRATION), 3);
        helmet.enchant(access.holderOrThrow(Enchantments.UNBREAKING), 3);
        equip(zombie, EquipmentSlot.HEAD, helmet);

        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        chest.enchant(access.holderOrThrow(Enchantments.PROTECTION), 4);
        chest.enchant(access.holderOrThrow(Enchantments.UNBREAKING), 3);
        equip(zombie, EquipmentSlot.CHEST, chest);

        ItemStack legs = new ItemStack(Items.NETHERITE_LEGGINGS);
        legs.enchant(access.holderOrThrow(Enchantments.PROTECTION), 4);
        legs.enchant(access.holderOrThrow(Enchantments.UNBREAKING), 3);
        equip(zombie, EquipmentSlot.LEGS, legs);

        ItemStack boots = new ItemStack(Items.NETHERITE_BOOTS);
        boots.enchant(access.holderOrThrow(Enchantments.PROTECTION), 4);
        boots.enchant(access.holderOrThrow(Enchantments.FEATHER_FALLING), 4);
        boots.enchant(access.holderOrThrow(Enchantments.UNBREAKING), 3);
        boots.enchant(access.holderOrThrow(Enchantments.DEPTH_STRIDER), 3);
        equip(zombie, EquipmentSlot.FEET, boots);

        zombie.setPersistenceRequired();
    }

    private static void equip(Zombie zombie, EquipmentSlot slot, ItemStack stack) {
        zombie.setItemSlot(slot, stack);
        zombie.setDropChance(slot, 1.0F);
    }
}
