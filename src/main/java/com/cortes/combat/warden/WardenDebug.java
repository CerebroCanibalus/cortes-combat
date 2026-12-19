package com.cortes.combat.warden;

import com.cortes.combat.boss.BossTargetStore;
import com.cortes.combat.boss.ThreatEntry;
import com.cortes.combat.boss.ThreatTable;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.net.WardenDebugPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.pathfinder.Path;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * El debug visual del Warden: <b>foto fija con `/cc warden` y seguimiento en vivo</b>. (o_o)
 *
 * <p><b>El servidor manda datos; el cliente dibuja lineas.</b> La version anterior mandaba
 * particulas (una por nodo de ruta, por entrada de tabla y por marca de la barra), decenas de
 * paquetes por tick que se veian como una nube y costaban caro. Ahora cada 5 ticks se manda un
 * solo {@link WardenDebugPayload} por jugador mirando, y {@code WardenDebugRenderer} dibuja en el
 * cliente: la ruta de pathfinding, el destino de caminata, el objetivo, la tabla de amenaza, los
 * illagers y una barra de dos filas con el aggro de jugador y de mob. (^_^)</p>
 *
 * <p>Ademas se conserva barra de accion (texto compacto cada 0.25 s) y {@code GLOWING} renovado
 * cada segundo sobre el objetivo y la tabla, para verlos tras paredes. El chat del comando imprime
 * la foto completa. Todo se manda solo a los que activaron el modo y estan a 96 bloques o menos.
 * (o_o)</p>
 */
public final class WardenDebug {

    private static final int GLOW_TICKS = 100;

    /** Radio en que el debug en vivo manda datos. (o_o) */
    private static final double WATCH_RADIUS = 96.0D;

    /** Jugadores con `/cc warden` activo. Solo lo toca el hilo del servidor. (o_o) */
    private static final Set<UUID> WATCHING = new HashSet<>();

    private WardenDebug() {
    }

    /** Si ese jugador tiene el seguimiento vivo puesto. (o_o) */
    public static boolean isWatching(ServerPlayer player) {
        return WATCHING.contains(player.getUUID());
    }

    /** Alterna el seguimiento vivo de ese jugador. Devuelve el estado nuevo. (o_o) */
    public static boolean toggle(ServerPlayer player) {
        if (!WATCHING.add(player.getUUID())) {
            WATCHING.remove(player.getUUID());
            return false;
        }
        return true;
    }

    /** Ese jugador se desconecto: su UUID no se queda en el set para siempre. (o_o) */
    public static void stop(ServerPlayer player) {
        WATCHING.remove(player.getUUID());
    }

    /** El servidor se apago: no queda ningun jugador mirando. (o_o) */
    public static void clear() {
        WATCHING.clear();
    }

    /** El seguimiento vivo: barra de accion, foto al cliente y marcas de luz. (o_o) */
    public static void tick(ServerLevel level, Warden warden) {
        if (WATCHING.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        if (now % 5L != 0L) {
            return;
        }
        List<ServerPlayer> watchers = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (WATCHING.contains(player.getUUID())
                    && player.distanceToSqr(warden) <= WATCH_RADIUS * WATCH_RADIUS) {
                watchers.add(player);
            }
        }
        if (watchers.isEmpty()) {
            return;
        }
        String live = liveLine(level, warden);
        WardenDebugPayload payload = snapshot(level, warden);
        for (ServerPlayer player : watchers) {
            player.connection.send(new ClientboundSetActionBarTextPacket(Component.literal(live)));
            CombatPackets.sendToPlayer(player, payload);
        }
        if (now % 20L == 0L) {
            glowWorld(level, warden);
        }
    }

