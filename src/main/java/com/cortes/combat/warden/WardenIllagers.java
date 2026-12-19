package com.cortes.combat.warden;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.net.WardenInfestPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Los illagers frente al Warden: <b>el grupo sano pelea y el debil huye</b>, y el evoker cura a
 * los que el jefe ya se comio. (o_o)
 *
 * <p><b>Todo desde el tick del Warden, sin IA nueva.</b> Se reusan las metas de vanilla: setTarget
 * al Warden para el grupo que pelea, y navegacion lejos para el que huye. Los infestados quedan
 * afuera: los illagers no cuentan a los suyos que ya cambiaron de bando, y el evoker los busca
 * aparte para curarlos. (^_^)</p>
 */
public final class WardenIllagers {

    /** Radio del grupo alrededor del Warden: <b>32</b>, para que el grupo no se rompa al perseguir. (o_o) */
    public static final double SQUAD_RADIUS = 32.0D;

    /**
     * El aura de inmunidad del evoker: los illagers a esta distancia no se infectan. (^_^)
     *
     * <p><b>El evoker es el ancla del grupo.</b> Mientras viva, los suyos no se vuelven a convertir
     * aunque sean menos de tres o esten heridos: primero cura a los que ya cayeron y despues los
     * mantiene a salvo. (o_o)</p>
     */
    public static final double EVOKER_AURA_RADIUS = 16.0D;

    /** Distancia a la que corre un illager que huye. (o_o) */
    private static final double FLEE_DISTANCE = 8.0D;

    /** Velocidad de la huida: la misma que la de `scareTheLiving`. (o_o) */
    private static final double FLEE_SPEED = 1.25D;

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    private WardenIllagers() {
    }

    /**
     * Un paso del grupo: <b>pelea, huye o cura</b>. (o_o)
     *
     * <p>El llamador lo corre cada pocos ticks (ver {@code WardenEngine}), no cada tick: la huida
     * es inmediata para el jugador (medio segundo) y no se re-pathean diez mobs sesenta veces por
     * segundo. (o_o)</p>
     */
    public static void tick(ServerLevel level, Warden warden, WardenTuning tuning) {
        double radius = Math.max(SQUAD_RADIUS, tuning.fleeRadius());
        List<AbstractIllager> group = group(level, warden, radius);
        if (group.isEmpty()) {
            return;
        }
        boolean fights = groupFights(group);
        for (AbstractIllager illager : group) {
            if (fights) {
                // **Activamente atacan al Warden.** `setTarget` es la puerta vanilla: la ballesta del
                // pillager y el hacha del vindicator ya saben que hacer con ella. (o_o)
                if (illager.getTarget() != warden) {
                    illager.setTarget(warden);
                }
            } else {
                flee(illager, warden);
            }
        }
        cure(level, group);
    }

    /**
     * Si hay un grupo que pelea: <b>tres o mas y todos con vida</b>. (o_o)
     *
     * <p>Lo pregunta tambien {@code WardenHorde.infectMobs}: al illager que pelea en grupo no se
     * lo come el sculk. (^_^)</p>
     */
    public static boolean groupFights(ServerLevel level, Warden warden, double radius) {
        List<AbstractIllager> group = group(level, warden, Math.max(SQUAD_RADIUS, radius));
        return !group.isEmpty() && groupFights(group);
    }

    /** Si un evoker vivo y no infestado esta cerca del illager: no se puede infectar. (o_o) */
    public static boolean protectedByEvoker(ServerLevel level, net.minecraft.world.entity.LivingEntity illager) {
        return protectedByEvoker(evokersAround(level, illager, EVOKER_AURA_RADIUS), illager);
    }

    /**
     * Los evokers vivos y no infestados alrededor de un punto, <b>en UNA busqueda</b>. (o_o)
     *
     * <p>La llamada convertidora filtra decenas de mobs de una vez: preguntar por el aura en el
     * filtro de cada candidato hacia un barrido de entidades por candidato. Una foto de los evokers
     * del area sirve para todos, porque el aura se mide por distancia despues. (o_o)</p>
     */
    public static List<Evoker> evokersAround(ServerLevel level, net.minecraft.world.entity.Entity center,
                                             double radius) {
        return new ArrayList<>(level.getEntitiesOfClass(Evoker.class,
                center.getBoundingBox().inflate(radius),
                evoker -> evoker.isAlive() && !WardenStore.infested(evoker)));
    }

