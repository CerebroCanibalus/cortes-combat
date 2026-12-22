package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealItems;
import com.cortes.combat.survival.MealTable;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Duraciones de uso: bebidas por item y la tabla de masticar de cada comida. (o_o)
 *
 * <h2>Why {@code ItemStack} and not the items</h2>
 *
 * <p>Every drinkable wants its own timing and none of them can be reached from one place by going
 * down: {@code PotionItem}, {@code MilkBucketItem} and {@code OminousBottleItem} each override
 * {@code getUseDuration}, and {@code HoneyBottleItem} overrides it again. {@code ItemStack} is the
 * single funnel every caller goes through, so one injection covers all of them and every future
 * liquid. (o_o)</p>
 *
 * <h2>How a liquid is recognised</h2>
 *
 * <p>{@code ItemStack#getUseAnimation()} against {@code UseAnim.DRINK} -- the same question
 * {@code GuardHandler#isEating} already asks. Asking "is the player using an item" would also be
 * true of a shield, which is {@code UseAnim.BLOCK} and must keep vanilla's timing. (o_o)</p>
 *
 * <h2>Numeros (design v2)</h2>
 *
 * <p>Pociones 10 t (0,5 s); miel 60 t (3 s) y leche 40 t (2 s) a proposito; resto de liquidos 20 t.
 * La comida solida lee {@link MealTable} (16/24/32/40 t); lo que no esta en la tabla vuelve a su
 * duracion vanilla. En 1.21.1 el parametro es el {@code LivingEntity} y da el nivel para la
 * gamerule; el gemelo de 1.20.1 no lo tiene. (o_o)</p>
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDrinkDurationMixin {

    @Inject(require = 1, method = "getUseDuration(Lnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("HEAD"), cancellable = true)
    private void cortescombat$drinkTicks(LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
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
            int vanilla = self.getItem().getUseDuration(self, entity);
            int ticks = MealTable.eatTicks(MealItems.id(self), vanilla);
            if (ticks != vanilla) {
                cir.setReturnValue(ticks);
            }
        }
    }
}
