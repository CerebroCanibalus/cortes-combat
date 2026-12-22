package com.cortes.combat.mixin;

import com.cortes.combat.warden.SculkHearing;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El oido del Warden y de los sculk: <b>un 30 % mas de rango</b>. (o_o)
 *
 * <p><b>Los listeners de vanilla devuelven un entero fijo.</b> El sensor de sculk y el shrieker
 * escuchan a 8 bloques; el sensor calibrado, el catalizador y el propio Warden a 16. El radio no
 * se lee de una config ni de una tabla: vive en el {@code getListenerRadius()} de cada clase
 * interna, asi que la unica puerta es un mixin por clase. No hay evento para "cuanto escucha este
 * listener" y un AT no cambia el valor que devuelve un metodo. (o_o)</p>
 *
 * <p><b>Se escala el resultado en el RETURN.</b> El mixin no reemplaza la cuenta de cada clase: la
 * deja contestar su numero y lo pasa por {@link SculkHearing#listenerRadius(int)} (8 -> 11,
 * 16 -> 21). Los cuatro son usuarios de vibracion y comparten el metodo mapeado; el catalizador
 * es un {@code GameEventListener} y su metodo mapea a otro SRG, asi que vive en su propio mixin
 * ({@code SculkCatalystHearingMixin}). (^_^)</p>
 */
@Mixin(targets = {
        "net.minecraft.world.entity.monster.warden.Warden$VibrationUser",
        "net.minecraft.world.level.block.entity.SculkSensorBlockEntity$VibrationUser",
        "net.minecraft.world.level.block.entity.CalibratedSculkSensorBlockEntity$VibrationUser",
        "net.minecraft.world.level.block.entity.SculkShriekerBlockEntity$VibrationUser"
})
public abstract class SculkHearingMixin {

    /** La respuesta de la clase escalada un 30 %; el entero se redondea para arriba. (o_o) */
    @Inject(require = 1, method = "getListenerRadius", at = @At("RETURN"), cancellable = true)
    private void cortes$hearingThirtyPercentFurther(CallbackInfoReturnable<Integer> callback) {
        callback.setReturnValue(SculkHearing.listenerRadius(callback.getReturnValue()));
    }
}
