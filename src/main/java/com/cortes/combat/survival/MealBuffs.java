package com.cortes.combat.survival;

import com.cortes.combat.config.ServerConfig;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Los efectos compensatorios de las comidas especiales
 * (docs/supervivencia-design.md §5.6). (o_o)
 *
 * <p>Tres comidas con material unico o plato de 4+ ingredientes reciben un efecto al terminar de
 * comer: zanahoria dorada -> vision nocturna 45 s; tarta de calabaza -> absorcion I 20 s; guiso de
 * conejo -> regeneracion I 5 s. Los efectos vanilla de las demas comidas no se tocan: los aplica el
 * propio juego. (o_o)</p>
 */
public final class MealBuffs {

    private MealBuffs() {
    }

    /**
     * Aplica los efectos extra de esa comida, si survival rework esta activo. (o_o)
     *
     * <p>Se llama al terminar de comer ({@code PlayerEatMixin}). (o_o)</p>
     */
    public static void apply(Player player, ItemStack stack, Level level) {
        if (player == null || stack == null || !ServerConfig.survivalRework()) {
            return;
        }
        for (MealTable.Buff buff : MealTable.buffs(MealItems.id(stack))) {
            switch (buff.effect()) {
                case "minecraft:night_vision" -> player.addEffect(
                        new MobEffectInstance(MobEffects.NIGHT_VISION, buff.ticks(),
                                buff.amplifier()));
                case "minecraft:absorption" -> player.addEffect(
                        new MobEffectInstance(MobEffects.ABSORPTION, buff.ticks(),
                                buff.amplifier()));
                case "minecraft:regeneration" -> player.addEffect(
                        new MobEffectInstance(MobEffects.REGENERATION, buff.ticks(),
                                buff.amplifier()));
                default -> {
                    // Un id de efecto que esta pata no conoce: se ignora. (o_o)
                }
            }
        }
    }
}
