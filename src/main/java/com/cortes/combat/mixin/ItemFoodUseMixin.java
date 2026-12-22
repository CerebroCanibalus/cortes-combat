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
 * La puerta de comer: con la barra llena se puede comer si el bocado mejora la digestion. (o_o)
 *
 * <p>Vanilla solo pregunta {@code player.canEat(canAlwaysEat)}, que es "hambre &lt; 20 o siempre
 * comestible". Desde el rework, comer no da puntos de hambre sino saciedad/saturacion, asi que la
 * puerta tiene que conocer el item: esta inyeccion en {@code Item#use} reemplaza el chequeo por
 * {@code canEat(...) || MealGate.helps(...)}. El servidor decide; el cliente predice igual porque
 * su {@code FoodData} recibe la digestion por {@code MealStatePayload}. (o_o)</p>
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
        // En cooldown no se empieza a comer: el overlay de la ranura ya esta, y asi el cliente de
        // 1.20.1 tampoco predice una comida que el servidor ignora. (o_o)
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }
        FoodProperties food = stack.getFoodProperties(player);
        if (food == null) {
            return;
        }
        boolean canEat = player.canEat(food.canAlwaysEat())
                || MealGate.helps(player, food.nutrition(), food.saturation());
        if (canEat) {
            player.startUsingItem(hand);
            cir.setReturnValue(InteractionResultHolder.consume(stack));
        } else {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
        }
    }
}
