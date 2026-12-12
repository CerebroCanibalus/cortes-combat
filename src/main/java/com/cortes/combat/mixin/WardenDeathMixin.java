package com.cortes.combat.mixin;

import com.cortes.combat.warden.WardenStore;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * <b>Congela el cadaver del Warden mientras dura el requiem.</b> (o_o)
 *
 * <p><b>Sin esto no hay animacion de muerte posible.</b> {@code LivingEntity#tickDeath} suma uno a
 * {@code deathTime} por tick y a los veinte retira la entidad; el renderer encima usa ese contador
 * para tirar el cuerpo de costado. O sea: cualquier clip que dure mas de un segundo se lo come el
 * borrado, y el cuerpo se ve caer mientras el clip lo intenta levantar. Congelando el contador, el
 * cadaver se queda de pie todo lo que dure el show y el que lo retira es {@code WardenDeath}.
 * (o_o)</p>
 *
 * <p><b>La puerta es el NBT del propio jefe.</b> {@code deathUntil} distinto de cero significa que
 * el requiem esta corriendo; el cliente no lo ve (su copia no tiene datos persistentes) y por eso
 * tiene su propio mixin, que pregunta por el clip. (o_o)</p>
 */
@Mixin(LivingEntity.class)
public abstract class WardenDeathMixin {

    @Inject(method = "tickDeath()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$holdTheCorpseForTheRequiem(CallbackInfo callback) {
        if ((Object) this instanceof Warden warden && WardenStore.deathUntil(warden) != 0L) {
            callback.cancel();
        }
    }
}
