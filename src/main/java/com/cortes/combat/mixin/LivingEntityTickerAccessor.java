package com.cortes.combat.mixin;

import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * El contador de carga de ataque, que vanilla declara {@code protected} en
 * {@code LivingEntity} (1.21.1) y deja {@code public} en la pata vieja.
 *
 * <p>Se lee para medir la velocidad de ataque que imponen otros mods: el contador es el único
 * estado que vanilla consulta para saber si el golpe ya está listo, y un mod que lo acelera se
 * ve en su delta. Ver {@code AttackTickerRate}. (o_o)</p>
 */
@Mixin(LivingEntity.class)
public interface LivingEntityTickerAccessor {

    @Accessor("attackStrengthTicker")
    int cortescombat$attackStrengthTicker();
}