    /** La version con la lista ya tomada: <b>solo compara distancias</b>. (o_o) */
    public static boolean protectedByEvoker(List<Evoker> evokers,
                                            net.minecraft.world.entity.LivingEntity illager) {
        for (Evoker evoker : evokers) {
            if (evoker.distanceToSqr(illager) <= EVOKER_AURA_RADIUS * EVOKER_AURA_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private static boolean groupFights(List<AbstractIllager> group) {
        float sum = 0.0F;
        for (AbstractIllager illager : group) {
            sum += healthFraction(illager);
        }
        float average = group.isEmpty() ? 0.0F : sum / group.size();
        return IllagerSquad.fights(group.size(), average);
    }

    private static List<AbstractIllager> group(ServerLevel level, Warden warden, double radius) {
        return new ArrayList<>(level.getEntitiesOfClass(AbstractIllager.class,
                warden.getBoundingBox().inflate(radius),
                illager -> illager.isAlive() && !WardenStore.infested(illager)));
    }

    private static float healthFraction(AbstractIllager illager) {
        float max = illager.getMaxHealth();
        return max <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, illager.getHealth() / max));
    }

    /** El grupo debil o mermado huye: destino lejos, target borrado. (o_o) */
    private static void flee(AbstractIllager illager, Warden warden) {
        Vec3 away = illager.position().subtract(warden.position());
        Vec3 flat = new Vec3(away.x, 0.0D, away.z);
        if (flat.lengthSqr() < 0.01D) {
            flat = new Vec3(1.0D, 0.0D, 0.0D);
        }
        Vec3 to = illager.position().add(flat.normalize().scale(FLEE_DISTANCE));
        illager.getNavigation().moveTo(to.x, to.y, to.z, FLEE_SPEED);
        illager.setTarget(null);
    }

    /**
     * La magia del evoker: <b>cura a un illager infestado</b> y lo devuelve a su lado. (o_o)
     *
     * <p>Quita la marca de infestado (el tick del infestado lo suelta y el cliente deja de pintarlo
     * con el id negativo del payload), le devuelve vida y suena la hechicería del evoker. Cada
     * evoker tiene su enfriamiento en el NBT. (^_^)</p>
     */
    private static void cure(ServerLevel level, List<AbstractIllager> group) {
        long now = level.getGameTime();
        for (AbstractIllager illager : group) {
            if (!(illager instanceof Evoker evoker) || !evoker.isAlive()) {
                continue;
            }
            if (now < WardenStore.evokerCureUntil(evoker)) {
                continue;
            }
            AbstractIllager victim = nearestInfested(level, evoker);
            if (victim == null) {
                continue;
            }
            WardenStore.setEvokerCureUntil(evoker,
                    now + IllagerSquad.EVOKER_CURE_COOLDOWN_TICKS);
            WardenStore.clearInfested(victim);
            victim.setTarget(null);
            victim.heal(IllagerSquad.EVOKER_CURE_HEAL);
            // **El id negativo es "deja de pintarlo"**: misma forma del payload, cliente viejo
            // ignora un id que nunca coincide con una entidad. (o_o)
            CombatPackets.sendToPlayersTrackingEntity(victim,
                    new WardenInfestPayload(-victim.getId()));
            level.playSound(null, evoker.blockPosition(), SoundEvents.EVOKER_CAST_SPELL,
                    SoundSource.HOSTILE, 1.2F, 1.0F);
            if (ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.HEART, victim.getX(),
                        victim.getY() + victim.getBbHeight() * 0.7D, victim.getZ(),
                        12, 0.4D, 0.5D, 0.4D, 0.02D);
            }
            LOG.debug("[warden] el evoker {} curo al illager infestado {}", evoker.getId(),
                    victim.getType());
        }
    }

    private static AbstractIllager nearestInfested(ServerLevel level, Evoker evoker) {
        AbstractIllager best = null;
        double bestSqr = Double.MAX_VALUE;
        double range = IllagerSquad.EVOKER_CURE_RANGE;
        for (AbstractIllager candidate : level.getEntitiesOfClass(AbstractIllager.class,
                evoker.getBoundingBox().inflate(range),
                illager -> illager.isAlive() && WardenStore.infested(illager))) {
            double distance = evoker.distanceToSqr(candidate);
            if (distance <= range * range && distance < bestSqr) {
                bestSqr = distance;
                best = candidate;
            }
        }
        return best;
    }
}
