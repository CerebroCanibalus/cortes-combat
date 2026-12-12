package com.cortes.combat.mixin;

import com.cortes.combat.warden.WardenDamage;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La penetracion fraccionaria de la armadura y la resistencia del Warden. (o_o)
 *
 * <p><b>No se reescribe la formula de vanilla: se le quita una parte de lo que absorbio.</b>
 * {@code getDamageAfterArmorAbsorb} y {@code getDamageAfterMagicAbsorb} son las dos puertas donde la
 * armadura y la resistencia recortan el golpe. Si la armadura absorbe {@code A}, ignorar el 30 % es
 * dejar que absorba {@code 0.7 * A}; el resultado es {@code dano - A * 0.7}. La cuenta vale para
 * cualquier formula de vanilla y sobrevive a un cambio de version sin copiar sus numeros. (o_o)</p>
 *
 * <p><b>La fraccion la decide {@link WardenDamage} por la fuente</b>: el 80 % del golpe basico
 * ({@code warden_maul}) o el 30 % de las habilidades (causante Warden). Cualquier otro golpe sale
 * por la puerta sin tocar nada. (o_o)</p>
 */
@Mixin(LivingEntity.class)
public abstract class WardenDamagePenetrationMixin {

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"),
            cancellable = true, require = 0)
    private void cortes$wardenArmourPenetration(DamageSource source, float damage,
                                                CallbackInfoReturnable<Float> callback) {
        float penetration = WardenDamage.penetration(source);
        if (penetration <= 0.0F) {
            return;
        }
        callback.setReturnValue(WardenDamage.afterPenetration(damage,
                callback.getReturnValue(), penetration));
    }

    @Inject(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"),
            cancellable = true, require = 0)
    private void cortes$wardenResistancePenetration(DamageSource source, float damage,
                                                    CallbackInfoReturnable<Float> callback) {
        float penetration = WardenDamage.penetration(source);
        if (penetration <= 0.0F) {
            return;
        }
        callback.setReturnValue(WardenDamage.afterPenetration(damage,
                callback.getReturnValue(), penetration));
    }
}
