package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.reach.ConeMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Picks what the player is aiming at, by cone instead of by crosshair, and decides whether a
 * block is genuinely in the way of the swing.
 *
 * <p>Targeting exists because vanilla chooses the target on the <b>client</b> with a raycast at
 * the crosshair, and the server only ever receives that choice. Replacing the damage
 * calculation alone is therefore not enough: the cone gets evaluated against whatever
 * happened to be under the crosshair, so aiming a few degrees off silently does nothing. The
 * client has to pick the target with the same cone the server validates with.</p>
 *
 * <p>Target choice is by <b>closest to the aim</b>, not by nearest distance, and the rule lives in
 * {@code ConeTargets.bestAim}. With a long weapon the cone is wide up close, so "nearest" let the
 * body in front eat a swing aimed at the one beside it; the halberd playtest read that as "I aim
 * at the edge of the cone and hit the wrong thing". The server does not re-pick: it validates the
 * id the client chose, so both halves agree by construction.</p>
 */
public final class ConeTargeting {

    /** Inflate the search box by the reach so an entity just past the limit is still tested. */
    private static final double SEARCH_MARGIN = 2.0;

    private ConeTargeting() {
    }

    /** Resolve using whatever is in the player's main hand. */
    public static Optional<Entity> findTargetForHeldItem(LocalPlayer player) {
        return findTarget(player, com.cortes.combat.attack.MaceAir.reachFor(
                WeaponStats.of(player.getMainHandItem()), player));
    }

    public static Optional<Entity> findTarget(LocalPlayer player, ReachProfile reach) {
        List<Entity> reached = allInCone(player, reach);
        // **La mirilla manda y la distancia desempata.** El primer criterio es la silueta: el
        // cuerpo cuya caja pasa mas cerca del rayo de la camara. El segundo, la distancia al
        // jugador, para que dos cuerpos practicamente bajo la mira resuelvan al de adelante --
        // que es el que el jugador espera comerse. El angulo al centro de la caja castigaba a los
        // cuerpos altos y anchos, y en una horda eso hacia que el de al lado ganara. (o_o)
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        return Optional.ofNullable(com.cortes.combat.reach.ConeTargets.bestAim(reached,
                candidate -> angleFrom(eye, candidate.getBoundingBox(), look),
                candidate -> candidate.distanceToSqr(player)));
    }

    /**
     * Todos los cuerpos vivos del cono, <b>sin elegir uno</b>.
     *
     * <p>Es el mismo barrido que {@link #findTarget}, expuesto para el preview del arcabuz: la
     * escopeta pega a todo lo que entra en el cono hasta diez cuerpos, asi que la pregunta que el
     * HUD necesita contestar no es "a quien le pego" sino "a quienes les pego". Comparte
     * {@link #isCandidate}, {@link #inCone} y la linea de vista con el camino estricto por la misma
     * razon que {@link #stillHittable}: dos barridos con reglas distintas pintan aros sobre cuerpos
     * que el disparo no toca. (o_o)</p>
     */
    public static List<Entity> allInCone(LocalPlayer player, ReachProfile reach) {
        return allInCone(player, reach, true);
    }

