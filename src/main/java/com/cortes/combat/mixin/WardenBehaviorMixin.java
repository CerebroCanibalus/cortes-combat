package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.warden.WardenPhase;
import com.cortes.combat.warden.WardenStore;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * El comportamiento vanilla del Warden que el rework tiene que domar. (o_o)
 *
 * <p><b>Dos hechos, y los dos son del Warden vanilla, no de nuestro motor.</b></p>
 *
 * <p><b>1. No huele ni oye a sus propios infestados.</b> {@code canTargetEntity} no excluye a los
 * infestados, asi que el Warden los "escucha" (suben su furia) y hasta los persigue: ruido injusto
 * para el jugador, porque ese ruido lo pone el propio bicho. Devolver {@code false} para un
 * infestado lo saca del olfato, del oido de vibrar y de la furia de una sola vez. La caza de la clase
 * no-sculk del motor NO pasa por aca (usa su propio {@code nearestPrey}), asi que no se rompe.
 * (o_o)</p>
 *
 * <p><b>2. En el escondite no sube furia vanilla.</b> {@code increaseAngerAt} se llama al oler
 * ({@code Sniffing}), al <b>tocarlo</b> ({@code doPush}) y al oir vibraciones; {@code hurt} ademas
 * fija el objetivo con {@code setAttackTarget}. Todo eso hacia que el Warden atacara en la fase 1
 * aunque nuestro medidor estuviera en cero ("entra en aggro solo"). Cancelarlo mientras esta
 * escondido deja el aggro tipado del motor como la unica puerta; en la fase de jefe ({@code hiding()}
 * falso) el vanilla vuelve y pelea. El {@code WardenEntitySensorMixin} sigue borrando el olfato, para
 * que ademas no husmee. (o_o)</p>
 *
 * <p>{@code require = 0} en cada inyeccion: si otro mod toca estos metodos, no se cae el juego y el
 * Warden vuelve al vanilla en ese punto. Un guard en {@code WardenWiringTest} avisa si el
 * cableado se pierde. (o_o)</p>
 */
@Mixin(Warden.class)
public abstract class WardenBehaviorMixin {

    /** Un infestado no es presa del Warden: ni lo huele, ni lo oye, ni le sube la furia. (o_o) */
    @Inject(method = "canTargetEntity(Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$ignoreItsOwnHorde(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (entity != null && ServerConfig.wardenTuning().enabled()
                && WardenStore.infested(entity)) {
            callback.setReturnValue(false);
        }
    }

    /**
     * En el escondite, la furia vanilla <b>solo se cancela para el JUGADOR</b>. (o_o)
     *
     * <p><b>Los mobs si suben la furia vanilla, y es a proposito.</b> La actividad FIGHT del Warden
     * vanilla arranca y se sostiene con {@code getAngerLevel().isAngry()} (80+ de furia del
     * objetivo): el motor puede poner {@code ATTACK_TARGET}, pero si la furia del objetivo es cero
     * {@code StopAttackingIfTargetInvalid} borra la memoria en el tick siguiente. Ese era el bug de
     * "el Warden no entra en aggro de mobs". El jugador sigue sin acumular furia vanilla aca (eso
     * es del motor, por ruido/dano). (o_o)</p>
     */
    @Inject(method = "increaseAngerAt(Lnet/minecraft/world/entity/Entity;IZ)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaAngerInHiding(Entity entity, int offset, boolean playSound,
                                               CallbackInfo callback) {
        if (hiding() && (entity == null || entity instanceof Player)) {
            callback.cancel();
        }
    }

    /** Y no fija objetivo vanilla en el escondite salvo que sea un mob (los del motor). (o_o) */
    @Inject(method = "setAttackTarget(Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaTargetInHiding(LivingEntity target, CallbackInfo callback) {
        if (hiding() && (target == null || target instanceof Player)) {
            callback.cancel();
        }
    }

    /**
     * La excavacion es una pausa CASTIGABLE, <b>menos el viaje bajo tierra</b>. (o_o)
     *
     * <p><b>La pose {@code DIGGING}/{@code EMERGING} de vanilla hace al Warden invulnerable</b>
     * porque solo se usaba para aparecer/desaparecer del mundo. Nuestro uso es un movimiento
     * telegrafiado y con enfriamiento, y el diseno pide que el jugador pueda pegarle para
     * castigarlo: devolver {@code false} abre esa ventana en la ida y en la vuelta.</p>
     *
     * <p><b>Pero el tramo subterraneo NO.</b> Ahi el jefe no existe para el jugador (esta invisible
     * y sin IA); dejarlo hittable era el bug del playtest del 2026-12-11: se le pegaba al piso y
     * "se quedaba bajo tierra" con la entidad viva. La puerta pregunta el tramo, no solo si esta
     * excavando. (o_o)</p>
     */
    @Inject(method = "isInvulnerableTo(Lnet/minecraft/world/damagesource/DamageSource;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$punishTheDig(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        WardenPhase phase = WardenStore.phase((Warden) (Object) this);
        if (ServerConfig.wardenTuning().enabled() && phase.digging() && !phase.underground()) {
            callback.setReturnValue(false);
        }
    }

    private boolean hiding() {
        return ServerConfig.wardenTuning().enabled()
                && WardenStore.phase((Warden) (Object) this).hiding();
    }
}
