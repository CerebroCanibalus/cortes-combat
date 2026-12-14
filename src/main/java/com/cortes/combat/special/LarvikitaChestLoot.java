package com.cortes.combat.special;

import com.cortes.combat.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;

/**
 * La Larvikita en los cofres de cueva: mazmorra, mina abandonada y fortaleza. (o_o)
 *
 * <p><b>Un pool nuevo sobre la tabla de vanilla, no un reemplazo.</b> El evento entrega la tabla
 * ya cargada y le sumamos un pool que tira con un cuarto de probabilidad; el resto del loot de la
 * cueva queda intacto. Funciona igual en las dos patas porque las clases del constructor de loot
 * se llaman igual. (^_^)</p>
 */
public final class LarvikitaChestLoot {

    /** Un cuarto de probabilidad por cofre, de una a dos piedras. (o_o) */
    public static final float CHANCE = 0.25F;

    private LarvikitaChestLoot() {
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!"minecraft".equals(name.getNamespace())) {
            return;
        }
        String path = name.getPath();
        boolean caveChest = path.equals("chests/simple_dungeon")
                || path.equals("chests/abandoned_mineshaft")
                || path.equals("chests/stronghold_corridor")
                || path.equals("chests/stronghold_crossing");
        if (!caveChest) {
            return;
        }
        LootTable table = event.getTable();
        if (table == null) {
            return;
        }
        table.addPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.LARVIKITA.get())
                        .setWeight(1)
                        .apply(SetItemCountFunction.setCount(
                                UniformGenerator.between(1.0F, 2.0F))))
                .when(LootItemRandomChanceCondition.randomChance(CHANCE))
                .build());
    }
}
