package com.cortes.combat.mixin;

import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.BowRules;
import com.cortes.combat.ranged.BowTuning;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * La flecha del arco en 1.20.1: <b>el mismo par de numeros, otro punto</b>.
 *
 * <p><b>Por que hay un gemelo.</b> En 1.20.1 el arco crea y lanza la flecha <em>adentro</em> de
 * {@code releaseUsing}: no existe el {@code shootProjectile} que 1.21.1 refactorizo, y el
 * {@code shootFromRotation} se invoca sobre {@code AbstractArrow} (el tipo de la variable), no
 * sobre {@code Projectile}. Un {@code @Redirect} contra el duenio equivocado no aplica y el mixin
 * tira {@code InvalidInjectionException} al arrancar: el objetivo se lee del bytecode, no se
 * adivina. (o_o)</p>
 *
 * <p><b>Y una diferencia de orden que no se puede tapar.</b> En 1.20.1 el encantamiento Power
 * suma al dano base <em>despues</em> de este punto: el factor escala el arma base y el bonus del
 * encantamiento se suma encima sin escalar. El 70% es exacto sin encantar y un poco mas alto con
 * Power. Se acepta y se deja escrito: mover el hook despues del encantamiento pide un segundo
 * gancho condicionado a que haya Power, y eso es mas superficie que la que el numero vale.</p>
 */
@Mixin(BowItem.class)
public abstract class BowArrowMixin {

    @Redirect(require = 1, method = "releaseUsing",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void cortescombat$bowArrow(AbstractArrow arrow, Entity shooter, float xRot, float yRot,
                                       float zRot, float velocity, float inaccuracy,
                                       ItemStack stack, Level level, LivingEntity entityLiving,
                                       int timeLeft) {
        BowTuning tuning = BowRework.tuning();
        arrow.setBaseDamage(arrow.getBaseDamage() * BowRules.baseDamageScale(tuning));
        // La misma cuenta que la otra pata: `velocity` es `potencia * 3.0`, y la desviacion se
        // calcula desde la potencia. Ver `BowRules#inaccuracy`. (^_^)
        float power = Math.max(0.0F, Math.min(1.0F, velocity / 3.0F));
        float spread = BowRules.inaccuracy(power, tuning);
        arrow.shootFromRotation(shooter, xRot, yRot, zRot,
                velocity * BowRules.speedScale(tuning), spread);
    }
}
