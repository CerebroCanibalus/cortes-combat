package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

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
 * La ballesta del diseno, en 1.21.1: carga, durabilidad, perno y silencio.
 *
 * <h2>Cuatro numeros y una puerta cada uno</h2>
 *
 * <ul>
 *   <li><b>La carga</b> se inyecta en {@code getChargeDuration}, que es la unica cuenta que leen
 *       la barra de la recarga, la potencia del tiro y la duracion del uso. Cambiar una sola de
 *       las tres dejaria la ballesta mintiendo: la barra llena y el perno que no sale. (o_o)</li>
 *   <li><b>La durabilidad</b> entra por {@code getDurabilityUse}, que ya existe en 1.21.1 y
 *       devuelve cuantos puntos gasta ESTE disparo. Asi un modulo que abarata puede devolver cero
 *       sin inventar un contador aparte.</li>
 *   <li><b>El perno</b> se termina de armar en {@code createProjectile}: el dano base, la
 *       perforacion y la marca del modulo. La velocidad va en
 *       {@code ProjectileWeaponShotMixin}, porque ahi es donde el arma y la velocidad se tocan.</li>
 *   <li><b>El silencio</b> cancela el sonido del disparo, y es todo lo que hace falta para no
 *       delatar la posicion: la estela es otra ronda. (o_O)</li>
 * </ul>
 *
 * <p><b>Apagado el rework, las cuatro devuelven exactamente lo de vanilla</b> -- 25 ticks, un punto
 * por disparo, dano base dos y el sonido de siempre -- asi que no hay una rama "si no, lo de
 * siempre": hay una sola cuenta que en el caso apagado da lo mismo. (^_^)</p>
 */
@Mixin(CrossbowItem.class)
public abstract class CrossbowItemMixin {

    /**
     * La rafaga de la Repeticion: <b>tres pernos cargados en vez de uno</b>.
     *
     * <p>Vanilla carga un solo proyectil porque el unico camino para cargar varios es Multishot,
     * y la ballesta no acepta encantamientos. Asi que la cuenta se hace aca: {@code draw} gasta un
     * perno del inventario y devuelve la lista de lo que cargo (uno, sin Multishot), y llamarla
     * tres veces carga tres. <b>El costo es real</b> -- tres flechas por carga -- y es la unica
     * forma honesta de que "tres pernos" sea una decision y no un regalo. (o_o)</p>
     */
    @Inject(method = "tryLoadProjectiles", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$burst(LivingEntity shooter, ItemStack stack,
                                           CallbackInfoReturnable<Boolean> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        int bolts = CrossbowRules.bolts(WeaponCrossbow.moduleOf(stack));
        if (!tuning.enabled() || bolts <= 1) {
            return;
        }
        boolean creative = shooter instanceof net.minecraft.world.entity.player.Player player
                && player.getAbilities().instabuild;
        java.util.List<ItemStack> loaded = new java.util.ArrayList<>(bolts);
        for (int i = 0; i < bolts; i++) {
            ItemStack ammo = shooter.getProjectile(stack);
            if (ammo.isEmpty()) {
                break;
            }
            loaded.add(ammo.copyWithCount(1));
            // **El costo, y es el de vanilla:** un perno del inventario por cada uno cargado.
            // En creativo no se gasta nada, igual que el cargador de la casa. (o_o)
            if (!creative) {
                ammo.shrink(1);
            }
        }
        if (loaded.isEmpty()) {
            // Sin pernos, que conteste vanilla: es su "no hay municion". (o_o)
            return;
        }
        stack.set(net.minecraft.core.component.DataComponents.CHARGED_PROJECTILES,
                net.minecraft.world.item.component.ChargedProjectiles.of(loaded));
        cir.setReturnValue(true);
    }

    /** Los ticks de carga, para la barra, la potencia y el uso. (o_o) */
    @Inject(method = "getChargeDuration", at = @At("HEAD"), cancellable = true)
    private static void cortescombat$chargeTicks(ItemStack stack, LivingEntity shooter,
                                                 CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        // **Los esqueletos y los pillagers no entran.** El rework es del jugador: un saqueador con
        // una ballesta de quince ticks es otro juego, y no es el que se pidio. (o_o)
        if (!tuning.enabled() || !(shooter instanceof net.minecraft.world.entity.player.Player)) {
            return;
        }
        cir.setReturnValue(CrossbowRules.chargeTicks(tuning, WeaponCrossbow.moduleOf(stack)));
    }

    /**
     * Lo que gasta la ballesta en este disparo, en puntos de durabilidad.
     *
     * <p>Ver {@link CrossbowRules#durabilityUse}: el patron sale del valor de dano del stack, asi
     * que un modulo que abarata gasta cero de cada tres y uno que encarece cobra doble de cada
     * cuatro sin un componente mas. (o_o)</p>
     */
    @Inject(method = "getDurabilityUse", at = @At("HEAD"), cancellable = true)
    private void cortescombat$durability(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        CrossbowTuning tuning = CrossbowRework.tuning();
        if (!tuning.enabled()) {
            return;
        }
        CrossbowModule module = WeaponCrossbow.moduleOf(stack);
        cir.setReturnValue(CrossbowRules.durabilityUse(tuning, module, stack.getDamageValue()));
    }

    /**
     * El perno: dano base, perforacion y la marca del modulo.
     *
     * <p><b>El dano base se divide por la velocidad en {@link CrossbowRules#baseDamage}</b>, y la
     * velocidad la multiplica el otro mixin: el producto da el numero del diseno una sola vez. Si
     * los dos se multiplicaran por el factor, un perno de Mira pegaria dos veces mas de lo que
     * dice su tabla. (^_^)</p>
     */
    @Inject(method = "createProjectile", at = @At("RETURN"))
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
        arrow.setBaseDamage(CrossbowRules.baseDamage(tuning, module));
        if (module.pierce() > 0) {
            // **`setPierceLevel` es privado en 1.21.1**, asi que va por el accessor: un mixin de
            // una linea es la via barata y la que el proyecto ya usa para leer privados. (o_o)
            ((com.cortes.combat.mixin.AbstractArrowAccessor) arrow)
                    .cortescombat$setPierceLevel((byte) module.pierce());
        }
        if (module.silent()) {
            // **Sin critico, y es el precio de no dejar rastro.** El critico de una flecha suma
            // dano aleatorio y suelta particulas: las dos cosas son exactamente lo que un disparo
            // de Sigilo no puede tener. (o_o)
            arrow.setCritArrow(false);
        }
        WeaponCrossbow.mark(arrow, module);
    }

    /**
     * El silencio del Sigilo: no se reproduce el sonido del disparo.
     *
     * <p>La marca esta en el perno (ver {@link WeaponCrossbow}) porque {@code shootProjectile} no
     * recibe el arma. Es el mismo dato que lee el impacto, y por eso no hay dos marcas. (o_o)</p>
     */
    @Redirect(method = "shootProjectile",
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
        if (WeaponCrossbow.isSilent(projectile)) {
            return;
        }
        level.playSound(except, x, y, z, sound, source, volume, pitch);
    }
}
