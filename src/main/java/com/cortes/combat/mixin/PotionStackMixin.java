package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Las pociones apilan hasta 8 (bebibles, arrojadizas y persistentes). (o_o)
 *
 * <p>Vanilla las declara con pila de uno. El componente de contenido (1.21.1) o el NBT (1.20.1)
 * sigue separando pociones distintas, asi que solo se apilan las del mismo tipo. La pila cambia en
 * el unico embudo que todos preguntan: {@code ItemStack#getMaxStackSize()}. (o_o)</p>
 */
@Mixin(ItemStack.class)
public abstract class PotionStackMixin {

    /** Tope de pila de las pociones segun el diseno. (o_o) */
    private static final int POTION_STACK = 8;

    @Inject(require = 1, method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void cortescombat$potionStack(CallbackInfoReturnable<Integer> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        Item item = self.getItem();
        if (item instanceof PotionItem || item instanceof SplashPotionItem
                || item instanceof LingeringPotionItem) {
            cir.setReturnValue(POTION_STACK);
        }
    }
}
