package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealBuffs;
import com.cortes.combat.survival.MealCooldown;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Al terminar de comer, las comidas especiales reciben su efecto compensatorio. (o_o)
 *
 * <p>Los efectos vanilla de {@code FoodProperties} los aplica el propio juego; este enganche solo
 * suma los tres nuevos de la tabla (zanahoria dorada, tarta de calabaza, guiso de conejo) cuando
 * el rework esta activo. (o_o)</p>
 */
@Mixin(Player.class)
public abstract class PlayerEatMixin {

    @Inject(require = 1, method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("TAIL"))
    private void cortescombat$afterEat(Level level, ItemStack stack, FoodProperties food,
            CallbackInfoReturnable<ItemStack> cir) {
        MealBuffs.apply((Player) (Object) this, stack, level);
        // El cooldown de item tras comer (2/6/10 s segun el curso), igual que el escudo
        // deshabilitado de vanilla: la carga que se ve en la ranura. (o_o)
        if (ServerConfig.survivalRework()) {
            MealCooldown.afterEat((Player) (Object) this, stack);
        }
    }
}
