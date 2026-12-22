package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealBuffs;
import com.cortes.combat.survival.MealCooldown;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The 1.20.1 body of the after-eat buff hook: same rule, older eat signature. (o_o)
 */
@Mixin(Player.class)
public abstract class PlayerEatMixin {

    @Inject(require = 1, method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("TAIL"))
    private void cortescombat$afterEat(Level level, ItemStack stack,
            CallbackInfoReturnable<ItemStack> cir) {
        MealBuffs.apply((Player) (Object) this, stack, level);
        // El cooldown de item tras comer (2/6/10 s), igual que la otra pata. (o_o)
        if (ServerConfig.survivalRework()) {
            MealCooldown.afterEat((Player) (Object) this, stack);
        }
    }
}