    /**
     * El mismo barrido, con la linea de vista opcional.
     *
     * <p><b>El preview del arcabuz la apaga, y no por comodidad: el DISPARO no la pide.</b>
     * {@code Arcabuz#targetsInCone} (la fuente del servidor) solo mide el cono, sin rayo, asi que
     * el disparo alcanza cuerpos que una pared tapa. Con la linea de vista encendida el preview
     * pintaba menos blancos de los que el tiro golpeaba -- el reporte exacto del playtest: "le
     * puedo dar a varios y el visualizador no lo muestra". Para mele se sigue exigiendo ver, que
     * es la regla del cono de golpe. (o_o)</p>
     */
    public static List<Entity> allInCone(LocalPlayer player, ReachProfile reach,
                                               boolean requireLineOfSight) {
        if (player == null || player.level() == null || reach == null) {
            return List.of();
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();

        // The one place in the project that scans for a target on a schedule, and the reason it
        // runs on a slower one now. Level#getEntities also has an overload that takes a
        // Consumer and fills a caller-supplied list, which would save the ArrayList and the
        // Optional per call; that is left for later, on evidence. The list is one small object
        // every few ticks, and the cost that actually showed up in a profile was walking the
        // entities, which both overloads do identically.
        List<Entity> candidates = player.level().getEntitiesOfClass(
                Entity.class, player.getBoundingBox().inflate(reach.distance() + SEARCH_MARGIN));

        // **El mas alineado con la mira, y no el mas cercano.** La regla vive en
        // `ConeTargets.bestAim`: con un arma larga el cono es ancho de cerca y el cuerpo de
        // adelante robaba el golpe apuntado al del costado. El server no vuelve a elegir -- valida
        // el id que mando el cliente -- asi que las dos mitades coinciden por construccion.
        //
        // El orden de esta lista ya no decide el objetivo: la recorre `bestAim` en `findTarget`.
        // Se sigue armando con todos los cuerpos del cono porque el barrido y el preview del
        // arcabuz preguntan "a quienes", no "a quien".
        List<Entity> reached = new java.util.ArrayList<>();
        // Las tangentes del arma, una vez por escaneo: los dos `Math.tan` eran el 92% del costo
        // del test por candidato (medido, ver `ConeMath#prepare`).
        com.cortes.combat.reach.ConeMath.Prepared limits =
                com.cortes.combat.reach.Reach.prepared(reach);
        for (Entity candidate : candidates) {
            if (!isCandidate(player, candidate)) {
                continue;
            }
            // **Y ademas tiene que VERSE.** El cono se mide desde el ojo contra la caja, y una
            // caja detras de una pared sigue estando en el cono: sin esto la mira prometia un
            // golpe que el server cobraba a traves del muro. La pregunta es la de la camara, no la
            // del escondite: vallas, rejas, trampillas y la hierba no son pared (ver
            // `LineOfSight`). (o_o)
            if (inCone(eye, look, candidate.getBoundingBox(), limits)
                    && (!requireLineOfSight || com.cortes.combat.reach.LineOfSight.reaches(
                            player.level(), player, candidate))) {
                reached.add(candidate);
            }
        }
        return reached;
    }

    /**
     * Whether a target found on an earlier tick is still one, without scanning for anything.
     *
     * <p>This is what lets {@link CombatAim} run its scan on a slower cadence. The scan finds a
     * target; this is what stops the found one from being believed once it stops being true. A
     * mob that died, got unloaded, changed dimension or stepped out of the cone stops counting
     * on the same tick instead of up to three ticks later, and a crosshair promising a hit on a
     * corpse is the one thing this whole class must never do.</p>
     *
     * <p>It shares {@link #isCandidate} with the scan rather than repeating the conditions. Two
     * versions of "is this something we can hit" is precisely how the crosshair and the swing
     * end up disagreeing, and that disagreement is invisible until a player reports that the
     * game refuses a hit the crosshair promised.</p>
     */
    public static boolean stillHittable(LocalPlayer player, Entity target, ReachProfile reach) {
        if (player == null || player.level() == null || target == null || reach == null) {
            return false;
        }
        if (!isCandidate(player, target) || target.level() != player.level()) {
            return false;
        }
        return inCone(player.getEyePosition(), player.getLookAngle(), target.getBoundingBox(), reach)
                && com.cortes.combat.reach.LineOfSight.reaches(player.level(), player, target);
    }

    /**
     * Degrees each cone angle is widened by when the coyote fallback asks whether the swing's
     * remembered target still belongs to this swing, plus half a block of reach.
     *
     * <p><b>Only the client's gate uses it, and only to decide whether to SEND an id.</b> The
     * server re-checks the strict cone itself -- on arrival and again on every tick of the pending
     * window -- so slack here cannot land a hit the cone would refuse; it can only stop a swing
     * whose target stepped a few degrees out between the press and the release from being
     * discarded as a whiff before the server ever saw it. Generous where it only costs a packet,
     * strict where it costs damage.</p>
     */
    public static final float COYOTE_SLACK_DEGREES = 10.0F;

    /** Extra reach the coyote fallback accepts, in blocks. Same argument as the angle slack. */
    public static final float COYOTE_SLACK_REACH = 0.5F;

    /**
     * {@link #stillHittable} measured against the widened cone, for the coyote fallback in
     * {@code SwingInputHandler}.
     *
     * <p>Shares {@link #isCandidate} and {@link #inCone} with the strict path on purpose: a second
     * approximation of "roughly in the cone" written from scratch is how the crosshair and the
     * swing learn to disagree, which is the exact disagreement this whole fallback exists to
     * repair.</p>
     */
    public static boolean stillInSlackCone(LocalPlayer player, Entity target, ReachProfile reach) {
        if (player == null || player.level() == null || target == null || reach == null) {
            return false;
        }
        if (!isCandidate(player, target) || target.level() != player.level()) {
            return false;
        }
        ReachProfile slack = new ReachProfile(
                reach.distance() + COYOTE_SLACK_REACH,
                reach.horizontalAngle() + COYOTE_SLACK_DEGREES,
                reach.verticalAngle() + COYOTE_SLACK_DEGREES);
        return inCone(player.getEyePosition(), player.getLookAngle(), target.getBoundingBox(), slack);
    }

    /**
     * What an entity has to be before a swing is allowed to pick it, in one place.
     *
     * <p>{@code isRemoved} is in the list on top of what vanilla's own check covers because
     * {@code isAlive} is defined in terms of it on some versions and not on others, and a target
     * that has already been unloaded is the case the aiming cache gets wrong if it is not
     * spelled out.</p>
     */
    private static boolean isCandidate(LocalPlayer player, Entity candidate) {
        if (candidate == player || candidate.isRemoved()) {
            return false;
        }
        if (!com.cortes.combat.reach.SubHitboxTargets.isCombatTarget(candidate)) {
            return false;
        }
        if (candidate instanceof LivingEntity le) {
            if (!le.isAlive() || le.isSpectator()) {
                return false;
            }
        } else if (!candidate.isAlive()) {
            return false;
        }
        return true;
    }

    /**
     * True when the swing should be left to vanilla because a block is really in the way.
     *
     * <p>The test is a line of sight from the eye to the nearest point of the target, not
     * "is the crosshair resting on a block". Those are different questions, and answering the
     * second one is what made a wall <em>behind</em> the enemy eat the swing: the crosshair sat
     * on the wall, the player started mining, and the hit never happened.</p>
     *
     * <p>It also fixes grass, flowers, torches and water for free. They have an empty
     * collider, so a ray against {@code ClipContext.Block.COLLIDER} passes straight through
     * them: the swing goes through the lawn instead of eating it. The hoe is untouched, because
     * this only runs when there is a cone target to hit.</p>
     */
    public static boolean swingBlockedByBlock(Minecraft mc, LivingEntity target) {
        if (mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        return !hasLineOfSight(mc.player, target);
    }

    /**
     * A ray from the eye to the nearest point of the target's box, against colliders only.
     *
     * <p><b>Una sola implementacion, la de {@code LineOfSight}.</b> Esta version se cortaba en el
     * primer bloque y daba por tapado lo que una valla dejaba ver: la del server salta lo que deja
     * pasar, y tener dos rayos distintos es la clase de par de respuestas que el cliente y el
     * server terminan cobrando diferente. (^_^)</p>
     */
    public static boolean hasLineOfSight(LocalPlayer player, LivingEntity target) {
        if (player == null || player.level() == null || target == null) {
            return false;
        }
        return com.cortes.combat.reach.LineOfSight.reaches(player.level(), player, target);
    }

    /** Closest point of a box to a position, per axis. The same point the cone test measures. */
    public static Vec3 nearestPoint(Vec3 from, AABB box) {
        return com.cortes.combat.reach.LineOfSight.nearestPoint(from, box);
    }

    /**
     * The same test the server runs: the nearest point of the box, measured in the same two
     * frames. Mirroring {@link ConeMath} is the point; a separate approximation here would
     * make the debug overlay and the hit test disagree.
     *
     * <p>The leashes come from the box's own half extents, per axis. A wide flat thing and a
     * tall thin thing do not earn the same tolerance, and giving them the same one would make
     * the rule a single "target size" that reads as if it existed.</p>
     */
    private static boolean inCone(Vec3 eye, Vec3 look, AABB box, ReachProfile reach) {
        return inCone(eye, look, box, com.cortes.combat.reach.Reach.prepared(reach));
    }

    /** La forma que usa un escaneo: límites preparados afuera, una vez por barrido. */
    private static boolean inCone(Vec3 eye, Vec3 look, AABB box,
                                  com.cortes.combat.reach.ConeMath.Prepared limits) {
        return com.cortes.combat.reach.ConeMath.inCone(
                eye.x, eye.y, eye.z,
                look.x, look.y, look.z,
                com.cortes.combat.reach.ConeMath.closestOnAxis(eye.x, box.minX, box.maxX),
                com.cortes.combat.reach.ConeMath.closestOnAxis(eye.y, box.minY, box.maxY),
                com.cortes.combat.reach.ConeMath.closestOnAxis(eye.z, box.minZ, box.maxZ),
                limits,
                com.cortes.combat.reach.ConeMath.leash(halfWidth(box)),
                com.cortes.combat.reach.ConeMath.leash(halfHeight(box)));
    }

    /** The box's half width, taking whichever horizontal axis is the larger one. */
    private static double halfWidth(AABB box) {
        return Math.max(box.maxX - box.minX, box.maxZ - box.minZ) * 0.5;
    }

    private static double halfHeight(AABB box) {
        return (box.maxY - box.minY) * 0.5;
    }

    /**
     * Angle between the look direction and the direction to a target.
     * {@code Vec3.angleTo} does not exist in 1.21.1, so this is the acos-of-dot form, clamped
     * because a dot product drifting past 1 would make acos return NaN.
     */
    /** El angulo entre la mirilla y la caja, en radianes. La regla vive en {@link ConeMath}. (o_o) */
    private static double angleFrom(Vec3 eye, net.minecraft.world.phys.AABB box, Vec3 look) {
        return com.cortes.combat.reach.ConeMath.angleToBox(
                eye.x, eye.y, eye.z,
                look.x, look.y, look.z,
                box.minX, box.minY, box.minZ,
                box.maxX, box.maxY, box.maxZ);
    }
}
