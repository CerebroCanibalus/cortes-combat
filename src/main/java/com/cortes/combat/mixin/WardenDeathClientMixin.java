package com.cortes.combat.mixin;

import com.cortes.combat.anim.EntityAnimationClient;
import com.cortes.combat.warden.WardenAnimationIds;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * <b>El lado del cliente del cadaver congelado</b>: mientras el clip del requiem corre, el contador
 * de muerte no avanza. (o_o)
 *
 * <p><b>El cliente lleva su propio {@code deathTime}</b> -- {@code ClientLevel#shouldTickDeath} lo
 * deja avanzar -- y a los veinte ticks el renderer tira el cuerpo de costado aunque el servidor no
 * lo haya retirado. Congelarlo aca es lo que hace que la animacion propia se vea entera y no
 * medio enterrada bajo la de vanilla. (o_o)</p>
 *
 * <p><b>La puerta es el clip y no un paquete nuevo.</b> El cliente ya sabe que el requiem existe
 * porque recibio la animacion por {@code EntityAnimationPayload}; preguntarle al registro es gratis
 * y no agrega red. (o_o)</p>
 */
@Mixin(LivingEntity.class)
public abstract class WardenDeathClientMixin {

    @Inject(method = "tickDeath()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$keepTheCorpseStanding(CallbackInfo callback) {
        if ((Object) this instanceof Warden warden
                && EntityAnimationClient.isPlaying(warden, WardenAnimationIds.DEATH)) {
            callback.cancel();
        }
    }
}
