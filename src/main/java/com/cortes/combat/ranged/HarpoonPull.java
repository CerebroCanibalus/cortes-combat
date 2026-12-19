package com.cortes.combat.ranged;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * <b>El Arpon clavado en un bloque</b>: la cuerda y el tiron viven mientras el tirador este
 * agachado, con un tope de 4 segundos y despues la cuerda se rompe.
 *
 * <p><b>Agacharse es estado del juego, no una tecla fija.</b> El cliente de vanilla manda el estado
 * de agacharse al servidor con sus paquetes de comando cuando cambia la tecla configurada, asi que
 * {@code ServerPlayer#isShiftKeyDown()} respeta cualquier keybind y sirve igual en singleplayer y
 * multijugador. Antes se leia la tecla de correr con un payload propio y el Arpon quedaba atado a
 * otra tecla. (o_o)</p>
 *
 * <p><b>El tiron es una velocidad continua y suave</b>, y al soltarse conserva una fraccion como
 * momentum. Cuando el jugador se deja de agachar (o vence el tope de 4 s) la cuerda se rompe con
 * sonido y particulas; mientras tira suena un roce sutil de cuerda vanilla cada tanto. (o_o)</p>
 */
public final class HarpoonPull {

    /** Marca del perno cuya cuerda ya se rompio: no se vuelve a enganchar. (o_o) */
    public static final String TAG_BROKEN = "cortescombat_harpoon_broken";

    private static final List<Anchor> ANCHORS = new ArrayList<>();

    /** Un perno clavado esperando a su dueno. (o_o) */
    private static final class Anchor {
        final UUID owner;
        final ServerLevel level;
        final int arrowId;
        int used;
        boolean started;
        boolean broken;
        boolean ropeShown;
        Vec3 lastPull;

        Anchor(UUID owner, ServerLevel level, int arrowId) {
            this.owner = owner;
            this.level = level;
            this.arrowId = arrowId;
        }
    }

    private HarpoonPull() {
    }

    /** Un Arpon que dio en un bloque queda clavado y espera a que su tirador se agache. (o_o) */
    public static void attach(ServerPlayer shooter, AbstractArrow arrow) {
        if (shooter == null || arrow == null || !(arrow.level() instanceof ServerLevel level)) {
            return;
        }
        if (arrow.getPersistentData().getBoolean(TAG_BROKEN)) {
            return;
        }
        for (Anchor anchor : ANCHORS) {
            if (anchor.level == level && anchor.arrowId == arrow.getId()) {
                return;
            }
        }
        Anchor anchor = new Anchor(shooter.getUUID(), level, arrow.getId());
        boolean crouching = shooter.isShiftKeyDown();
        anchor.started = crouching;
        anchor.ropeShown = crouching;
        ANCHORS.add(anchor);
        WeaponCrossbow.setRope(arrow, crouching);
    }

    /** Un tick del servidor: tira del tirador agachado y rompe la cuerda si se levanta. (o_o) */
    public static void tick(MinecraftServer server) {
        if (ANCHORS.isEmpty()) {
            return;
        }
        Iterator<Anchor> iterator = ANCHORS.iterator();
        while (iterator.hasNext()) {
            Anchor anchor = iterator.next();
            Entity entity = anchor.level.getEntity(anchor.arrowId);
            if (!(entity instanceof AbstractArrow arrow) || arrow.isRemoved()
                    || arrow.level() != anchor.level) {
                iterator.remove();
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(anchor.owner);
            if (player == null) {
                showRope(anchor, arrow, false);
                continue;
            }
            if (anchor.broken) {
                showRope(anchor, arrow, false);
                continue;
            }
            boolean crouching = player.isShiftKeyDown();
            if (!anchor.started) {
                if (!crouching) {
                    showRope(anchor, arrow, false);
                    continue;
                }
                anchor.started = true;
            }
            if (!crouching || !player.isAlive() || player.isSpectator()) {
                // **Dejo de agacharse: la cuerda se rompe.** (o_o)
                breakRope(anchor, arrow, player);
                continue;
            }
            if (anchor.used >= CrossbowRules.HARPOON_PULL_MAX_TICKS) {
                breakRope(anchor, arrow, player);
                continue;
            }
            showRope(anchor, arrow, true);
            pull(anchor, player, arrow);
            anchor.used++;
            if (anchor.used % CrossbowRules.HARPOON_ROPE_SOUND_TICKS == 0) {
                playRopeSound(anchor.level, player);
            }
            if (anchor.used >= CrossbowRules.HARPOON_PULL_MAX_TICKS) {
                breakRope(anchor, arrow, player);
            }
        }
    }

    private static void showRope(Anchor anchor, AbstractArrow arrow, boolean shown) {
        if (anchor.ropeShown == shown) {
            return;
        }
        anchor.ropeShown = shown;
        WeaponCrossbow.setRope(arrow, shown);
    }

    private static void breakRope(Anchor anchor, AbstractArrow arrow, ServerPlayer player) {
        anchor.broken = true;
        arrow.getPersistentData().putBoolean(TAG_BROKEN, true);
        showRope(anchor, arrow, false);
        // **Rotura visible y audible**, y un poco de momentum en la direccion del tiron. (o_o)
        anchor.level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(),
                8, 0.12D, 0.12D, 0.12D, 0.02D);
        anchor.level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(),
                SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 0.7F, 1.1F);
        if (player != null && player.isAlive() && !player.isSpectator() && anchor.lastPull != null) {
            player.setDeltaMovement(anchor.lastPull.scale(CrossbowRules.HARPOON_RELEASE_CARRY));
            player.hurtMarked = true;
        }
    }

    /** Un roce sutil de cuerda vanilla cada tanto mientras tira. (o_o) */
    private static void playRopeSound(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.LEASH_KNOT_PLACE, SoundSource.PLAYERS, 0.18F, 1.25F);
    }

    private static void pull(Anchor anchor, ServerPlayer player, AbstractArrow arrow) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return;
        }
        Vec3 target = arrow.position();
        Vec3 from = player.getEyePosition();
        Vec3 delta = target.subtract(from);
        double distance = delta.length();
        if (distance < 1.2D) {
            // **Ya llego: se frena en vez de vibrar contra el ancla.** (o_o)
            Vec3 damped = player.getDeltaMovement().scale(0.4D);
            anchor.lastPull = damped;
            player.setDeltaMovement(damped);
            player.hurtMarked = true;
            return;
        }
        Vec3 unit = delta.scale(1.0D / distance);
        double speed = CrossbowRules.selfPullSpeed(WeaponCrossbow.levelOf(arrow));
        double lift = player.onGround() ? 0.0D : 0.06D;
        Vec3 motion = new Vec3(unit.x * speed, unit.y * speed + lift, unit.z * speed);
        anchor.lastPull = motion;
        player.setDeltaMovement(motion);
        player.hurtMarked = true;
        player.resetFallDistance();
    }
}
