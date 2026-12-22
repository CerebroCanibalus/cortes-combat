package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTasks;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * La velocidad del perno y la rafaga secuencial de la Repeticion en 1.21.1.
 *
 * <p>El modulo y el nivel viven en el arma, y {@code ProjectileWeaponItem#shoot} es el unico lugar
 * donde el arma y el tiro se tocan. El arco queda afuera por la guarda {@code weapon.is(CROSSBOW)}.
 * (o_o)</p>
 */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponShotMixin {

    /** La llamada original, sombreada para poder reemplazarla con otros numeros. (o_o) */
    @Shadow
    protected abstract void shootProjectile(LivingEntity shooter, Projectile projectile, int index,
                                            float velocity, float inaccuracy, float angle,
                                            LivingEntity target);

    @Redirect(require = 1, method = "shoot",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ProjectileWeaponItem;shootProjectile"
                            + "(Lnet/minecraft/world/entity/LivingEntity;"
                            + "Lnet/minecraft/world/entity/projectile/Projectile;IFFF"
                            + "Lnet/minecraft/world/entity/LivingEntity;)V"))
    private void cortescombat$boltSpeed(ProjectileWeaponItem self, LivingEntity shooter,
                                        Projectile projectile, int index,
                                        float velocity, float inaccuracy, float angle,
                                        LivingEntity target,
                                        ServerLevel level, LivingEntity shooterArg,
                                        InteractionHand hand, ItemStack weapon,
                                        List<ItemStack> ammo, float velocityArg,
                                        float inaccuracyArg, boolean crit,
                                        LivingEntity targetArg) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled() || !weapon.is(Items.CROSSBOW)) {
            this.shootProjectile(shooter, projectile, index, velocity, inaccuracy, angle, target);
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(weapon);
        int crossbowLevel = WeaponCrossbow.levelOf(weapon);
        boolean sneaking = shooter.isShiftKeyDown();
        if (module == CrossbowModule.REPETICION && index == 0 && !ammo.isEmpty()) {
            int bolts = CrossbowRules.bolts(module, crossbowLevel);
            if (bolts > 1) {
                cortescombat$scheduleRepeat(level, shooter, weapon, ammo.get(0).copy(),
                        bolts - 1);
            }
        }
        this.shootProjectile(shooter, projectile, index,
                CrossbowRules.boltSpeed(tuning, module, crossbowLevel),
                CrossbowRules.inaccuracy(tuning, module, crossbowLevel, sneaking),
                angle, target);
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
        net.minecraft.world.entity.projectile.AbstractArrow arrow =
                arrowItem.createArrow(level, bolt, shooter, weapon);
        arrow.setBaseDamage(CrossbowRules.baseDamage(tuning, module, crossbowLevel));
        arrow.setCritArrow(false);
        arrow.setSoundEvent(net.minecraft.sounds.SoundEvents.CROSSBOW_HIT);
        WeaponCrossbow.mark(arrow, module, crossbowLevel);
        net.minecraft.world.phys.Vec3 view = shooter.getViewVector(1.0F);
        arrow.shoot(view.x, view.y, view.z, CrossbowRules.boltSpeed(tuning, module, crossbowLevel),
                CrossbowRules.inaccuracy(tuning, module, crossbowLevel, false));
        level.addFreshEntity(arrow);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(),
                net.minecraft.sounds.SoundEvents.CROSSBOW_SHOOT,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6F, 1.1F);
    }
}
