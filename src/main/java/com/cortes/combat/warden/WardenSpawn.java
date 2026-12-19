package com.cortes.combat.warden;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;

/**
 * La regla del spawn natural del Warden: <b>uno solo por zona</b>. (o_o)
 *
 * <p><b>Dos Warden en cien bloques son dos jefes a la vez.</b> El spawn natural (el shrieker de
 * sculk, {@code MobSpawnType.TRIGGERED}) no mira si ya hay uno: con dos jugadores gritando en
 * cuevas cercanas aparecian dos y la pelea se volvia un desastre que nadie pidio. Si ya hay un
 * Warden vivo a {@link #EXCLUSION_RADIUS} bloques, el segundo spawn natural se cancela. (o_o)</p>
 *
 * <p><b>Solo el natural.</b> {@code /summon}, el huevo y un spawner son decisiones explicitas de
 * quien administra: se dejan pasar. (o_o)</p>
 */
public final class WardenSpawn {

    /** Radio de exclusion: un Warden vivo a 100 bloques o menos bloquea otro spawn natural. (o_o) */
    public static final double EXCLUSION_RADIUS = 100.0D;

    private WardenSpawn() {
    }

    /** Si ese tipo de spawn cuenta como natural. (o_o) */
    public static boolean isNatural(MobSpawnType type) {
        return type == MobSpawnType.TRIGGERED || type == MobSpawnType.NATURAL;
    }

    /** Si ya hay otro Warden vivo a {@link #EXCLUSION_RADIUS} del punto de spawn. (o_o) */
    public static boolean anotherWardenNear(ServerLevel level, double x, double y, double z,
                                            Entity self) {
        double limit = EXCLUSION_RADIUS * EXCLUSION_RADIUS;
        for (Warden other : level.getEntitiesOfClass(Warden.class,
                new AABB(x - EXCLUSION_RADIUS, y - EXCLUSION_RADIUS, z - EXCLUSION_RADIUS,
                        x + EXCLUSION_RADIUS, y + EXCLUSION_RADIUS, z + EXCLUSION_RADIUS),
                warden -> warden.isAlive() && warden != self)) {
            if (other.distanceToSqr(x, y, z) <= limit) {
                return true;
            }
        }
        return false;
    }
}
