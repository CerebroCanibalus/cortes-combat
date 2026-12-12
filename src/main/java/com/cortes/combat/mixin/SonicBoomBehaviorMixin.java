package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Apaga el haz sonico de VANILLA cuando el rework esta encendido. (o_o)
 *
 * <p><b>El rework no puede convivir con la habilidad que vino a reemplazar.</b> El Warden de
 * vanilla tiene una conducta {@code SonicBoom} colgada de su brain de pelea: se carga 60 ticks y
 * pega 10 de dano del tipo {@code sonic_boom}, que atraviesa bloques, ignora armadura, encantamientos
 * y guardia. Nuestro motor elige los ataques a mano, pero el brain sigue corriendo; sin esta puerta,
 * el jugador comia el control mental Y el rayo injusto, y el rework no cambiaba nada. (o_o)</p>
 *
 * <p><b>Se cancela el ARRANQUE, no el tick.</b> {@code checkExtraStartConditions} es la puerta que
 * el brain consulta antes de comprometer la conducta: devolver {@code false} la deja sin empezar y
 * sin tocar las memorias de enfriamiento. Cancelar a mitad seria un haz que se corta solo. (o_o)</p>
 *
 * <p>{@code require = 0}: si otro mod toca esta clase, el juego no se cae; en el peor caso vuelve el
 * sonic de vanilla en ese punto y el guard de cableado avisa. (._.)</p>
 */
@Mixin(SonicBoom.class)
public abstract class SonicBoomBehaviorMixin {

    @Inject(method = "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;"
                    + "Lnet/minecraft/world/entity/monster/warden/Warden;)Z",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaSonicBoom(ServerLevel level, Warden warden,
                                           CallbackInfoReturnable<Boolean> callback) {
        if (ServerConfig.wardenTuning().enabled()) {
            callback.setReturnValue(false);
        }
    }
}
