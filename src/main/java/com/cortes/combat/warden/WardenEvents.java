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
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * El puente de 1.21.1: traduce los eventos de NeoForge a {@link WardenEngine}. (o_o)
 *
 * <p><b>Este archivo y su gemelo de 1.20.1 son lo UNICO version-especifico del rework.</b> El
 * motor, el horde y el store son shared; aca solo se conecta {@code EntityTickEvent} (que en la pata
 * vieja es {@code LivingEvent.LivingTickEvent}) y {@code LivingDamageEvent.Post} (que alla es
 * {@code LivingHurtEvent}). La logica no se duplica: se llama. (^_^)</p>
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class WardenEvents {

    private WardenEvents() {
    }

    /**
     * Un segundo Warden <b>natural</b> no aparece si ya hay uno a 100 bloques. (o_o)
     *
     * <p>Solo se cancelan los spawns naturales ({@code TRIGGERED} del shrieker y {@code NATURAL});
     * {@code /summon}, el huevo y un spawner pasan. Se usa {@code setSpawnCancelled} y no
     * {@code cancel()}: cancelar solo saltea {@code finalizeSpawn} y la entidad igual entra al
     * mundo; {@code setSpawnCancelled} es la puerta que la descarta. (o_o)</p>
     */
    @SubscribeEvent
    public static void onFinalizeSpawn(
            net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent event) {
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
            // **La vida maxima pudo cambiar entre versiones o por config.** Se migra conservando la
            // fraccion; el estado (fase, aggro, ataque) no se toca. (o_o)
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

    /**
     * Un jugador empieza a ver una criatura: si es un infestado, se le manda el id para el tinte.
     * (o_o)
     *
     * <p><b>Sin esto, el tinte solo lo veria el que estaba mirando el momento de la conversion.</b>
     * El que entra al mundo, el que vuelve de un chunk lejano y el que reconecta no recibieron el
     * aviso, y verian un zombi normal al lado del Warden. El evento cubre los tres casos. (o_o)</p>
     */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (WardenStore.infested(event.getTarget())) {
                CombatPackets.sendToPlayer(player, new WardenInfestPayload(event.getTarget().getId()));
            }
            // La musica: un Warden que el jugador empieza a ver manda su estado (calma o jefe). (o_o)
            if (event.getTarget() instanceof Warden warden) {
                boolean boss = WardenStore.phase(warden).boss();
                int music = boss
                        ? com.cortes.combat.net.WardenMusicPayload.BOSS
                        : com.cortes.combat.net.WardenMusicPayload.CALM;
                CombatPackets.sendToPlayer(player,
                        new com.cortes.combat.net.WardenMusicPayload(warden.getId(), music));
                // **Y el latido que le toca.** El que entra con el jefe ya enojado tiene que oir el
                // corazon rapido desde el primer segundo, no esperar al proximo muestreo. En la
                // pelea manda el reloj de vanilla (`VANILLA`). (o_o)
                CombatPackets.sendToPlayer(player, new WardenAggroPayload(warden.getId(),
                        boss ? WardenAggroPayload.VANILLA : WardenStore.phase(warden).aggro()));
                // Y la barra de jefe, si la pelea ya estaba abierta cuando llego. (o_o)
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
    public static void onTick(EntityTickEvent.Post event) {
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

    /**
     * El Warden ignora una fraccion del dano de los PROYECTILES. (o_o)
     *
     * <p><b>La mitad, y el arcabuz afuera.</b> El jefe de un rework de combate no puede morir a
     * flechazos desde una loma: la distancia tiene que costar. La resistencia se aplica a
     * {@code Projectile} -- flechas, pernos, tridente, pociones -- y <em>no</em> al arcabuz, que
     * pega con {@code playerAttack}: no es un proyectil para el juego y es la unica respuesta a
     * distancia que el diseno deja sin castigar. (o_o)</p>
     *
     * <p><b>Se corta ANTES de que el dano exista.</b> {@code LivingIncomingDamageEvent} es el unico
     * punto donde el numero todavia se puede cambiar sin tocar la armadura ni la invulnerabilidad;
     * {@code LivingDamageEvent.Post} ya lo aplico. (o_o)</p>
     */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Warden)) {
            return;
        }
        float resistance = ServerConfig.WARDEN_PROJECTILE_RESISTANCE.get().floatValue();
        if (resistance <= 0.0F || !(event.getSource().getDirectEntity() instanceof Projectile)) {
            return;
        }
        event.setAmount(event.getAmount() * (1.0F - Math.min(1.0F, resistance)));
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getEntity() instanceof Warden warden) {
            WardenEngine.onWardenDamaged(level, warden, event.getNewDamage(), event.getSource());
        } else if (WardenStore.infested(event.getEntity())) {
            WardenEngine.onInfestedDamaged(level, event.getEntity(), event.getNewDamage());
        }
        // **Una caida fuerte del jugador es un sonido pesado para el Warden.** (o_o)
        if (event.getEntity() instanceof Player player
                && event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            WardenEngine.onHardFall(level, player, event.getNewDamage());
        }
        // Recibir dano saca al jugador del control mental: el ruido pierde contra el golpe. (o_o)
        WardenMind.releaseIfControlled(event.getEntity());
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

    /**
     * La explosion de un infestado: ver {@link WardenEngine#onExplosion}. (o_o)
     *
     * <p>El mismo evento existe en las dos patas con el mismo nombre y los mismos metodos; lo unico
     * que cambia es el paquete ({@code net.neoforged.neoforge} contra {@code net.minecraftforge}).
     * Por eso el puente es una linea y la decision vive en el motor. (^_^)</p>
     */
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
