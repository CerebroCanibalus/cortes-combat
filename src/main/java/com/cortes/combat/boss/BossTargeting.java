package com.cortes.combat.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;

import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * El puente del target compartido: <b>escanea, atribuye, elige y lockea</b>. (o_o)
 *
 * <p><b>Es el dueno unico de {@code ATTACK_TARGET}.</b> Los jefes dejan de preguntar "quien esta
 * mas cerca": la tabla dice quien se gano la pelea. Un jugador pesa mas que una mascota, pero una
 * mascota que pega fuerte y seguido le roba el target (su dano + el plus por golpe), y una mascota
 * sin dueno o un mob solo entran si atacan. (o_o)</p>
 *
 * <p><b>La eleccion no es cada tick.</b> Se elige en los muestreos (1 s) y se respeta un lock de
 * duracion variable; entre muestreo y muestreo el brain sigue el {@code ATTACK_TARGET} que ya
 * tiene. Eso corta el parpadeo y el re-patheo por tick. (o_o)</p>
 */
public final class BossTargeting {

    /** El resto de la tabla aporta esta fraccion al medidor de la fase. (o_o) */
    public static final double REST_SHARE = 0.25D;

    private static final int TOP_CANDIDATES = 8;

    private BossTargeting() {
    }

    /**
     * Un muestreo: <b>sangra, escanea, suma ruido, poda y guarda</b>. Devuelve el agregado de la
     * tabla para el medidor de la fase. (o_o)
     *
     * @param noisy los jugadores que hicieron ruido en este muestreo
     * @param decay si toca sangrar (la gracia del jugador ya se agoto)
     * @param ignore lo que el jefe no debe considerar (aliados, infestados, otros wardens)
     */
    public static double update(ServerLevel level, Mob boss, BossTuning tuning,
                                List<Player> noisy, boolean decay, long now,
                                Predicate<LivingEntity> ignore) {
        ThreatTable table = BossTargetStore.read(boss);
        if (decay) {
            table.decay(tuning.decayPerScan());
        }
        Predicate<LivingEntity> skip = ignore == null ? entity -> false : ignore;
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class,
                boss.getBoundingBox().inflate(tuning.radius()),
                entity -> candidate(boss, entity, skip))) {
            UUID owner = ownerOf(entity);
            ThreatKind kind = entity instanceof Player
                    ? ThreatKind.PLAYER
                    : owner != null ? ThreatKind.PET : ThreatKind.MOB;
            table.observe(entity.getUUID(), kind, owner, boss.distanceTo(entity),
                    boss.hasLineOfSight(entity), now);
        }
        for (Player player : noisy) {
            table.gain(player.getUUID(), ThreatKind.PLAYER, null, tuning.noiseThreat(), now);
        }
        table.prune(1, tuning.expiryTicks(), now);
        BossTargetStore.write(boss, table);
        // **Solo jugadores y mascotas llenan el medidor de la fase**: un mob que le pega al jefe no
        // abre la pelea. (o_o)
        return table.playersAggregate(REST_SHARE);
    }

    /**
     * Un sonido del jugador que el jefe oye: <b>sube su amenaza en la tabla en el acto</b>. (o_o)
     *
     * <p>No espera al muestreo de un segundo: el ruido entra con su bono de racha y el proximo
     * {@code choose} ya lo ve. (o_o)</p>
     */
    public static void gainPlayerThreat(Mob boss, Player player, int threat, long now) {
        if (threat <= 0) {
            return;
        }
        ThreatTable table = BossTargetStore.read(boss);
        table.gain(player.getUUID(), ThreatKind.PLAYER, null, threat, now);
        BossTargetStore.write(boss, table);
    }

    /**
     * El objetivo elegido, respetando el lock: <b>el actual sigue salvo que el retador lo supere</b>.
     * (o_o)
     *
     * <p>Si el target actual muere, se va o queda fuera de rango, se suelta el lock en el acto. Al
     * vencer el lock se reevalua y el retador necesita el margen; si no lo logra, el actual se
     * re-lockea con una duracion nueva. (o_o)</p>
     */
    public static LivingEntity choose(ServerLevel level, Mob boss, BossTuning tuning, long now) {
        UUID locked = BossTargetStore.lockTarget(boss);
        long until = BossTargetStore.lockUntil(boss);
        LivingEntity current = locked == null ? null : living(level, locked);
        boolean valid = current != null && current.isAlive() && attackable(current)
                && boss.distanceTo(current) <= tuning.maxTargetRange();
        if (valid && TargetLock.locked(new TargetLock.Lock(locked, until), now)) {
            return current;
        }

        ThreatTable table = BossTargetStore.read(boss);
        ThreatEntry best = null;
        double bestScore = -Double.MAX_VALUE;
        for (ThreatEntry entry : table.top(TOP_CANDIDATES)) {
            LivingEntity entity = living(level, entry.id());
            if (entity == null || !entity.isAlive() || !attackable(entity)
                    || boss.distanceTo(entity) > tuning.maxTargetRange()) {
                continue;
            }
            double score = TargetScore.score(entry, now, tuning.radius(), tuning.weights())
                    + TargetScore.jitter(seed(boss), entry.id(),
                            now / Math.max(1, tuning.jitterWindowTicks()), tuning.jitterPoints());
            if (score > bestScore) {
                bestScore = score;
                best = entry;
            }
        }
        if (best == null) {
            BossTargetStore.clearLock(boss);
            return null;
        }

        if (valid) {
            ThreatEntry currentEntry = table.get(locked);
            double currentScore = currentEntry == null
                    ? -Double.MAX_VALUE
                    : TargetScore.score(currentEntry, now, tuning.radius(), tuning.weights())
                    + TargetScore.jitter(seed(boss), locked,
                            now / Math.max(1, tuning.jitterWindowTicks()), tuning.jitterPoints());
            if (!TargetScore.shouldSwitch(currentScore, bestScore, tuning.switchMargin(),
                    tuning.switchFloor())) {
                BossTargetStore.setLock(boss, locked, now + lockTicks(boss, tuning));
                return current;
            }
        }
        BossTargetStore.setLock(boss, best.id(), now + lockTicks(boss, tuning));
        return living(level, best.id());
    }

    /**
     * El jugador que manda, para la excavacion, la horda y el control: <b>el de mas amenaza</b>, o
     * el dueno de la mascota que manda. (o_o)
     */
    public static Player topPlayer(ServerLevel level, Mob boss, BossTuning tuning) {
        for (ThreatEntry entry : BossTargetStore.read(boss).top(12)) {
            LivingEntity entity = living(level, entry.id());
            if (entity instanceof Player player && player.isAlive() && attackable(player)) {
                return player;
            }
            if (entry.owner() != null) {
                Player owner = level.getPlayerByUUID(entry.owner());
                if (owner != null && owner.isAlive() && attackable(owner)) {
                    return owner;
                }
            }
        }
        return null;
    }

    /**
     * Un golpe al jefe: <b>atribuye el dano</b>. (o_o)
     *
     * <p>Si pega un jugador, la amenaza va a el. Si pega una mascota, la mascota se lleva el dano
     * mas el plus por golpe y el dueno una parte: el que muerde seguido puede robar el target, pero
     * el dueno no desaparece de la pelea. Un proyectil se atribuye a su tirador. (o_o)</p>
     */
    public static void onDamaged(Mob boss, DamageSource source, float amount, BossTuning tuning,
                                 long now) {
        if (amount <= 0.0F) {
            return;
        }
        LivingEntity attacker = attacker(source);
        if (attacker == null) {
            return;
        }
        int threat = Math.max(1, Math.round(amount * tuning.damageThreat()));
        ThreatTable table = BossTargetStore.read(boss);
        UUID owner = ownerOf(attacker);
        if (owner != null) {
            table.damage(attacker.getUUID(), ThreatKind.PET, owner, threat + tuning.petHitThreat(),
                    now);
            int share = Math.round(threat * (float) tuning.petOwnerShare());
            if (share > 0) {
                table.gain(owner, ThreatKind.PLAYER, null, share, now);
            }
        } else {
            ThreatKind kind = attacker instanceof Player ? ThreatKind.PLAYER : ThreatKind.MOB;
            table.damage(attacker.getUUID(), kind, null, threat, now);
        }
        BossTargetStore.write(boss, table);
    }

    /** Sube una entrada a un piso: <b>el golpe del jugador abre la pelea y no se cae al muestrear</b>. (o_o) */
    public static void forceThreat(Mob boss, UUID id, int minimum, long now) {
        ThreatTable table = BossTargetStore.read(boss);
        ThreatEntry entry = table.get(id);
        int current = entry == null ? 0 : entry.threat();
        if (current < minimum) {
            table.gain(id, ThreatKind.PLAYER, null, minimum - current, now);
            BossTargetStore.write(boss, table);
        }
    }

    /** Se soltaron los jugadores y sus mascotas (evasion o fin de pelea). (o_o) */
    public static void clearPlayers(Mob boss) {
        ThreatTable table = BossTargetStore.read(boss);
        for (ThreatEntry entry : table.entries()) {
            if (entry.kind() == ThreatKind.PLAYER || entry.kind() == ThreatKind.PET) {
                table.remove(entry.id());
            }
        }
        BossTargetStore.write(boss, table);
    }

    /** Se cerro la pelea: tabla y lock a cero. (o_o) */
    public static void clear(Mob boss) {
        BossTargetStore.clear(boss);
    }

    private static long lockTicks(Mob boss, BossTuning tuning) {
        return TargetLock.ticks(tuning.lockMinTicks(), tuning.lockMaxTicks(),
                boss.getRandom().nextDouble());
    }

    private static long seed(Mob boss) {
        return boss.getUUID().getMostSignificantBits() ^ boss.getUUID().getLeastSignificantBits();
    }

    private static boolean candidate(Mob boss, LivingEntity entity, Predicate<LivingEntity> ignore) {
        if (entity == boss || !entity.isAlive() || !attackable(entity) || ignore.test(entity)) {
            return false;
        }
        if (entity instanceof Player) {
            return true;
        }
        if (entity instanceof OwnableEntity ownable && ownable.getOwner() instanceof Player) {
            return true;
        }
        // **Mobs hostiles y neutrales** (golems de hierro incluidos): en la pelea el jefe ataca
        // tanto mobs como jugadores, y el que le pega entra a la tabla por `onDamaged`. (o_o)
        return entity instanceof Mob mob
                && (mob instanceof Enemy || mob instanceof net.minecraft.world.entity.NeutralMob);
    }

    private static boolean attackable(Entity entity) {
        return !(entity instanceof Player player)
                || (!player.isCreative() && !player.isSpectator());
    }

    private static UUID ownerOf(Entity entity) {
        return entity instanceof OwnableEntity ownable
                && ownable.getOwner() instanceof Player player ? player.getUUID() : null;
    }

    private static LivingEntity attacker(DamageSource source) {
        if (source.getEntity() instanceof LivingEntity living) {
            return living;
        }
        if (source.getDirectEntity() instanceof Projectile projectile
                && projectile.getOwner() instanceof LivingEntity owner) {
            return owner;
        }
        return null;
    }

    private static LivingEntity living(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity instanceof LivingEntity living ? living : null;
    }
}
