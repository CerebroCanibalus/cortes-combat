package com.cortes.combat.mixin;

import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.BowRules;
import com.cortes.combat.ranged.BowTuning;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * La flecha del arco: velocidad y dano, <b>en el unico punto donde el proyectil y la velocidad se
 * tocan a la vez</b>.
 *
 * <h2>Por que aca y no en un evento</h2>
 *
 * <p>No hay evento de disparo: NeoForge 21.1.250 no tiene {@code ProjectileShootEvent} (verificado
 * para el diseno del ranged, Â§9). El evento de proyectil que existe es el de impacto, y ahi ya es
 * tarde para la velocidad. Asi que el hook es el metodo que crea y lanza: 1.21.1 lo refactorizo en
 * {@code BowItem#shootProjectile}, que recibe el proyectil, la velocidad y el tirador juntos.</p>
 *
 * <h2>Los dos numeros</h2>
 *
 * <p><b>La velocidad</b> se multiplica por {@code arrowSpeed} y punto. <b>El dano</b> no: el dano
 * de la flecha es {@code velocidad * baseDamage}, asi que multiplicar los dos por el numero del
 * diseno lo aplicaria dos veces. {@link BowRules#baseDamageScale} divide el factor de velocidad,
 * y el resultado es que <em>lo que se pide es lo que pega</em>: 1.25 de velocidad con 0.70 de dano
 * final.</p>
 *
 * <p><b>Power le suma por encima de este factor.</b> El encantamiento modifica el dano base
 * <em>en el impacto</em> (1.21.1, {@code EnchantmentHelper.modifyDamage} en
 * {@code AbstractArrow#onHitEntity}), despues de que este hook haya corrido. Un arco con Power V
 * pega un poco mas del 70% de un arco con Power V de vanilla, y eso es una decision: el numero del
 * diseno es de la flecha sin encantar, y escalar tambien los encantamientos seria rebalancearlos
 * desde el arco.</p>
 */
@Mixin(BowItem.class)
public abstract class BowArrowMixin {

    /**
     * Un impacto por flecha (multishot llama a esto una vez por proyectil), con la velocidad ya
     * resuelta por la potencia de la tension.
     */
    @Redirect(require = 1, method = "shootProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/Projectile;shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V"))
    private void cortescombat$bowArrow(Projectile arrow, Entity shooter, float xRot, float yRot,
                                       float zRot, float velocity, float inaccuracy,
                                       LivingEntity shooterArg, Projectile projectileArg, int index,
                                       float velocityArg, float inaccuracyArg, float angle,
                                       LivingEntity target) {
        BowTuning tuning = BowRework.tuning();
        // **El dano base se escala ANTES del disparo**, que es cuando todavia vale: despues, el
        // impacto lee la velocidad y el producto queda en el 80% que pide el numero. (o_o)
        if (arrow instanceof AbstractArrow sketch) {
            sketch.setBaseDamage(sketch.getBaseDamage() * BowRules.baseDamageScale(tuning));
        }
        // **La desviacion sale de la potencia, no de un 1.0 fijo.** `velocity` llega como
        // `potencia * 3.0` (`BowItem#releaseUsing`), asi que dividir por 3 la recupera: a carga
        // plena el tiro es determinista y casi sin tensar se abre. Ver `BowRules#inaccuracy`. (^_^)
        float power = Math.max(0.0F, Math.min(1.0F, velocity / 3.0F));
        float spread = BowRules.inaccuracy(power, tuning);
        arrow.shootFromRotation(shooter, xRot, yRot, zRot,
                velocity * BowRules.speedScale(tuning), spread);
    }
}
