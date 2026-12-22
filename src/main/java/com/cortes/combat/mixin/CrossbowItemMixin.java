package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * La ballesta del diseno, en 1.21.1: carga, durabilidad, perno y nivel de plantilla.
 *
 * <p>La Repeticion ya no carga tres pernos: carga uno y dispara la rafaga secuencial desde
 * {@code ProjectileWeaponShotMixin}. El perno sale con el nivel de la plantilla y, si es Sigilo y
 * el tirador va agachado, con el bono de dano de ese modulo. (o_o)</p>
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {

    /** Los ticks de carga, para la barra, la potencia y el uso. (o_o) */
    @Inject(require = 1, method = "getChargeDuration", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$chargeTicks(ItemStack stack, LivingEntity shooter,
                                                 CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        // **Los esqueletos y los pillagers no entran.** El rework es del jugador. (o_o)
        if (!tuning.enabled() || !(shooter instanceof net.minecraft.world.entity.player.Player)) {
            return;
        }
        cir.setReturnValue(CrossbowRules.chargeTicks(tuning, WeaponCrossbow.moduleOf(stack)));
    }

    /** Lo que gasta la ballesta en este disparo, en puntos de durabilidad. (o_o) */
    @Inject(require = 1, method = "getDurabilityUse", at = @At("HEAD"), cancellable = true)
    private void cortescombat$durability(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(stack);
        cir.setReturnValue(CrossbowRules.durabilityUse(tuning, module, stack.getDamageValue()));
    }

    /** El perno: dano base por nivel, perforacion, rebotes, agachado y la marca del modulo. (o_o) */
    @Inject(require = 1, method = "createProjectile", at = @At("RETURN"))
    private void cortescombat$bolt(Level level, LivingEntity shooter, ItemStack weapon,
                                   ItemStack ammo, boolean isCrit,
                                   CallbackInfoReturnable<Projectile> cir) {
        if (!(cir.getReturnValue() instanceof AbstractArrow arrow)
                || !weapon.is(Items.CROSSBOW)) {
            return;
        }
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(weapon);
        int crossbowLevel = WeaponCrossbow.levelOf(weapon);
        boolean sneaking = shooter.isShiftKeyDown();
        float base = CrossbowRules.baseDamage(tuning, module, crossbowLevel);
        if (sneaking) {
            base *= CrossbowRules.crouchDamageMultiplier(module, crossbowLevel);
        }
        arrow.setBaseDamage(base);
        int pierce = CrossbowRules.pierce(module, crossbowLevel);
        if (pierce > 0) {
            ((AbstractArrowAccessor) arrow).cortescombat$setPierceLevel((byte) pierce);
        }
        if (module.silent()) {
            arrow.setCritArrow(false);
            arrow.setSilent(true);
        }
        if (module.bounces()) {
            WeaponCrossbow.setBlockBounces(arrow,
                    CrossbowRules.blockBounces(module, crossbowLevel));
            WeaponCrossbow.setEntityBounces(arrow,
                    CrossbowRules.entityBounces(module, crossbowLevel));
        }
        WeaponCrossbow.mark(arrow, module, crossbowLevel);
    }

    /** El Sigilo no suena al disparar: el sonido de la ballesta delata la posicion. (o_o) */
    @Redirect(require = 1, method = "shootProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound"
                            + "(Lnet/minecraft/world/entity/player/Player;DDD"
                            + "Lnet/minecraft/sounds/SoundEvent;"
                            + "Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void cortescombat$quietShot(Level level, Player except, double x, double y, double z,
                                        SoundEvent sound, SoundSource source, float volume,
                                        float pitch, LivingEntity shooter, Projectile projectile,
                                        int index, float velocity, float inaccuracy, float angle,
                                        LivingEntity target) {
        if (WeaponCrossbow.moduleOf(projectile).silent()) {
            return;
        }
        level.playSound(except, x, y, z, sound, source, volume, pitch);
    }

}
