package com.cortes.combat.mixin;

import com.cortes.combat.warden.SculkHearing;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El oido del catalizador de sculk: <b>el mismo 30 % extra</b>. (o_o)
 *
 * <p><b>Va aparte del mixin de los usuarios de vibracion.</b> El catalizador implementa
 * {@code GameEventListener}, cuyo {@code getListenerRadius()} mapea a otro SRG en 1.20.1; un solo
 * mixin con los dos metodos no compila ("Multi-target reference conflict"). El valor y la cuenta
 * son los mismos: 8 -> 11. (o_o)</p>
 */
@Mixin(targets = "net.minecraft.world.level.block.entity.SculkCatalystBlockEntity$CatalystListener")
public abstract class SculkCatalystHearingMixin {

    /** El radio del catalizador escalado un 30 %, redondeado para arriba. (o_o) */
    @Inject(require = 1, method = "getListenerRadius", at = @At("RETURN"), cancellable = true)
    private void cortes$hearingThirtyPercentFurther(CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(SculkHearing.listenerRadius(callback.getReturnValue()));
    }
}
