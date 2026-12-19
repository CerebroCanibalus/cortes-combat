package com.cortes.combat.warden;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.net.WardenAggroPayload;
import com.cortes.combat.net.WardenInfestPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * El puente de 1.20.1: los mismos cuatro eventos, con los nombres de Forge. (o_o)
 *
 * <p><b>Tres diferencias y ninguna mas:</b> el tick es {@code LivingEvent.LivingTickEvent} (NeoForge
 * lo movio a {@code EntityTickEvent}), el dano es {@code LivingHurtEvent} con {@code getAmount()}
 * (NeoForge usa {@code LivingDamageEvent.Post} con {@code getNewDamage()}), y el bus es
 * {@code Mod.EventBusSubscriber.Bus.FORGE}. Todo lo demas llama al MISMO {@link WardenEngine}. (^_^)</p>
 */
@Mod.EventBusSubscriber(modid = CortesCombat.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class WardenEvents {

    private WardenEvents() {
    }

    /**
     * Un segundo Warden <b>natural</b> no aparece si ya hay uno a 100 bloques. (o_o)
     * Gemelo de 1.21.1: en Forge el evento es {@code MobSpawnEvent.FinalizeSpawn}. (o_o)
     */
    @SubscribeEvent
    public static void onFinalizeSpawn(
            net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn event) {
        if (!(event.getEntity() instanceof Warden warden)
                || !ServerConfig.wardenTuning().enabled()
                || !WardenSpawn.isNatural(event.getSpawnType())
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (WardenSpawn.anotherWardenNear(level, event.getX(), event.getY(), event.getZ(),
                warden)) {
            event.setSpawnCancelled(true);
            CortesCombat.LOGGER.info("[warden] spawn natural bloqueado: ya hay otro Warden a {} "
                    + "bloques o menos", WardenSpawn.EXCLUSION_RADIUS);
        }
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk()) {
            // La vida maxima pudo cambiar entre versiones o por config: se migra sin curar. (o_o)
            if (event.getEntity() instanceof Warden warden) {
                WardenEngine.migrateHealth(warden);
            }
            return;
        }
        if (event.getEntity() instanceof Warden warden && event.getLevel() instanceof ServerLevel level) {
            WardenEngine.onJoin(level, warden);
        }
    }

    /** El Warden sale del nivel (chunk descargado, dimension): su barra no puede quedarse. (o_o) */
    @SubscribeEvent
    public static void onLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Warden warden) {
            WardenBossBar.hide(warden);
        }
    }

    /** Un jugador empieza a ver un infestado o un Warden: el tinte y la musica (ver 1.21.1). (o_o) */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (WardenStore.infested(event.getTarget())) {
                CombatPackets.sendToPlayer(player, new WardenInfestPayload(event.getTarget().getId()));
            }
            if (event.getTarget() instanceof Warden warden) {
                boolean boss = WardenStore.phase(warden).boss();
                int music = boss
                        ? com.cortes.combat.net.WardenMusicPayload.BOSS
                        : com.cortes.combat.net.WardenMusicPayload.CALM;
                CombatPackets.sendToPlayer(player,
                        new com.cortes.combat.net.WardenMusicPayload(warden.getId(), music));
                // El latido, igual que la otra pata: el que llega ya tiene el corazon de ese
                // medidor. (o_o)
                CombatPackets.sendToPlayer(player, new WardenAggroPayload(warden.getId(),
                        boss ? WardenAggroPayload.VANILLA : WardenStore.phase(warden).aggro()));
                if (boss) {
                    WardenBossBar.addPlayer(warden, player);
                }
            }
        }
    }

    /** El servidor se detiene: ninguna barra sobrevive al proceso. (o_o) */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WardenBossBar.clearAll();
        WardenEngine.clearSoundHistory();
        WardenDebug.clear();
        WardenMoveInput.clearAll();
    }

    /** Un jugador se desconecta: se lo saca de todas las barras. (o_o) */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WardenBossBar.removePlayer(player);
            WardenDebug.stop(player);
            WardenMoveInput.clear(player);
        }
    }

    /** Un nivel se descarga: no puede quedar una barra de jefe de ese mundo. (o_o) */
    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (!event.getLevel().isClientSide()) {
            WardenBossBar.clearAll();
        }
    }

    /** Un jugador cambia de dimension: la barra del mundo anterior no lo sigue. (o_o) */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WardenBossBar.removePlayer(player);
        }
    }

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            // El control mental del jugador: su reloj vive en el NBT y lo apaga el servidor. (o_o)
            WardenMind.tick(level, player);
        } else if (event.getEntity() instanceof Warden warden) {
            WardenEngine.tick(level, warden);
            WardenDebug.tick(level, warden);
        } else if (event.getEntity() instanceof Mob mob) {
            WardenEngine.tickInfested(level, mob);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof Warden warden) {
            // **La resistencia a proyectiles va ANTES del aviso de dano.** En 1.20.1
            // `LivingHurtEvent` es el punto donde el numero todavia se puede cambiar; el arcabuz
            // pega con `playerAttack` y no entra (ver `wardenProjectileResistance`). (o_o)
            float resistance = ServerConfig.WARDEN_PROJECTILE_RESISTANCE.get().floatValue();
            if (resistance > 0.0F
                    && event.getSource().getDirectEntity()
                    instanceof net.minecraft.world.entity.projectile.Projectile) {
                event.setAmount(event.getAmount() * (1.0F - Math.min(1.0F, resistance)));
            }
            WardenEngine.onWardenDamaged(level, warden, event.getAmount(), event.getSource());
        } else if (WardenStore.infested(event.getEntity())) {
            WardenEngine.onInfestedDamaged(level, event.getEntity(), event.getAmount());
        }
        // **Una caida fuerte del jugador es un sonido pesado para el Warden.** (o_o)
        if (event.getEntity() instanceof Player player && !event.isCanceled()
                && event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            WardenEngine.onHardFall(level, player, event.getAmount());
        }
        // Recibir dano saca al jugador del control mental: el ruido pierde contra el golpe. (o_o)
        if (!event.isCanceled()) {
            WardenMind.releaseIfControlled(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        // Un jugador que muere deja de estar controlado: el paseo no sobrevive al cadaver. (o_o)
        WardenMind.releaseIfControlled(event.getEntity());
        if (event.getEntity() instanceof Warden warden) {
            WardenBossBar.hide(warden);
        }
        if (event.getEntity().level() instanceof ServerLevel level) {
            WardenEngine.onDeath(level, event.getEntity());
        }
    }

    /** La explosion de un infestado: ver {@link WardenEngine#onExplosion}. (o_o) */
    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            // **Toda explosion es un sonido enorme**, aunque no sea de un infestado. (o_o)
            WardenEngine.onExplosionNoise(level, event.getExplosion().getDirectSourceEntity(),
                    event.getAffectedBlocks(), event.getAffectedEntities());
            WardenEngine.onExplosion(level, event.getExplosion().getDirectSourceEntity(),
                    event.getAffectedBlocks(), event.getAffectedEntities());
        }
    }
}