    /** Las lineas largas que el comando manda al chat al encenderlo. (o_o) */
    public static List<String> lines(ServerLevel level, Warden warden) {
        WardenPhase phase = WardenStore.phase(warden);
        List<String> out = new ArrayList<>();
        out.add("Warden #" + warden.getId() + " vida=" + fmt(warden.getHealth()) + "/"
                + fmt(warden.getMaxHealth()) + " fase=" + phase.stage()
                + " aggro=" + phase.aggro() + " mobAggro=" + phase.mobAggro()
                + " tipo=" + phase.aggroKind()
                + " calmaJ=" + phase.playerCalm() + " calmaM=" + phase.mobCalm()
                + " evade=" + phase.evade());
        out.add("cerebro=" + activity(warden) + " ataque=" + phase.attack()
                + " t=" + phase.attackTicks() + " fatiga=" + phase.fatigue()
                + " expuesto=" + phase.exposedTicks() + " excavando=" + phase.digging()
                + " quietoHasta=" + (WardenStore.holdUntil(warden) - level.getGameTime()));
        LivingEntity target = warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .orElse(null);
        out.add("objetivoBrain=" + describe(level, warden, target));
        out.add("ruta=" + pathLine(warden) + " caminata=" + walkLine(warden));
        ThreatTable table = BossTargetStore.read(warden);
        out.add("tabla=" + table.size() + " lock=" + lockLine(level, warden));
        for (ThreatEntry entry : table.top(8)) {
            out.add("  amenaza " + entry.kind() + " " + describe(level, warden,
                    level.getEntity(entry.id()))
                    + " threat=" + entry.threat()
                    + " dist=" + fmt(entry.distance())
                    + " visto=" + (level.getGameTime() - entry.lastSeen())
                    + " golpe=" + (level.getGameTime() - entry.lastDamage())
                    + " visible=" + entry.visible());
        }
        double radius = Math.max(WardenIllagers.SQUAD_RADIUS, ServerConfig.wardenTuning().fleeRadius());
        List<AbstractIllager> group = level.getEntitiesOfClass(AbstractIllager.class,
                warden.getBoundingBox().inflate(radius),
                illager -> illager.isAlive() && !WardenStore.infested(illager));
        float sum = 0.0F;
        float lowest = 1.0F;
        boolean evoker = false;
        for (AbstractIllager illager : group) {
            float max = illager.getMaxHealth();
            if (max > 0.0F) {
                float fraction = illager.getHealth() / max;
                sum += fraction;
                lowest = Math.min(lowest, fraction);
            }
            if (illager instanceof Evoker) {
                evoker = true;
            }
        }
        float average = group.isEmpty() ? 0.0F : sum / group.size();
        boolean fights = IllagerSquad.fights(group.size(), average);
        out.add("illagers=" + group.size() + " vidaMedia=" + fmt(average * 100.0F) + "% min="
                + fmt(lowest * 100.0F) + "% -> "
                + (fights ? "PELEA" : "HUYE") + " evoker=" + evoker
                + " infectables=" + (fights || evoker ? "NO" : "SI"));
        for (AbstractIllager illager : group) {
            out.add("  " + illager.getType().toShortString() + " #" + illager.getId()
                    + " vida=" + fmt(illager.getHealth()) + "/" + fmt(illager.getMaxHealth())
                    + " target=" + describe(level, warden, illager.getTarget())
                    + " aura=" + WardenIllagers.protectedByEvoker(level, illager));
        }
        for (AbstractIllager infested : level.getEntitiesOfClass(AbstractIllager.class,
                warden.getBoundingBox().inflate(radius),
                illager -> illager.isAlive() && WardenStore.infested(illager))) {
            out.add("  INFESTADO " + infested.getType().toShortString() + " #" + infested.getId()
                    + " vida=" + fmt(infested.getHealth()));
        }
        return out;
    }

    /** La linea compacta de la barra de accion, cada 5 ticks. (o_o) */
    private static String liveLine(ServerLevel level, Warden warden) {
        WardenPhase phase = WardenStore.phase(warden);
        LivingEntity target = warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .orElse(null);
        double radius = Math.max(WardenIllagers.SQUAD_RADIUS, ServerConfig.wardenTuning().fleeRadius());
        List<AbstractIllager> group = level.getEntitiesOfClass(AbstractIllager.class,
                warden.getBoundingBox().inflate(radius),
                illager -> illager.isAlive() && !WardenStore.infested(illager));
        float sum = 0.0F;
        boolean evoker = false;
        for (AbstractIllager illager : group) {
            float max = illager.getMaxHealth();
            if (max > 0.0F) {
                sum += illager.getHealth() / max;
            }
            if (illager instanceof Evoker) {
                evoker = true;
            }
        }
        float average = group.isEmpty() ? 0.0F : sum / group.size();
        boolean fights = IllagerSquad.fights(group.size(), average);
        return "W " + phase.stage() + " | J" + phase.aggro() + " M" + phase.mobAggro()
                + " | " + activity(warden)
                + " | obj " + shortName(target) + (target == null ? ""
                        : " " + fmt(warden.distanceTo(target)) + "b")
                + " | ruta " + pathLine(warden)
                + " | atk " + phase.attack() + " " + phase.attackTicks()
                + " | ill " + group.size() + (fights ? " PELEA" : evoker ? " AURA" : " HUYE");
    }

    /** La foto instantanea (el pulso de luz al encender). (o_o) */
    public static void visualize(ServerLevel level, Warden warden) {
        glowWorld(level, warden);
    }

