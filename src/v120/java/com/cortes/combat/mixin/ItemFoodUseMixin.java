package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealGate;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The 1.20.1 body of the eat gate: same rule, older FoodProperties accessors. (o_o)
 */
@Mixin(Item.class)
public abstract class ItemFoodUseMixin {

    @Inject(require = 1, method = "use", at = @At("HEAD"), cancellable = true)
    private void cortescombat$foodUse(Level level, Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        // En cooldown no se empieza a comer: el overlay de la ranura ya esta. (o_o)
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }
        FoodProperties food = stack.getFoodProperties(player);
        if (food == null) {
            return;
        }
        float vanillaSaturation = food.getNutrition() * food.getSaturationModifier() * 2.0F;
        boolean canEat = player.canEat(food.canAlwaysEat())
                || MealGate.helps(player, food.getNutrition(), vanillaSaturation);
        if (canEat) {
            player.startUsingItem(hand);
            cir.setReturnValue(InteractionResultHolder.consume(stack));
        } else {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
        }
    }
}
