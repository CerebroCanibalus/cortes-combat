package com.cortes.combat.mixin;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Apaga el rastro de estrellitas de vanilla detras de las flechas criticas.
 *
 * <h2>Que se apaga y que NO</h2>
 *
 * <p>El bloque de {@code AbstractArrow#tick} que emite cuatro {@code CRIT} por tick corre para toda
 * flecha critica -- y toda flecha de arco a plena carga lo es. Es el "trail horrible" del playtest.
 * Lo que se cancela es <b>la llamada al particulo, no la bandera</b>: {@code critArrow} tambien
 * suma dano en {@code onHitEntity}, asi que apagarla habria cambiado el arma mientras arreglaba el
 * dibujo. (o_o)</p>
 *
 * <p><b>La burbuja del agua no se toca:</b> el {@code ordinal = 0} alcanza la primera llamada de
 * {@code tick}, que es la de las estrellas; la de {@code BUBBLE} es la segunda. El rastro nuevo lo
 * dibuja {@code client.ProjectileTrail}, que es el unico que queda. (^_^)</p>
 */
@Mixin(AbstractArrow.class)
public abstract class ArrowCritTrailMixin {

    @Redirect(require = 1, method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",
                    ordinal = 0))
    private void cortescombat$noVanillaCritTrail(Level level, ParticleOptions particle,
                                                 double x, double y, double z,
                                                 double dx, double dy, double dz) {
        // Nada: el rastro de la flecha lo dibuja `ProjectileTrail`, con el color que dice quien la tiro.
    }
}
