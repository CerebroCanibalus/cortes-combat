package com.cortes.combat.client;

import com.cortes.combat.net.WardenTellPayload;
import com.cortes.combat.warden.WardenAttack;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El aviso del Warden, del lado del cliente: que esta cargando y cuanto le falta. (o_o)
 *
 * <p><b>El aviso se ve en el pecho del bicho, no en el HUD.</b> El servidor manda el dato cada
 * cinco ticks y el cliente lo temporiza solo, asi que el pulso late a la velocidad del frame del
 * cliente y no a la de los paquetes: lento al principio del aviso y rapido en los ultimos ticks,
 * que es la diferencia entre "esta cargando" y "corre". El HUD queda para cuando haya una barra
 * de verdad; un icono que dice "te va a pegar" sin decir cuanto es peor que ninguno. (o_o)</p>
 *
 * <p><b>Un mapa por id de entidad y no un campo suelto:</b> en la fase 1 puede haber varios
 * infestados y el jefe; en una raid, dos Wardens. Lo que no expira solo es una entrada que se
 * queda pegada, asi que cada una se borra por tres caminos: el reloj llega a cero, la entidad ya
 * no esta, o se fue del alcance. (o_o)</p>
 */
public final class WardenTellClient {

    /** Cada cuantos ticks late el pecho al empezar el aviso. (o_o) */
    private static final int SLOW_PULSE = 4;

    /** Cada cuantos ticks late cuando ya casi pega: el aviso se acelera. (o_o) */
    private static final int FAST_PULSE = 1;

    /** Con cuantos ticks restantes el aviso pasa a latir rapido. (o_o) */
    private static final int HURRY_TICKS = 10;

    /** Mas lejos que esto no se dibuja nada: el pulso es un aviso, no un radar. (o_o) */
    private static final double MAX_DISTANCE_SQR = 48.0D * 48.0D;

    /** Cuanto dura una entrada si no llega ningun refresco. (o_o) */
    private static final int STALE_TICKS = 80;

    private record Tell(WardenAttack attack, int remaining, int sincePulse, int age) {
    }

    private static final Map<Integer, Tell> TELLS = new HashMap<>();

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    private WardenTellClient() {
    }

    /** Lo que llega del servidor: el ataque, cuanto le falta y el refresco del reloj. (o_o) */
    public static void accept(WardenTellPayload payload) {
        if (payload.remaining() <= 0) {
            TELLS.remove(payload.entityId());
            return;
        }
        WardenAttack[] attacks = WardenAttack.values();
        if (payload.attack() < 0 || payload.attack() >= attacks.length) {
            TELLS.remove(payload.entityId());
            return;
        }
        Tell previous = TELLS.get(payload.entityId());
        int sincePulse = previous == null ? SLOW_PULSE : previous.sincePulse();
        WardenAttack attack = attacks[payload.attack()];
        // Una linea por ataque y no por paquete: el refresco viaja cada cinco ticks y esto es para
        // que el playtest pueda ver en el log que el aviso llego y de cual se trata. (o_o)
        if (previous == null || previous.attack() != attack) {
            LOG.debug("[warden] aviso en el cliente: {} ({} ticks)", attack, payload.remaining());
        }
        TELLS.put(payload.entityId(), new Tell(attack, payload.remaining(), sincePulse, 0));
    }

    /** Un paso del reloj del cliente: envejece, late y limpia. (o_o) */
    public static void tick(Minecraft minecraft) {
        if (TELLS.isEmpty()) {
            return;
        }
        if (minecraft.level == null || minecraft.player == null) {
            TELLS.clear();
            return;
        }
        Iterator<Map.Entry<Integer, Tell>> entries = TELLS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, Tell> entry = entries.next();
            Tell tell = entry.getValue();
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive()
                    || living.distanceToSqr(minecraft.player) > MAX_DISTANCE_SQR
                    || tell.remaining() <= 0 || tell.age() > STALE_TICKS) {
                entries.remove();
                continue;
            }
            int sincePulse = tell.sincePulse() + 1;
            int interval = tell.remaining() <= HURRY_TICKS ? FAST_PULSE : SLOW_PULSE;
            if (sincePulse >= interval) {
                pulse(minecraft, living, tell.remaining());
                sincePulse = 0;
            }
            entry.setValue(new Tell(tell.attack(), tell.remaining() - 1, sincePulse,
                    tell.age() + 1));
        }
    }

    /** El polvo del pecho. Cuanto menos falta, mas grande el pulso. (o_o) */
    private static void pulse(Minecraft minecraft, LivingEntity living, int remaining) {
        if (minecraft.level == null) {
            return;
        }
        double height = living.getBbHeight() * 0.65D;
        int count = remaining <= HURRY_TICKS ? 3 : 2;
        for (int index = 0; index < count; index++) {
            double spreadX = (minecraft.level.random.nextDouble() - 0.5D) * 0.35D;
            double spreadZ = (minecraft.level.random.nextDouble() - 0.5D) * 0.35D;
            minecraft.level.addParticle(ParticleTypes.SCULK_SOUL,
                    living.getX() + spreadX, living.getY() + height,
                    living.getZ() + spreadZ, 0.0D, 0.012D, 0.0D);
        }
    }
}
