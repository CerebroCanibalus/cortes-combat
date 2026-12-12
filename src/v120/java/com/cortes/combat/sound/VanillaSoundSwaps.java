package com.cortes.combat.sound;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Los tres sonidos de vanilla que este mod graba de nuevo: el disparo del arco, el de la ballesta y
 * el impacto de una flecha. (o_o)
 *
 * <p>Gemelo de la pata compartida: el evento es el mismo y solo cambia el paquete (Forge en vez de
 * NeoForge). Ver el javadoc del original para el porque del evento y de la comparacion por
 * identidad. (o_o)</p>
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
        event.setCanceled(true);
        Vec3 where = at.getPosition();
        event.getLevel().playSound(null, where.x, where.y, where.z, swap,
                event.getSource(), event.getNewVolume(), event.getNewPitch());
    }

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
