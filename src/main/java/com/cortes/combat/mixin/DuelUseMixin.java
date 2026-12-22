package com.cortes.combat.mixin;

import com.cortes.combat.client.DuelInput;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stops vanilla from using the item when the right button is the main hand's attack.
 *
 * <p><b>La regla del General: "atacar tiene prioridad sobre interactuar".</b> En un duelo el
 * boton derecho es el ataque de la main, y sin este mixin vanilla abriria el cofre que esta
 * enfrente: dos cosas con un click, y la interrupcion que la regla prohibe.</p>
 *
 * <p><b>Y "poner bloques siempre es prioridad" sale de la misma puerta.</b> Si la main tiene
 * un bloque y el cursor esta sobre una cara de un bloque, la colocacion gana, este mixin no
 * cancela nada y el bloque se coloca. La regla que decide es
 * {@code HandRules#decide}, que es pura.</p>
 *
 * <p>El cancel va en HEAD porque la decision es del click, no del resultado: el mundo no tiene
 * que ver el click para que la regla se cumpla.</p>
 */
@Mixin(Minecraft.class)
public abstract class DuelUseMixin {

    @Inject(require = 1, method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void cortescombat$theDuelTakesTheUseButton(CallbackInfo ci) {
        Minecraft mc = (Minecraft) (Object) this;
        if (DuelInput.rightButtonIsTheAttack(mc, mc.player)) {
            ci.cancel();
        }
    }
}
