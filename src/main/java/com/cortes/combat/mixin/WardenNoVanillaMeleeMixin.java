package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.warden.WardenStore;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apaga el golpe de melee de VANILLA del Warden cuando el rework esta encendido. (o_o)
 *
 * <p><b>La conducta {@code MeleeAttack} no tiene un metodo donde inyectar.</b> Es una fabrica: su
 * cuerpo vive en una lambda de {@code create(int)}, y un {@code @Inject} contra un lambda es un
 * objetivo que cambia de nombre con cada recompilacion. La puerta estable es la que la lambda
 * <em>llama</em>: {@code Mob#doHurtTarget}. Devolver {@code false} ahi deja la conducta corriendo
 * (mira, gira el brazo, pone su enfriamiento) pero sin dano, que es exactamente lo que queremos: el
 * dano del golpe basico lo pone {@code WardenAttacks.maul} con sus 13,44 y su 80 % de penetracion.
 * (o_o)</p>
 *
 * <p>Solo el Warden: un infestado o cualquier otro {@code Mob} sigue pegando normal. (o_o)</p>
 *
 * <p><b>Y el ALCANCE de esa conducta tambien se apaga, no solo el dano.</b> {@code MeleeAttack}
 * hace {@code swing()} ANTES de {@code doHurtTarget}: cancelar solo el dano dejaba el brazo
 * moviendose sin golpe, que es exactamente el "golpe fantasma" del playtest. Con
 * {@code isWithinMeleeAttackRange} devolviendo {@code false} en la fase 2, la conducta ni siquiera
 * entra, y el unico que decide alcance y golpe es {@code WardenAttacks.maul}. (o_o)</p>
 */
@Mixin(Mob.class)
public abstract class WardenNoVanillaMeleeMixin {

    @Inject(method = "doHurtTarget", at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaWardenMelee(Entity target, CallbackInfoReturnable<Boolean> callback) {
        // **Solo en la pelea de jefe.** En el escondite el Warden sigue cazando mobs con su melee de
        // vanilla: ahi no hay jugador al que pegarle (el escondite se lo prohibe) y apagarlo dejaria
        // la caceria sin dano. El golpe basico de 13,44 reemplaza al de vanilla solo en la fase 2.
        // (o_o)
        if ((Object) this instanceof Warden warden && ServerConfig.wardenTuning().enabled()
                && WardenStore.phase(warden).boss()) {
            callback.setReturnValue(false);
        }
    }

    /**
     * Apaga la PUERTA de la conducta de melee en la fase 2. (o_o)
     *
     * <p><b>Sin esto, el swing de vanilla sale con o sin golpe.</b> {@code MeleeAttack} pregunta
     * alcance a este metodo, mueve el brazo y recien despues pide el dano; el motor del rework pide
     * su propio alcance ({@code WardenAttacks.MAUL_REACH}). Dos puertas con dos numeros distintos
     * eran un brazo que se movia en un rango donde el golpe no existia. Devolver {@code false} aca
     * deja una sola puerta: la nuestra.</p>
     *
     * <p>En el escondite no se toca: ahi la conducta pega de verdad contra los mobs que caza.</p>
     */
    @Inject(method = "isWithinMeleeAttackRange(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaMeleeRange(LivingEntity target,
                                            CallbackInfoReturnable<Boolean> callback) {
        if ((Object) this instanceof Warden warden && ServerConfig.wardenTuning().enabled()
                && WardenStore.phase(warden).boss()) {
            callback.setReturnValue(false);
        }
    }
}
