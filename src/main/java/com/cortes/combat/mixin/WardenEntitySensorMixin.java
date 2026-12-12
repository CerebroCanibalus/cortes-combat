package com.cortes.combat.mixin;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.warden.WardenCompat;
import com.cortes.combat.warden.WardenStore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.WardenEntitySensor;
import net.minecraft.world.entity.monster.warden.Warden;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Apaga el OLFATO del Warden mientras esta en la fase de escondite. (o_o)
 *
 * <p><b>Donde esta el olfato, exactamente.</b> No es un metodo llamado "smell": es
 * {@code WardenEntitySensor#doTick}, que guarda al cuerpo atacable mas cercano (a 24 bloques) en
 * {@code NEAREST_ATTACKABLE}; {@code TryToSniff} lo lee y dispara el olfateo, y {@code Sniffing} sube
 * la furia si el cuerpo esta a menos de 6 bloques. Borrar esa memoria en el escondite deja al
 * Warden <b>sordo al olor pero atento al ruido</b> (la vibracion no pasa por aca), que es justo el
 * diseno. (^_^)</p>
 *
 * <p><b>TAIL y no HEAD, y no se cancela nada.</b> Borrar al final conserva lo que el sensor padre
 * escribio ({@code NEAREST_LIVING_ENTITIES}) y solo quita el objetivo del olfato; cancelar el sensor
 * entero romperia otros comportamientos. Es la intervencion mas chica que logra el efecto. (o_o)</p>
 *
 * <p><b>{@code require = 0} es la promesa de compatibilidad.</b> Si otro mod renombro, reemplazo o
 * reescribio este metodo, la inyeccion NO se aplica y no se cae el juego: {@link
 * WardenCompat#reportIfMissing()} escribe un error claro y el Warden vuelve al olfato de vanilla. El
 * mixin comparte el paquete con la pata de 1.20.1 porque solo usa tipos de Minecraft (Mojmap), que
 * son los mismos en las dos. (o_o)</p>
 */
@Mixin(WardenEntitySensor.class)
public abstract class WardenEntitySensorMixin {

    @Inject(method = "doTick", at = @At("TAIL"), require = 0)
    private void cortes$gateSmell(ServerLevel level, Warden entity, CallbackInfo callback) {
        // Marca que el mixin SI corre, para que el motor no reporte una incompatibilidad falsa. (o_o)
        WardenCompat.markSmellGateApplied();
        if (!ServerConfig.wardenTuning().enabled()) {
            return;
        }
        if (WardenStore.phase(entity).hiding()) {
            entity.getBrain().eraseMemory(MemoryModuleType.NEAREST_ATTACKABLE);
        }
    }
}
