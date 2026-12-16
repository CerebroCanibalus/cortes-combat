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
 * La Larvikita en el Stronghold y la Woodland Mansion, con una probabilidad muy rara. (o_o)
 *
 * <p><b>Un pool nuevo sobre la tabla de vanilla, no un reemplazo.</b> El evento entrega la tabla
 * ya cargada y le sumamos un pool que tira con cinco por ciento; el resto del loot queda intacto.
 * Funciona igual en las dos patas porque las clases del constructor de loot se llaman igual.
 * (^_^)</p>
 */
public final class LarvikitaChestLoot {

    /** Muy rara: cinco por ciento por cofre, una piedra. (o_o) */
    public static final float CHANCE = 0.05F;

    private LarvikitaChestLoot() {
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();
        if (!"minecraft".equals(name.getNamespace())) {
            return;
        }
        String path = name.getPath();
        boolean rareChest = path.equals("chests/stronghold_corridor")
                || path.equals("chests/stronghold_crossing")
                || path.equals("chests/stronghold_library")
                || path.equals("chests/woodland_mansion");
        if (!rareChest) {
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
                                UniformGenerator.between(1.0F, 1.0F))))
                .when(LootItemRandomChanceCondition.randomChance(CHANCE))
                .build());
    }
}
