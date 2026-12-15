package com.cortes.combat.client;

import com.cortes.combat.sound.CombatSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;

/**
 * El ruido opresivo del Residuo Astral cuando el jugador esta parado encima. (o_o)
 *
 * <p>Es un loop de ambiente, no un one-shot: se prende cuando la misma condicion que activa la
 * vision astral se vuelve verdadera y se corta cuando se suelta. Mismo patron que
 * {@code ColimadorBeamSound}: nada que el servidor tenga que parar, el cliente manda. (^_^)</p>
 */
public final class ResiduoAmbience {

    /** El loop vivo, o {@code null} si no estas sobre el Residuo. (o_o) */
    private static Loop sound;

    private ResiduoAmbience() {
    }

    /** Se llama una vez por frame con la respuesta de "estoy parado sobre Residuo". (o_o) */
    public static void update(Minecraft mc, boolean onResidue) {
        if (mc == null || mc.player == null || mc.level == null) {
            stop();
            return;
        }
        if (sound != null && sound.isStopped()) {
            sound = null;
        }
        if (onResidue && sound == null) {
            SoundEvent event = CombatSounds.event("cortescombat:residuo_loop");
            if (event != null) {
                sound = new Loop(event, mc.player);
                mc.getSoundManager().play(sound);
            }
        } else if (!onResidue && sound != null) {
            sound.cut();
            sound = null;
        }
    }

    /** Corta el loop en el acto; se usa al salir del mundo o cambiar de dimension. (o_o) */
    public static void stop() {
        if (sound != null) {
            sound.cut();
            sound = null;
        }
    }

    /** El loop en si: pegado al oyente, sin atenuacion, hasta que se corte. (o_o) */
    private static final class Loop extends AbstractTickableSoundInstance {

        private final Player follow;

        Loop(SoundEvent event, Player follow) {
            super(event, SoundSource.AMBIENT, RandomSource.create(0L));
            this.follow = follow;
            // **Relativo y sin atenuacion**: el jugador es el centro del efecto. (o_o)
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.looping = true;
            this.volume = 0.85F;
            this.pitch = 1.0F;
        }

        @Override
        public void tick() {
            if (isStopped()) {
                return;
            }
            if (follow == null || follow.isRemoved() || follow.level() == null) {
                stop();
                return;
            }
            this.x = follow.getX();
            this.y = follow.getY();
            this.z = follow.getZ();
        }

        void cut() {
            stop();
        }
    }
}
