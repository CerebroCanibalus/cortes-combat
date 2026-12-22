package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTasks;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * La ballesta del diseno en 1.20.1: gemela de la de 1.21.1, con <b>otro reparto</b>.
 *
 * <p>En 1.20.1 todo el disparo vive en {@code shootProjectile}; aca se redirige para aplicar el
 * nivel de la plantilla, el agachado del Sigilo, la perforacion escalable, los rebotes y la rafaga
 * secuencial de la Repeticion. La Repeticion carga un solo perno y el resto sale de TickTask. (o_o)</p>
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {

    /** Los ticks de carga. En 1.20.1 no hay tirador en la firma, asi que vale para todos. (o_o) */
    @Inject(require = 1, method = "getChargeDuration", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$chargeTicks(ItemStack stack,
                                                 CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        cir.setReturnValue(CrossbowRules.chargeTicks(tuning, WeaponCrossbow.moduleOf(stack)));
    }

    /**
     * El perno: dano base por nivel, perforacion, silencio, rebotes y velocidad. (o_o)
     */
    @Redirect(require = 1, method = "shootProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V"))
    private static void cortescombat$bolt(Projectile projectile, double x, double y, double z,
                                          float velocity, float inaccuracy,
                                          Level level, LivingEntity shooter, InteractionHand hand,
                                          ItemStack weapon, ItemStack ammo, float pitch,
                                          boolean crit, float velocityArg, float inaccuracyArg,
                                          float angle) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled() || !(projectile instanceof AbstractArrow arrow)) {
            projectile.shoot(x, y, z, velocity, inaccuracy);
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
            arrow.setPierceLevel((byte) pierce);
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
        if (module == CrossbowModule.REPETICION && level instanceof ServerLevel server
                && !ammo.isEmpty()) {
            int bolts = CrossbowRules.bolts(module, crossbowLevel);
            if (bolts > 1) {
                cortescombat$scheduleRepeat(server, shooter, weapon, ammo.copy(), bolts - 1);
            }
        }
        projectile.shoot(x, y, z, CrossbowRules.boltSpeed(tuning, module, crossbowLevel),
                CrossbowRules.inaccuracy(tuning, module, crossbowLevel, sneaking));
    }

    /** Lo que gasta la ballesta: 0, 1 o 2 puntos, segun el modulo. (o_o) */
    @Redirect(require = 1, method = "shootProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak"
                            + "(ILnet/minecraft/world/entity/LivingEntity;"
                            + "Ljava/util/function/Consumer;)V"))
    private static void cortescombat$durability(ItemStack stack, int amount, LivingEntity owner,
                                                Consumer<LivingEntity> onBroken,
                                                Level level, LivingEntity shooter,
                                                InteractionHand hand, ItemStack weapon,
                                                ItemStack ammo, float pitch, boolean crit,
                                                float velocity, float inaccuracy, float angle) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        int use = tuning.enabled()
                ? CrossbowRules.durabilityUse(tuning, WeaponCrossbow.moduleOf(weapon),
                        stack.getDamageValue())
                : amount;
        stack.hurtAndBreak(use, owner, onBroken);
    }

    /** El silencio del Sigilo. (o_o) */
    @Redirect(require = 1, method = "shootProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/Level;playSound"
                            + "(Lnet/minecraft/world/entity/player/Player;DDD"
                            + "Lnet/minecraft/sounds/SoundEvent;"
                            + "Lnet/minecraft/sounds/SoundSource;FF)V"))
    private static void cortescombat$quietShot(Level level, Player except, double x, double y,
                                               double z, SoundEvent sound, SoundSource source,
                                               float volume, float pitch,
                                               Level levelArg, LivingEntity shooter,
                                               InteractionHand hand, ItemStack weapon,
                                               ItemStack ammo, float pitchArg, boolean crit,
                                               float velocity, float inaccuracy, float angle) {
        if (WeaponCrossbow.moduleOf(weapon).silent()) {
            return;
        }
        level.playSound(except, x, y, z, sound, source, volume, pitch);
    }

    /** La rafaga secuencial de la Repeticion: un perno cargado, varios disparados. (o_o) */
    private static void cortescombat$scheduleRepeat(ServerLevel level, LivingEntity shooter,
                                                    ItemStack weapon, ItemStack bolt,
                                                    int remaining) {
        if (remaining <= 0 || bolt.isEmpty()) {
            return;
        }
        // **Mientras sale la rafaga la ballesta no se puede recargar.** El cooldown del item es la
        // misma puerta que frena el `use` en cliente y servidor. (o_o)
        if (shooter instanceof Player player) {
            player.getCooldowns().addCooldown(weapon.getItem(),
                    CrossbowRules.repetitionLockTicks(WeaponCrossbow.levelOf(weapon)));
        }
        int delay = CrossbowRules.REPETITION_INTERVAL_TICKS;
        // **El reloj de verdad, no `TickTask`**: `tell` corre la tarea en el acto si sobra tiempo. (o_o)
        CrossbowTasks.after(level, delay, () -> {
            if (remaining <= 0 || shooter.isRemoved() || !shooter.isAlive()) {
                return;
            }
            fireRepeat(level, shooter, weapon, bolt);
            cortescombat$scheduleRepeat(level, shooter, weapon, bolt, remaining - 1);
        });
    }

    private static void fireRepeat(ServerLevel level, LivingEntity shooter, ItemStack weapon,
                                   ItemStack bolt) {
        if (!(bolt.getItem() instanceof net.minecraft.world.item.ArrowItem arrowItem)) {
            return;
        }
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(weapon);
        int crossbowLevel = WeaponCrossbow.levelOf(weapon);
        AbstractArrow arrow = arrowItem.createArrow(level, bolt, shooter);
        arrow.setBaseDamage(CrossbowRules.baseDamage(tuning, module, crossbowLevel));
        arrow.setCritArrow(false);
        arrow.setSoundEvent(SoundEvents.CROSSBOW_HIT);
        WeaponCrossbow.mark(arrow, module, crossbowLevel);
        net.minecraft.world.phys.Vec3 view = shooter.getViewVector(1.0F);
        arrow.shoot(view.x, view.y, view.z, CrossbowRules.boltSpeed(tuning, module, crossbowLevel),
                CrossbowRules.inaccuracy(tuning, module, crossbowLevel, false));
        level.addFreshEntity(arrow);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.6F, 1.1F);
    }
}
