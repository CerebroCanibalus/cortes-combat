package com.cortes.combat.item;

import com.cortes.combat.platform.ResourceIds;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Las menas que el pico de oro puede minar ademas de la piedra: <b>hierro, cobre, lapislazuli y
 * redstone</b>, en piedra y en pizarra profunda. (o_o)
 *
 * <p>En vanilla el pico de oro no saca ninguna de las cuatro (su tier es el mas bajo). El tag
 * {@code cortescombat:golden_ores} es la lista, en la carpeta {@code block} de la 1.21.1 y
 * {@code blocks} de la 1.20.1; la velocidad de minado ya era la del pico (12) porque las menas
 * estan en {@code #minecraft:mineable/pickaxe}, asi que lo unico que faltaba era la puerta de
 * drops. (o_o)</p>
 */
public final class GoldMining {

    /** Tag de bloques: las menas que el pico de oro gana. (o_o) */
    public static final TagKey<Block> GOLDEN_ORES =
            TagKey.create(Registries.BLOCK, ResourceIds.rl("golden_ores"));

    private GoldMining() {
    }

    /** Si esta pila de pico de oro saca las menas del tag. (o_o) */
    public static boolean digs(ItemStack stack, BlockState state) {
        return state != null && state.is(GOLDEN_ORES) && GoldTools.isGoldPickaxe(stack);
    }
}
