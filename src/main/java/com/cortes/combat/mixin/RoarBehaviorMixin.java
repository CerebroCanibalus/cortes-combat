package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.ai.behavior.warden.Roar;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Apaga el rugido de VANILLA (conducta {@code Roar}) cuando el rework esta encendido. (o_o)
 *
 * <p><b>El rugido de vanilla interrumpe la pelea.</b> {@code SetRoarTarget} lo dispara en IDLE
 * cuando hay furia >= 80 y no hay {@code ATTACK_TARGET}; {@code Roar#start} pone la pose
 * {@code ROARING} durante 40 ticks, y a los 25 suena {@code WARDEN_ROAR}. Cada vez que el target
 * cambiaba (o la furia bajaba del umbral antes del siguiente muestreo) el jefe quedaba dos segundos
 * plantado rugiendo: gratis para el jugador y muy vulnerable para el jefe. (o_o)</p>
 *
 * <p><b>Se cancela el ARRANQUE y se borra la memoria.</b> Asi la actividad ROAR ni empieza ni
 * suena; el aviso de cambio de objetivo se da con un gruñido corto en
 * {@code WardenEngine#focus}, sin pose ni clip. {@code ROAR_SOUND_COOLDOWN} bloquea el sonido por
 * si el cerebro alcanza a tickear la conducta en el mismo tick. (o_o)</p>
 *
 * <p>{@code require = 0}: si otro mod toca esta clase, el juego no se cae. (._.)</p>
 */
@Mixin(Roar.class)
public abstract class RoarBehaviorMixin {

    @Inject(method = "start(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/entity/monster/warden/Warden;J)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaRoar(ServerLevel level, Warden warden, long gameTime,
                                      CallbackInfo callback) {
        if (!ServerConfig.wardenTuning().enabled()) {
            return;
        }
        warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
        warden.getBrain().setMemoryWithExpiry(MemoryModuleType.ROAR_SOUND_COOLDOWN,
                Unit.INSTANCE, 40L);
        callback.cancel();
    }
}
