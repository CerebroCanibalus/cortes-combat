package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealItems;
import com.cortes.combat.survival.MealTable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The 1.20.1 body of the use durations: same table, older signature. (o_o)
 *
 * <p>1.20.1 declares {@code ItemStack#getUseDuration()} with no arguments, so the handler takes
 * only the callback and the config door replaces the gamerule door. (o_o)</p>
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDrinkDurationMixin {

    @Inject(require = 1, method = "getUseDuration()I",
            at = @At("HEAD"), cancellable = true)
    private void cortescombat$drinkTicks(CallbackInfoReturnable<Integer> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        if (self.getUseAnimation() == UseAnim.DRINK) {
            String id = MealItems.id(self);
            if (MealTable.isPotion(id)) {
                cir.setReturnValue(ServerConfig.potionDrinkTicks());
            } else if (MealTable.isHoney(id)) {
                cir.setReturnValue(ServerConfig.honeyDrinkTicks());
            } else if (MealTable.isMilk(id)) {
                cir.setReturnValue(ServerConfig.milkDrinkTicks());
            } else {
                cir.setReturnValue(ServerConfig.drinkTicks());
            }
            return;
        }
        if (self.getUseAnimation() == UseAnim.EAT) {
            int vanilla = self.getItem().getUseDuration(self);
            int ticks = MealTable.eatTicks(MealItems.id(self), vanilla);
            if (ticks != vanilla) {
                cir.setReturnValue(ticks);
            }
        }
    }
}