    /** Enciende el brillo del jefe, su objetivo y la tabla de amenaza. (o_o) */
    private static void glowWorld(ServerLevel level, Warden warden) {
        glow(warden, GLOW_TICKS);
        LivingEntity target = warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .orElse(null);
        if (target != null && target.isAlive()) {
            glow(target, GLOW_TICKS);
        }
        for (ThreatEntry entry : BossTargetStore.read(warden).top(WardenDebugPayload.MAX_THREATS)) {
            Entity entity = level.getEntity(entry.id());
            if (entity instanceof LivingEntity living && living.isAlive() && living != target) {
                glow(living, GLOW_TICKS);
            }
        }
    }

    /** Arma el paquete con la foto actual: ruta, objetivo, lock, tabla y aggro. (o_o) */
    private static WardenDebugPayload snapshot(ServerLevel level, Warden warden) {
        WardenPhase phase = WardenStore.phase(warden);
        LivingEntity target = warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .orElse(null);
        int targetId = target != null ? target.getId() : WardenDebugPayload.NO_ENTITY;
        UUID locked = BossTargetStore.lockTarget(warden);
        Entity lockEntity = locked == null ? null : level.getEntity(locked);
        int lockId = lockEntity != null ? lockEntity.getId() : WardenDebugPayload.NO_ENTITY;
        long walk = warden.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                .map(WalkTarget::getTarget)
                .map(tracker -> tracker.currentBlockPosition().asLong())
                .orElse(WardenDebugPayload.NO_WALK);
        long[] nodes = pathNodes(warden);
        List<ThreatEntry> top = BossTargetStore.read(warden).top(WardenDebugPayload.MAX_THREATS);
        int[] ids = new int[top.size()];
        int[] amounts = new int[top.size()];
        for (int i = 0; i < top.size(); i++) {
            Entity entity = level.getEntity(top.get(i).id());
            // **-2 = "no esta en el cliente": getEntity(-2) devuelve null y se saltea.** (o_o)
            ids[i] = entity != null ? entity.getId() : -2;
            amounts[i] = top.get(i).threat();
        }
        return new WardenDebugPayload(warden.getId(), targetId, lockId, phase.aggro(),
                phase.mobAggro(), phase.hiding() ? 0 : 1, phase.attack().ordinal(), walk,
                nodes, ids, amounts);
    }

    /** Los nodos de ruta desde el siguiente, empaquetados y acotados. (o_o) */
    private static long[] pathNodes(Warden warden) {
        Path path = warden.getNavigation().getPath();
        if (path == null || path.isDone() || path.getNodeCount() <= 0) {
            return new long[0];
        }
        int from = Math.max(0, path.getNextNodeIndex());
        int to = Math.min(path.getNodeCount(), from + WardenDebugPayload.MAX_PATH);
        long[] out = new long[Math.max(0, to - from)];
        for (int i = from; i < to; i++) {
            out[i - from] = path.getNodePos(i).asLong();
        }
        return out;
    }

    private static String pathLine(Warden warden) {
        Path path = warden.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return "sin ruta";
        }
        BlockPos end = path.getTarget();
        return path.getNextNodeIndex() + "/" + path.getNodeCount()
                + " -> " + end.getX() + "," + end.getY() + "," + end.getZ();
    }

    private static String walkLine(Warden warden) {
        return warden.getBrain().getMemory(MemoryModuleType.WALK_TARGET)
                .map(walk -> {
                    BlockPos at = walk.getTarget().currentBlockPosition();
                    return at.getX() + "," + at.getY() + "," + at.getZ()
                            + " v=" + fmt(walk.getSpeedModifier());
                })
                .orElse("ninguna");
    }

    private static String activity(Warden warden) {
        return warden.getBrain().getActiveNonCoreActivity()
                .map(Object::toString)
                .orElse("?");
    }

    private static String lockLine(ServerLevel level, Warden warden) {
        var locked = BossTargetStore.lockTarget(warden);
        if (locked == null) {
            return "ninguno";
        }
        long left = BossTargetStore.lockUntil(warden) - level.getGameTime();
        return describe(level, warden, level.getEntity(locked)) + " quedan=" + left;
    }

    private static String describe(ServerLevel level, Warden warden, Entity entity) {
        if (entity == null) {
            return "ninguno";
        }
        String kind = entity.getType().toShortString();
        if (entity instanceof Mob mob && mob.getTarget() != null) {
            kind += ">";
        }
        return kind + "#" + entity.getId() + "(" + fmt(warden.distanceTo(entity)) + "b)";
    }

    private static String shortName(Entity entity) {
        return entity == null ? "ninguno" : entity.getType().toShortString() + "#" + entity.getId();
    }

    private static void glow(LivingEntity entity, int ticks) {
        entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
    }

    private static String fmt(float value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    private static String fmt(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }
}
