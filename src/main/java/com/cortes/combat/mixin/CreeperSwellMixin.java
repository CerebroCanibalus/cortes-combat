package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.warden.WardenStore;

import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * La crisalida de sculk no enciende la mecha de vanilla. (o_o)
 *
 * <p><b>{@code setSwellDir(-1)} desde el tick del motor no alcanzaba, y el playtest lo vio como
 * "a veces explotan como creeper normal".</b> El tick del motor corre al principio del tick y la
 * conducta {@code SwellGoal} de la IA escribe {@code setSwellDir(1)} después; con un tick de
 * ventaja, {@code Creeper#tick} suma uno por tick y a los treinta revienta. Un creeper infestado
 * tiene que reventar en su pulso, no en la mecha.</p>
 *
 * <p><b>Se cancela solo el valor positivo.</b> El {@code -1} que apaga la mecha sigue pasando, y el
 * pulso de {@code WardenEngine} no usa {@code swellDir} para nada: es una entidad que se va sin
 * estallar. Las dos patas comparten esta puerta; {@code require = 0} deja el juego en pie si otro
 * mod toca el metodo.</p>
 */
@Mixin(Creeper.class)
public abstract class CreeperSwellMixin {

    @Inject(method = "setSwellDir(I)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$noVanillaSwell(int swellDir, CallbackInfo callback) {
        if (swellDir > 0 && ServerConfig.wardenTuning().enabled()
                && WardenStore.infested((Creeper) (Object) this)) {
            callback.cancel();
        }
    }
}
