package com.cortes.combat.mixin;

import com.cortes.combat.client.WardenHeartbeatClient;

import net.minecraft.world.entity.monster.warden.Warden;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * El latido del Warden lee NUESTRO aggro: <b>cuanto mas alto el medidor, mas rapido late</b>. (o_o)
 *
 * <p><b>Una sola llamada, y es toda la intervencion.</b> Vanilla pregunta
 * {@code this.tickCount % this.getHeartBeatDelay() == 0} una vez por tick de cliente; redirigir esa
 * llamada cambia el <em>ritmo</em> sin tocar el sonido, el volumen, el tono ni la animacion del
 * pecho, que siguen siendo los de vanilla. El resto de la conducta del Warden no se entera. (o_o)</p>
 *
 * <p><b>Por que un mixin y no un evento.</b> No hay evento para "cada cuanto late el corazon de esta
 * entidad": el reloj vive en un metodo privado del Warden y el sonido es un
 * {@code playLocalSound} del cliente. La jerarquia manda evento antes que mixin, y aca no existe la
 * puerta. (o_o)</p>
 *
 * <p><b>{@code require = 0} y el calculo de vanilla como respaldo.</b> Si otro mod toca
 * {@code Warden#tick}, el latido vuelve al reloj de siempre en vez de tirar el juego; y si el rework
 * esta apagado no se manda aggro, asi que
 * {@link WardenHeartbeatClient#interval(Warden)} devuelve exactamente la cuenta de vanilla. (o_o)</p>
 */
@Mixin(Warden.class)
public abstract class WardenHeartbeatMixin {

    @Redirect(method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/monster/warden/Warden;getHeartBeatDelay()I"),
            require = 0)
    private int cortes$heartbeatFromAggro(Warden warden) {
        WardenHeartbeatClient.noteApplied();
        return WardenHeartbeatClient.interval(warden);
    }
}
