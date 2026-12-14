package com.cortes.combat.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * El zumbido del haz del Colimador, en loop y pegado al tirador. (o_o)
 *
 * <p>Misma idea que {@code FollowingSoundInstance}: el cliente arranca el sonido cuando el haz se
 * enciende y lo corta cuando se apaga, asi que no hay nada que el servidor tenga que parar. La
 * diferencia es que este repite ({@code looping}) hasta que se corta. (^_^)</p>
 */
public final class ColimadorBeamSound extends AbstractTickableSoundInstance {

    private final Player follow;

    public ColimadorBeamSound(SoundEvent soundEvent, float pitch, Player follow) {
        super(soundEvent, SoundSource.PLAYERS, RandomSource.create(0L));
        this.follow = follow;
        this.pitch = pitch;
        // El ogg ya esta masterizado a volumen normal: 1.0 a pleno, como cualquier arma. (o_o)
        this.volume = 1.0F;
        this.looping = true;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
    }

    @Override
    public void tick() {
        if (isStopped()) {
            return;
        }
        if (follow == null || follow.isRemoved()) {
            stop();
            return;
        }
        this.x = follow.getX();
        this.y = follow.getY();
        this.z = follow.getZ();
    }

    /** Corta el zumbido en el acto: el haz se apago. (o_o) */
    public void cut() {
        stop();
    }
}
