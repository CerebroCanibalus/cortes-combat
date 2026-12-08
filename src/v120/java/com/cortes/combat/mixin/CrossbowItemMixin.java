package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.sounds.SoundEvent;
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
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * La ballesta del diseno en 1.20.1: gemela de la de 1.21.1, con <b>otro reparto</b>.
 *
 * <h2>Por que cambia de lugar y no de cuenta</h2>
 *
 * <p>En 1.21.1 el disparo esta partido en {@code createProjectile} + {@code shootProjectile} + un
 * {@code getDurabilityUse} que devuelve el costo. En 1.20.1 <b>todo pasa adentro de
 * {@code shootProjectile}</b>: crea la flecha, la lanza, gasta durabilidad y suena. Asi que aca las
 * cuatro puertas son cuatro redirecciones del mismo metodo, y la regla que consultan es exactamente
 * la misma ({@link CrossbowRules}). (o_o)</p>
 *
 * <p><b>Y la firma hay que leerla, no adivinarla.</b> El metodo es
 * {@code (Level, LivingEntity, InteractionHand, ItemStack weapon, ItemStack ammo, float pitch,
 * boolean isCrit, float velocity, float inaccuracy, float angle)}: javap muestra que {@code shoot}
 * se llama con los locales 7 y 8, asi que velocidad e inexactitud son los dos floats
 * <em>despues</em> del booleano. Un parametro corrido no rompe el build: redirige el numero
 * equivocado. (o_O)</p>
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {

    /**
     * La rafaga de la Repeticion en 1.20.1: <b>tres veces el cargador de vanilla</b>.
     *
     * <p>{@code loadProjectile} ya hace lo que hay que hacer -- gasta un perno del inventario y lo
     * anade a la lista del arma -- y {@code tryLoadProjectiles} la llama una vez por Multishot.
     * Llamarla tres veces es exactamente lo que haria el encantamiento, sin el encantamiento. (o_o)</p>
     */
    @Inject(method = "tryLoadProjectiles", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$burst(LivingEntity shooter, ItemStack stack,
                                           CallbackInfoReturnable<Boolean> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        int bolts = CrossbowRules.bolts(WeaponCrossbow.moduleOf(stack));
        if (!tuning.enabled() || bolts <= 1) {
            return;
        }
        boolean creative = shooter instanceof Player player && player.getAbilities().instabuild;
        boolean any = false;
        for (int i = 0; i < bolts; i++) {
            ItemStack ammo = shooter.getProjectile(stack);
            if (ammo.isEmpty()) {
                break;
            }
            any |= loadProjectile(shooter, stack, ammo, false, creative);
        }
        if (any) {
            cir.setReturnValue(true);
        }
    }

    /** El cargador de vanilla, sombreado para llamarlo una vez por perno. (o_o) */
    @Shadow
    private static boolean loadProjectile(LivingEntity shooter, ItemStack crossbow,
                                          ItemStack ammo, boolean simulated, boolean creative) {
        throw new AssertionError("shadow");
    }

    /** Los ticks de carga. En 1.20.1 no hay tirador en la firma, asi que vale para todos. (o_o) */
    @Inject(method = "getChargeDuration", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$chargeTicks(ItemStack stack,
                                                 CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        cir.setReturnValue(CrossbowRules.chargeTicks(tuning, WeaponCrossbow.moduleOf(stack)));
    }

    /**
     * El perno: dano base, perforacion, silencio y velocidad, en el unico punto donde la flecha y
     * el arma estan juntas. (o_o)
     */
    @Redirect(method = "shootProjectile",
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
        arrow.setBaseDamage(CrossbowRules.baseDamage(tuning, module));
        if (module.pierce() > 0) {
            arrow.setPierceLevel((byte) module.pierce());
        }
        if (module.silent()) {
            // Ver el gemelo de 1.21.1: sin critico, porque el critico suma dano aleatorio y
            // suelta particulas. (o_o)
            arrow.setCritArrow(false);
        }
        WeaponCrossbow.mark(arrow, module);
        projectile.shoot(x, y, z, CrossbowRules.boltSpeed(tuning, module),
                CrossbowRules.inaccuracy(tuning, module));
    }

    /** Lo que gasta la ballesta: 0, 1 o 2 puntos, segun el modulo. (o_o) */
    @Redirect(method = "shootProjectile",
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
    @Redirect(method = "shootProjectile",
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
        // **La pregunta es al arma y no al perno**, porque en 1.20.1 el perno es un local de este
        // metodo y la redireccion no lo alcanza; el arma si es un parametro, y es el mismo dato.
        // (o_o)
        if (WeaponCrossbow.moduleOf(weapon).silent()) {
            return;
        }
        level.playSound(except, x, y, z, sound, source, volume, pitch);
    }
}
