package com.cortes.combat.mixin;

import com.cortes.combat.client.WardenMusicClient;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Calla la musica de ambiente mientras suena la del Warden. (o_o)
 *
 * <p><b>La de ambiente la maneja el {@code MusicManager}, no un sonido suelto.</b> Bajarle el
 * volumen a un sonido no sirve: el manager <b>empieza canciones nuevas</b> cada tanto (la de juego,
 * la de bioma, la aleatoria), asi que el unico freno real es <b>no dejar correr su reloj</b> mientras
 * dure la nuestra. Este mixin cancela {@code tick()} cuando {@link WardenMusicClient} avisa que hay
 * una pista del Warden sonando; cuando la nuestra termina, el reloj vuelve y la de ambiente retoma
 * sola. La pista que ya estaba sonando se corta una vez desde el cliente al empezar la nuestra.
 * (o_o)</p>
 *
 * <p>Es un mixin de CLIENTE: {@code MusicManager} no existe en el server. Va en la lista
 * {@code client} de las dos configs de mixins. (o_o)</p>
 */
@Mixin(MusicManager.class)
public abstract class MusicManagerMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void cortes$silenceAmbientForWardenMusic(CallbackInfo callback) {
        if (WardenMusicClient.suppressingAmbient()) {
            callback.cancel();
        }
    }
}
