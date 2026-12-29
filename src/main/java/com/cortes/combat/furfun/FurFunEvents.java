package com.cortes.combat.furfun;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.registry.ModDamageTypes;
import com.cortes.combat.registry.ModEntities;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.List;

/**
 * El puente de eventos de la version de broma: reemplazo de mobs, amor por daño, hambre apagada,
 * vendedor, furros ambientales y el contador del Fin. (o_o)
 */
@EventBusSubscriber(modid = CortesCombat.MODID, bus = EventBusSubscriber.Bus.GAME)
public final class FurFunEvents {

    private FurFunEvents() {
    }

    /** Atributos de las tres criaturas; se llama desde el bus de mods. (o_o) */
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.FURRO.get(), Furro.createAttributes().build());
        event.put(ModEntities.HELLUVA_BUNNY.get(), HelluvaBunny.createAttributes().build());
        event.put(ModEntities.ANTONIETA.get(), Antonieta.createAttributes().build());
        event.put(ModEntities.NAPOLEOCO.get(), Napoleoco.createAttributes().build());
        event.put(ModEntities.VENDOR_IA.get(), VendorNpc.createAttributes().build());
    }

    /**
     * Todos los mobs se vuelven furros al entrar al mundo: se cancela el mob y se suelta un furro
     * en su lugar. Cubre spawns nuevos y mobs viejos cargados del disco. (o_o)
     */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!(event.getEntity() instanceof Mob mob) || isOurs(mob)) {
            return;
        }
        double x = mob.getX();
        double y = mob.getY();
        double z = mob.getZ();
        float yRot = mob.getYRot();
        event.setCanceled(true);
        FurFunServer.spawnFurro(level, x, y, z, yRot);
    }

    private static boolean isOurs(Mob mob) {
        return FurFunServer.isModMob(mob);
    }

    /**
     * Todo golpe que sobrevive a la guardia/escudo y a la armadura se convierte en amor. (o_o)
     *
     * <p><b>Aca y no en {@code LivingIncomingDamageEvent}.</b> Ese evento se dispara al principio
     * de {@code hurt()}, antes del bloqueo (que responde a {@code LivingShieldBlockEvent}) y antes
     * de la armadura: cancelarlo ahi hacia que el escudo y la guardia no pudieran cubrir nada y
     * que la armadura no redujera el amor. {@code LivingDamageEvent.Pre} llega despues de las
     * dos reducciones, asi que lo que se convierte en corazones ya es lo que de verdad doleria.
     * La propia explosion de amor si pasa, para poder morir. (o_o)</p>
     */
    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        // Con los creditos en pantalla el jugador no puede morir: se cancela todo dano. (o_o)
        if (FurFunServer.inCredits(player)) {
            event.setNewDamage(0.0F);
            return;
        }
        if (event.getSource().is(ModDamageTypes.LOVE_EXPLOSION)) {
            return;
        }
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        float amount = event.getNewDamage();
        if (amount <= 0.0F) {
            return;
        }
        event.setNewDamage(0.0F);
        if (player instanceof ServerPlayer serverPlayer) {
            FurFunServer.addLove(serverPlayer, LoveRules.loveFromDamage(amount));
        }
    }

    /** Matar un mob baja un corazon de amor. (o_o) */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || event.getEntity() instanceof Player) {
            return;
        }
        Entity killer = event.getSource().getEntity();
        if (event.getEntity() instanceof Mob && killer instanceof ServerPlayer player) {
            FurFunServer.onKill(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FurFunServer.onJoin(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            FurFunServer.onRespawn(player);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FurFunServer.clearServerState();
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerLevel level : server.getAllLevels()) {
            FurFunServer.tickVendor(level);
            FurFunServer.tickEpicDeaths(level);
            List<ServerPlayer> players = level.players();
            for (ServerPlayer player : players) {
                FurFunServer.tickBossClock(player, level);
                keepFed(player);
                // **El amor se vacia un corazon cada 10 s**. (o_o)
                if (player.tickCount > 0
                        && player.tickCount % FurFunRules.LOVE_DRAIN_INTERVAL_TICKS == 0) {
                    FurFunServer.drainLove(player, 1);
                }
                if (FurFunServer.inCredits(player)) {
                    continue;
                }
                if (player.tickCount > 0 && player.tickCount % 20 == 0) {
                    convertOldMobs(level, player);
                }
                if (player.tickCount > 0
                        && player.tickCount % FurFunRules.FURRO_SPAWN_INTERVAL_TICKS == 0) {
                    spawnAmbientFurro(level, player);
                }
            }
        }
    }

    /** La barra de hambre no existe en esta version: el estomago queda siempre lleno. (o_o) */
    private static void keepFed(ServerPlayer player) {
        var food = player.getFoodData();
        food.setFoodLevel(20);
        food.setSaturation(5.0F);
        food.setExhaustion(0.0F);
    }

    /** Mobs viejos que ya estaban en el mundo (chunk cargado antes de instalar el mod). (o_o) */
    private static void convertOldMobs(ServerLevel level, ServerPlayer player) {
        List<Mob> olds = level.getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(FurFunRules.CONVERT_RADIUS),
                mob -> !isOurs(mob) && mob.isAlive());
        for (Mob mob : olds) {
            Vec3 pos = mob.position();
            float yRot = mob.getYRot();
            mob.discard();
            FurFunServer.spawnFurro(level, pos.x, pos.y, pos.z, yRot);
        }
    }

    /** Sulte furros de vez en cuando aunque el jugador este en un lugar tranquilo. (o_o) */
    private static void spawnAmbientFurro(ServerLevel level, ServerPlayer player) {
        if (player.isSpectator()) {
            return;
        }
        int nearby = level.getEntitiesOfClass(Furro.class,
                player.getBoundingBox().inflate(32.0D)).size();
        if (nearby >= FurFunRules.FURRO_MAX_NEARBY) {
            return;
        }
        Vec3 spot = FurFunServer.findFloorNear(level, player.getX(), player.getY(), player.getZ(),
                FurFunRules.FURRO_MIN_DISTANCE, FurFunRules.FURRO_MAX_DISTANCE);
        if (spot == null) {
            spot = FurFunServer.findSpawnSpot(level, player,
                    FurFunRules.FURRO_MIN_DISTANCE, FurFunRules.FURRO_MAX_DISTANCE);
        }
        if (spot == null) {
            return;
        }
        int napoleocos = level.getEntitiesOfClass(Napoleoco.class,
                player.getBoundingBox().inflate(32.0D)).size();
        if (napoleocos < FurFunRules.NAPOLEOCO_MAX_NEARBY
                && level.random.nextFloat() < FurFunRules.NAPOLEOCO_SPAWN_CHANCE) {
            FurFunServer.spawnNapoleoco(level, spot.x, spot.y, spot.z,
                    level.random.nextFloat() * 360.0F);
            return;
        }
        int antonietas = level.getEntitiesOfClass(Antonieta.class,
                player.getBoundingBox().inflate(32.0D)).size();
        if (antonietas < FurFunRules.ANTONIETA_MAX_NEARBY
                && level.random.nextFloat() < FurFunRules.ANTONIETA_SPAWN_CHANCE) {
            FurFunServer.spawnAntonieta(level, spot.x, spot.y, spot.z,
                    level.random.nextFloat() * 360.0F);
            return;
        }
        FurFunServer.spawnFurro(level, spot.x, spot.y, spot.z,
                level.random.nextFloat() * 360.0F);
    }
}
