package com.cortes.combat.sound;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;

/**
 * Los tres sonidos de vanilla que este mod graba de nuevo: el disparo del arco, el de la ballesta y
 * el impacto de una flecha. (o_o)
 *
 * <h2>Por que un evento y no un mixin</h2>
 *
 * <p><b>Porque el juego ya publica el punto exacto.</b> {@code PlayLevelSoundEvent} se dispara
 * desde {@code Level#playSound} <em>antes</em> de que el sonido salga, se puede cancelar, y trae la
 * posicion y el volumen. Cancelar y volver a pedir el nuestro desde el mismo lugar es toda la
 * operacion; un mixin sobre {@code BowItem} y otro sobre {@code CrossbowItem} y otro sobre
 * {@code AbstractArrow} serian tres inyecciones para hacer lo mismo, y ademas atadas a tres clases
 * que cambian de version.</p>
 *
 * <h2>Por que se compara por identidad y no por nombre</h2>
 *
 * <p>Los {@code SoundEvents} de vanilla son singletons del registro, y el evento los entrega como
 * {@code Holder} que envuelve ese mismo objeto. Comparar contra {@code SoundEvents.ARROW_SHOOT}
 * agarra el evento correcto y, si algun dia Mojang le cambia el id, sigue agarrandolo: el nombre
 * seria lo que se rompe en silencio. Los nuestros no aparecen jamas en esta lista, que es lo que
 * corta la recursion del reenvio.</p>
 *
 * <h2>Lo que NO se toca</h2>
 *
 * <p>Solo {@code AtPosition}, que es como el juego pide estos tres. Un sonido colgado de una
 * entidad ({@code AtEntity}) no se toca porque no es ninguno de estos: la ballesta y el arco piden
 * en coordenadas, y la flecha tambien.</p>
 */
public final class VanillaSoundSwaps {

    private static final String BOW_SHOT = "cortescombat:bow_shoot";
    private static final String CROSSBOW_SHOT = "cortescombat:crossbow_shoot";
    private static final String ARROW_HIT = "cortescombat:arrow_hit";

    private VanillaSoundSwaps() {
    }

    @SubscribeEvent
    public static void onPlaySound(PlayLevelSoundEvent event) {
        if (!(event instanceof PlayLevelSoundEvent.AtPosition at)) {
            return;
        }
        String ours = replacementFor(event.getSound());
        if (ours == null) {
            return;
        }
        SoundEvent swap = CombatSounds.event(ours);
        if (swap == null) {
            return;
        }
        // **Se cancela primero y se pide despues.** Si se pidiera primero, el vanilla saldria
        // ademas del nuestro y el arco sonaria dos veces en el mismo tick. (o_o)
        event.setCanceled(true);
        Vec3 where = at.getPosition();
        event.getLevel().playSound(null, where.x, where.y, where.z, swap,
                event.getSource(), event.getNewVolume(), event.getNewPitch());
    }

    /**
     * El nombre del nuestro que reemplaza a este sonido, o {@code null} si no es de los tres.
     *
     * <p><b>El impacto de flecha son dos eventos de vanilla.</b> {@code entity.arrow.hit} es el
     * impacto contra un bloque o un mob, y {@code entity.arrow.hit_player} el que suena en la oreja
     * del jugador al que le dieron. Son el mismo hecho desde dos lugares, asi que van al mismo
     * archivo -- y por eso la grabacion son cuatro variantes: la flecha clavandose siempre en el
     * mismo tono se vuelve un metronomo. (o_o)</p>
     */
    private static String replacementFor(Holder<SoundEvent> holder) {
        if (holder == null) {
            return null;
        }
        SoundEvent sound = holder.value();
        if (sound == SoundEvents.ARROW_SHOOT) {
            return BOW_SHOT;
        }
        if (sound == SoundEvents.CROSSBOW_SHOOT) {
            return CROSSBOW_SHOT;
        }
        if (sound == SoundEvents.ARROW_HIT || sound == SoundEvents.ARROW_HIT_PLAYER) {
            return ARROW_HIT;
        }
        return null;
    }
}
