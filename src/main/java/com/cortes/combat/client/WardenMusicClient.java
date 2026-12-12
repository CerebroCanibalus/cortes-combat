package com.cortes.combat.client;

import com.cortes.combat.net.WardenMusicPayload;
import com.cortes.combat.sound.CombatSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.Warden;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * La musica del Warden, del lado del cliente: la de calma y la de jefe, en loop y con crossfade.
 * (o_o)
 *
 * <p><b>Dos pistas vivas y un estado por Warden.</b> El servidor manda, por cada Warden que el
 * jugador trackea, si esta de calma o en pelea ({@code WardenMusicPayload}); aca se guarda ese
 * estado por id y cada tick se elige el Warden mas cercano de cada tipo. La pista sigue a ese
 * cuerpo (posicion), asi que la musica se oye <b>cerca</b> del Warden y no en todo el mundo. (o_o)</p>
 *
 * <p><b>El crossfade es un volumen que sube y baja, no un corte.</b> Cuando aparece la pelea, la
 * calma baja y la de jefe sube a la vez durante {@link #FADE_TICKS}; cuando el Warden se va o muere,
 * la que estaba suena baja hasta cero y se detiene sola. Las dos van en loop: la pista no termina,
 * la mezcla la decide este archivo. (o_o)</p>
 *
 * <p><b>La de jefe solo existe con aggro de jugador.</b> El servidor manda {@code BOSS} unicamente
 * cuando la pelea se abrio por un jugador; un Warden enojado con mobs sigue mandando {@code CALM} y
 * suena la tranquila. (o_o)</p>
 */
public final class WardenMusicClient {

    /** Mas lejos que esto no suena: la musica es del Warden, no del bioma. (o_o) */
    private static final double MUSIC_RANGE_SQR = 64.0D * 64.0D;

    /** Ticks del crossfade (40 = 2 s): "semi-suave", ni un corte ni una eternidad. (o_o) */
    private static final int FADE_TICKS = 40;

    /** Cuanto mueve el volumen por tick en el crossfade. (o_o) */
    private static final float FADE_STEP = 1.0F / FADE_TICKS;

    private static final String CALM_SOUND = "cortescombat:warden_music_calm";
    private static final String BOSS_SOUND = "cortescombat:warden_music_boss";

    /** El estado de musica por id de Warden, tal como lo mando el servidor. (o_o) */
    private static final Map<Integer, Integer> STATES = new HashMap<>();

    /** Si hay musica del Warden sonando: mientras lo este, se calla la de ambiente de vanilla. (o_o) */
    private static boolean suppressing;

    private static Track calm;
    private static Track boss;

    private WardenMusicClient() {
    }

    /**
     * Si la musica del Warden esta sonando, para que {@code MusicManagerMixin} calle la de ambiente.
     * (o_o)
     *
     * <p><b>La de ambiente es del {@code MusicManager} de vanilla, no un sonido suelto.</b> No basta
     * con bajarle el volumen: hay que frenar su reloj mientras dura la nuestra, o retoma la cancion
     * cuando termina la actual. Este flag lo lee el mixin en el hilo del cliente. (o_o)</p>
     */
    public static boolean suppressingAmbient() {
        return suppressing;
    }

    /** Lo que llega del servidor: el estado de un Warden. (o_o) */
    public static void accept(WardenMusicPayload payload) {
        int state = payload.state() == WardenMusicPayload.BOSS
                ? WardenMusicPayload.BOSS
                : WardenMusicPayload.CALM;
        STATES.put(payload.entityId(), state);
    }

    /** Un paso del reloj del cliente: elige la pista y la mezcla. (o_o) */
    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            STATES.clear();
            stop(calm);
            stop(boss);
            calm = null;
            boss = null;
            suppressing = false;
            return;
        }
        // Los ids que ya no existen (el Warden murio, se descargo, cambio de mundo) no se quedan
        // pegados: un mapa que solo crece es una fuga de memoria en un server largo. (o_o)
        Iterator<Map.Entry<Integer, Integer>> entries = STATES.entrySet().iterator();
        while (entries.hasNext()) {
            Entity entity = minecraft.level.getEntity(entries.next().getKey());
            if (!(entity instanceof Warden warden) || !warden.isAlive()) {
                entries.remove();
            }
        }

        Warden calmWarden = nearest(minecraft, WardenMusicPayload.CALM);
        Warden bossWarden = nearest(minecraft, WardenMusicPayload.BOSS);
        calm = drive(calm, calmWarden, CALM_SOUND, minecraft);
        boss = drive(boss, bossWarden, BOSS_SOUND, minecraft);

        // La de ambiente se calla una vez, al empezar la nuestra, y el reloj del MusicManager se
        // frena por el mixin mientras siga activa. Al terminar (Warden lejos o muerto), vuelve sola.
        // (o_o)
        boolean active = calm != null || boss != null;
        if (active && !suppressing) {
            minecraft.getMusicManager().stopPlaying();
        }
        suppressing = active;
    }

    /** El Warden mas cercano con ese estado de musica, dentro del rango audible. (o_o) */
    private static Warden nearest(Minecraft minecraft, int state) {
        Warden best = null;
        double bestDistance = MUSIC_RANGE_SQR;
        for (Map.Entry<Integer, Integer> entry : STATES.entrySet()) {
            if (entry.getValue() != state) {
                continue;
            }
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (!(entity instanceof Warden warden) || !warden.isAlive()) {
                continue;
            }
            double distance = warden.distanceToSqr(minecraft.player);
            if (distance <= bestDistance) {
                bestDistance = distance;
                best = warden;
            }
        }
        return best;
    }

    /**
     * Lleva una pista hacia su objetivo: la arranca si hace falta y la apaga cuando ya no toca.
     * (o_o)
     */
    private static Track drive(Track track, Warden target, String sound, Minecraft minecraft) {
        if (track != null && track.isStopped()) {
            track = null;
        }
        if (target != null) {
            if (track == null) {
                track = new Track(CombatSounds.event(sound), target);
                minecraft.getSoundManager().play(track);
            }
            track.follow(target);
            track.fadeTo(1.0F);
        } else if (track != null) {
            track.fadeTo(0.0F);
        }
        return track;
    }

    private static void stop(Track track) {
        if (track != null) {
            track.stopNow();
        }
    }

    /**
     * Una pista en loop que sigue a un Warden y se apaga sola. (o_o)
     *
     * <p><b>{@code isLooping()} es lo que la hace infinita</b>; el volumen es lo unico que cambia.
     * {@code volume} y las coordenadas son campos {@code protected} de {@code AbstractSoundInstance}
     * (los mismos que usa {@link FollowingSoundInstance}), asi que se tocan desde el {@code tick}
     * sin pedir permisos. (o_o)</p>
     */
    private static final class Track extends AbstractTickableSoundInstance {

        private Warden target;
        private float targetVolume;

        Track(SoundEvent event, Warden target) {
            super(event, SoundSource.MUSIC, RandomSource.create(0L));
            this.target = target;
            this.volume = 0.0F;
            // NONE y no LINEAR: la musica no se atenua por distancia, la mezcla la gobierna este
            // archivo (rango + crossfade). Con LINEAR el `attenuation_distance` de 16 bloques
            // dejaria la pista muda a media distancia. (o_o)
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public boolean isLooping() {
            return true;
        }

        /**
         * Deja arrancar la pista aunque el volumen inicial sea cero. (o_o)
         *
         * <p><b>Sin esto la musica nunca sonaba.</b> {@code SoundEngine.play} descarta un sonido de
         * volumen cero ("Skipped playing sound ..., volume was zero") y el canal no se crea: el
         * ramping de {@link #tick()} subia un volumen que no tenia canal. Con {@code true}, el canal
         * nace mudo y el primer fade lo enciende. (o_o)</p>
         */
        @Override
        public boolean canStartSilent() {
            return true;
        }

        void follow(Warden warden) {
            this.target = warden;
        }

        void fadeTo(float volume) {
            this.targetVolume = volume;
        }

        /** Parada inmediata para afuera de la clase: {@code stop()} es {@code protected}. (o_o) */
        void stopNow() {
            stop();
        }

        @Override
        public void tick() {
            if (isStopped()) {
                return;
            }
            if (target == null || target.isRemoved() || !target.isAlive()) {
                stop();
                return;
            }
            // La boca no: el centro del cuerpo, un poco arriba de los pies. (o_o)
            this.x = target.getX();
            this.y = target.getY() + target.getBbHeight() * 0.6D;
            this.z = target.getZ();
            if (this.volume < targetVolume) {
                this.volume = Math.min(targetVolume, this.volume + FADE_STEP);
            } else if (this.volume > targetVolume) {
                this.volume = Math.max(targetVolume, this.volume - FADE_STEP);
            }
            if (targetVolume <= 0.0F && this.volume <= 0.0F) {
                stop();
            }
        }
    }
}
