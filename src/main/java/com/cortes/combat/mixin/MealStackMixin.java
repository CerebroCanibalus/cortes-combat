package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.survival.MealItems;
import com.cortes.combat.survival.MealTable;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La comida apila menos: <b>snacks 24, normales 16, platos 6</b>. (o_o)
 *
 * <p>Los tres numeros viven en {@link MealTable.Course}; esta inyeccion solo los pregunta en el
 * embudo que todo el juego usa para el tope de pila, {@code ItemStack#getMaxStackSize()} (el mismo
 * donde {@code PotionStackMixin} ya baja las pociones a 8). Un id fuera de la tabla devuelve 0 y
 * conserva su pila vanilla. (o_o)</p>
 */
@Mixin(ItemStack.class)
public abstract class MealStackMixin {

    @Inject(require = 1, method = "getMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void cortescombat$mealStack(CallbackInfoReturnable<Integer> cir) {
        if (!ServerConfig.survivalRework()) {
            return;
        }
        ItemStack self = (ItemStack) (Object) this;
        int limit = MealTable.stackLimit(MealItems.id(self));
        if (limit > 0) {
            cir.setReturnValue(limit);
        }
    }
}
