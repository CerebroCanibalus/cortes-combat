package com.cortes.combat.mixin;

import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.CrossbowRules;
import com.cortes.combat.ranged.CrossbowTuning;
import com.cortes.combat.ranged.WeaponCrossbow;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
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
 * La velocidad del perno: <b>el punto donde el arma y el tiro se tocan</b>.
 *
 * <h2>Por que aca y no en {@code CrossbowItem}</h2>
 *
 * <p>Porque en 1.21.1 {@code CrossbowItem#shootProjectile} <b>no recibe el arma</b>: recibe el
 * tirador, el proyectil y los numeros. El modulo vive en el arma, asi que el unico lugar donde las
 * dos cosas estan juntas es {@code ProjectileWeaponItem#shoot}, que tiene el {@code ItemStack} y
 * llama a {@code shootProjectile} una vez por perno. Se redirige la llamada y se le pasa la
 * velocidad y la apertura de la tabla. (o_o)</p>
 *
 * <p><b>La guarda es el item.</b> {@code shoot} es el mismo metodo del arco y de la ballesta, asi
 * que todo lo de aca pregunta {@code weapon.is(Items.CROSSBOW)} antes de tocar nada: un arco sigue
 * haciendo su cuenta en {@code BowArrowMixin} y este mixin no la ve. (^_^)</p>
 *
 * <p><b>El handler lleva el receptor, y eso se aprendio en el arranque.</b> Aunque el metodo que
 * contiene la llamada sea de instancia, {@code @Redirect} pasa el objeto de la llamada como primer
 * argumento: sin el {@code self} la firma no cierra y el juego no arranca
 * ({@code Found unexpected argument type LivingEntity at index 0}). Compila igual, y por eso el
 * dato es la leccion y no una preferencia. (o_o)</p>
 */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponShotMixin {

    /** La llamada original, sombreada para poder reemplazarla con otros numeros. (o_o) */
    @Shadow
    protected abstract void shootProjectile(LivingEntity shooter, Projectile projectile, int index,
                                            float velocity, float inaccuracy, float angle,
                                            LivingEntity target);

    @Redirect(method = "shoot",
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
        // **La apertura es la de la tabla y no la del encantamiento.** Sin Multishot vanilla da
        // cero, asi que una rafaga de tres saldria por el mismo agujero; el abanico se abre aca,
        // centrado en el tiro. (o_o)
        int bolts = CrossbowRules.bolts(module);
        float extra = bolts > 1 ? module.spread() * (index - (bolts - 1) / 2.0F) : 0.0F;
        this.shootProjectile(shooter, projectile, index,
                CrossbowRules.boltSpeed(tuning, module),
                CrossbowRules.inaccuracy(tuning, module),
                angle + extra, target);
    }
}
