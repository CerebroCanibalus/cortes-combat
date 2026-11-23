package com.cortes.combat.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * El temblor de una flecha que pasa al lado -- SOLO si pasa volando.
 *
 * <h2>El bug: una flecha clavada tambien zumbaba</h2>
 *
 * <p>La version anterior media {@code getDeltaMovement()}. En un cliente, la velocidad de una
 * entidad que llega por red puede quedar colgada de un paquete viejo, asi que una flecha ya
 * clavada en el suelo conservaba un vector con vida y volvia a zumbar cada tres ticks. Tres bugs
 * en uno: el temblor no se podia describir, no se podia reproducir a voluntad y no dejaba rastro
 * en el log. (o_O)</p>
 *
 * <p><b>La señal que no miente es el movimiento real.</b> Se guarda la posicion del ultimo
 * escaneo y se mide cuanto se desplazo. Una flecha clavada no se mueve, asi que su velocidad
 * medida es cero y el piso de velocidad de {@link WhizzGeometry} la descarta sin importar lo que
 * diga el paquete. Esto ademas funciona igual en las dos patas sin API especifica de flecha.</p>
 *
 * <h2>Un escaneo cada tres ticks, como antes</h2>
 *
 * <p>El proyecto ya aprendio con el reactor que un escaneo por tick sin liberar termina en cientos
 * de sonidos simultaneos. Tres ticks alcanzan: una flecha cruza unos tres bloques por tick y el
 * radio de zumbido es dos. (^o^)</p>
 *
 * <p><b>El aviso es local y no por payload.</b> "¿me pasó cerca a mi?" depende de donde este cada
 * cliente; la flecha ya esta en cada cliente, asi que el dato esta donde se usa. (^o^)</p>
 */
public final class ArrowWhizz {

    /** Cada cuantos ticks se mira. Ver el javadoc: no es un numero elegido por gusto. */
    public static final int SCAN_INTERVAL = 3;

    /** Hasta donde se buscan proyectiles. Mas lejos del radio de zumbido, para no perder el borde. */
    public static final double SCAN_REACH = 6.0D;

    /** Un grado: subio de 0,3, que era invisible. */
    public static final float DEGREES = 1.0F;

    /** Corto, porque una flecha que pasa es un instante. */
    public static final int TICKS = 4;

    /** Posicion medida en el escaneo anterior, por proyectil. Se reconstruye cada escaneo. */
    private static final Map<UUID, Vec3> LAST = new HashMap<>();

    private static int cooldown;

    private ArrowWhizz() {
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        if (--cooldown > 0) {
            return;
        }
        cooldown = SCAN_INTERVAL;

        Vec3 eye = minecraft.player.getEyePosition();
        AABB box = minecraft.player.getBoundingBox().inflate(SCAN_REACH);
        java.util.List<Projectile> near = minecraft.level.getEntitiesOfClass(Projectile.class, box);

        // El vector "derecha" del observador, armado con el yaw y no con la mirada entera: el lado
        // es una pregunta horizontal y con pitch cambiaria segun donde mire el jugador. (^o^)
        double yaw = Math.toRadians(minecraft.player.getYRot());
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);

        Set<UUID> seen = new HashSet<>();
        for (Projectile projectile : near) {
            seen.add(projectile.getUUID());
        }
        LAST.keySet().retainAll(seen);
        for (Projectile projectile : near) {
            UUID id = projectile.getUUID();
            Vec3 now = projectile.position();
            Vec3 before = LAST.put(id, now);
            // En el primer escaneo en que vemos una flecha no hay pasado que medir. Un escaneo
            // despues si, y la flecha sigue volando: no se pierde el aviso. (o_O)
            if (before == null) {
                continue;
            }
            double[] velocity = WhizzGeometry.motion(
                    before.x, before.y, before.z, now.x, now.y, now.z, SCAN_INTERVAL);

            Vec3 relative = eye.subtract(now);
            if (!WhizzGeometry.whizzes(relative.x, relative.y, relative.z,
                    velocity[0], velocity[1], velocity[2])) {
                continue;
            }
            double[] point = WhizzGeometry.closestPoint(relative.x, relative.y, relative.z,
                    velocity[0], velocity[1], velocity[2]);
            double side = WhizzGeometry.side(point[0], point[2], rightX, rightZ);
            // Un solo aviso por escaneo: diez flechas en el mismo tick son una rafaga, no diez
            // sustos, y el ojo no puede leer diez direcciones a la vez.
            CameraShake.localImpulse(now.x, now.y, now.z,
                    DEGREES, TICKS, side >= 0.0D ? 1.0F : -1.0F);
            return;
        }
    }

    /** Cambio de mundo o de jugador: ni el contador ni las posiciones se arrastran. */
    public static void reset() {
        cooldown = 0;
        LAST.clear();
    }
}
