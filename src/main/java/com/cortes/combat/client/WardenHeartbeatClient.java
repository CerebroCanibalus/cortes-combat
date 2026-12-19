package com.cortes.combat.client;

import com.cortes.combat.net.WardenAggroPayload;
import com.cortes.combat.warden.WardenRules;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.warden.AngerLevel;
import net.minecraft.world.entity.monster.warden.Warden;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El latido del Warden en la fase 1: <b>cuanto mas aggro, mas rapido late</b>. (o_o)
 *
 * <p><b>El problema que resuelve.</b> La fase 1 no tiene barra: el jugador no tenia como saber si el
 * jefe estaba a un punto de abrir la pelea o en cero, y por eso el movimiento y los ataques se
 * sentian arbitrarios. El corazon es el medidor que ya existe en el cuerpo del bicho -- solo habia
 * que darle la velocidad de NUESTRO aggro en vez de la furia vanilla (que el rework apaga en el
 * escondite, ver {@code WardenBehaviorMixin}). (o_o)</p>
 *
 * <p><b>Arranca mas lento que vanilla.</b> El reloj de vanilla va de 40 ticks (2 s) a 10 (0,5 s);
 * este va de {@link #SLOW_TICKS} (3,2 s, casi el doble del mas lento de vanilla) a
 * {@link #FAST_TICKS}. La diferencia entre "no me registro" y "me esta buscando" se oye desde el
 * primer latido, y a aggro cero el silencio largo es la senal de que se puede pasar. (o_o)</p>
 *
 * <p><b>Sin sonido propio: es el de vanilla.</b> El intervalo lo pide {@code WardenHeartbeatMixin}
 * en el momento en que vanilla pregunta cuanto falta para el proximo latido, asi que el volumen, el
 * tono y la animacion del pecho (que mueve el propio modelo) quedan como estaban. Lo unico que
 * cambia es CADA CUANTO late. (o_o)</p>
 */
public final class WardenHeartbeatClient {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /**
     * Ticks entre latidos con el aggro en cero. (o_o)
     *
     * <p><b>64 y no 40.</b> A 40 el jefe calmo late igual que uno de vanilla enojado; el silencio
     * largo es lo que dice "todavia no me interesa", que es la lectura que faltaba. (o_o)</p>
     */
    private static final int SLOW_TICKS = 64;

    /** Ticks entre latidos con el aggro al tope: el doble de rapido que el mas rapido de vanilla. */
    private static final int FAST_TICKS = 14;

    /** El aggro que mando el servidor por id de Warden; ausente o {@code VANILLA} = reloj vanilla. */
    private static final Map<Integer, Integer> AGGROS = new HashMap<>();

    /** Ticks transcurridos desde el ultimo latido de cada Warden, para el reloj del mixin. (o_o) */
    private static final Map<Integer, Integer> SINCE_BEAT = new HashMap<>();

    /** Si ya se aviso en el log que el mixin del latido esta aplicado. (o_o) */
    private static boolean announced;

    private WardenHeartbeatClient() {
    }

    /**
     * La primera vez que el mixin pide el intervalo, deja una linea en el log. (o_o)
     *
     * <p><b>Un mixin con {@code require = 0} que no engancha es un silencio, no un error.</b> Si otro
     * mod reescribe {@code Warden#tick}, el redirect no se aplica y el corazon sigue latiendo a la
     * velocidad de vanilla sin que nada lo diga. Esta linea convierte ese silencio en una respuesta
     * de una busqueda en el log, y cuesta un booleano por tick. (o_o)</p>
     */
    public static void noteApplied() {
        if (announced) {
            return;
        }
        announced = true;
        LOG.info("[warden] el latido lee el aggro del rework (mixin del corazon aplicado)");
    }

    /** Lo que llega del servidor: el aggro de ese Warden en la fase 1. (o_o) */
    public static void accept(WardenAggroPayload payload) {
        AGGROS.put(payload.entityId(), payload.aggro());
    }

    /**
     * El intervalo del proximo latido, en ticks, segun el aggro actual. (o_o)
     *
     * <p>Sin dato (rework apagado, entidad de otro mundo, jefe ya empezado) devuelve la cuenta de
     * vanilla: el silencio del rework apagado tiene que ser el Warden de siempre, no el nuestro. (o_o)</p>
     */
    public static int interval(Warden warden) {
        Integer aggro = AGGROS.get(warden.getId());
        if (aggro == null || aggro < 0) {
            return vanilla(warden);
        }
        float t = Mth.clamp(aggro / (float) WardenRules.AGGRO_MAX, 0.0F, 1.0F);
        return Math.round(SLOW_TICKS + (FAST_TICKS - SLOW_TICKS) * t);
    }

    /**
     * El divisor para el chequeo {@code tickCount % delay == 0} de vanilla: <b>1 cuando toca
     * latir</b> y un numero que no divide al tickCount cuando no. (o_o)
     *
     * <p><b>Por que un reloj de ticks transcurridos y no el modulo sobre el intervalo.</b> Vanilla
     * pregunta {@code tickCount % intervalo == 0}; si el intervalo cambia mientras el aggro sube (de
     * 64 a 47 a 30), el multiplo viejo puede caer lejisimos y el corazon se salta el tramo rapido
     * entero. Aca se cuenta cuanto paso desde el ultimo latido y se compara contra el intervalo
     * nuevo: al acortarse el intervalo, el proximo latido llega antes en vez de esperar al resto del
     * periodo anterior. (o_o)</p>
     */
    public static int delay(Warden warden) {
        int id = warden.getId();
        Integer aggro = AGGROS.get(id);
        if (aggro == null || aggro < 0) {
            SINCE_BEAT.remove(id);
            return vanilla(warden);
        }
        int target = interval(warden);
        int since = SINCE_BEAT.getOrDefault(id, 0) + 1;
        if (since >= target) {
            SINCE_BEAT.put(id, 0);
            return 1;
        }
        SINCE_BEAT.put(id, since);
        // **Un divisor que no divide tickCount**, salvo el primer tick del mundo (0 % cualquier = 0):
        // ahi vanilla tambien latia, asi que no cambia nada. (o_o)
        int tick = warden.tickCount;
        return tick <= 0 ? 2 : tick + 1;
    }

    /** La cuenta de vanilla, copiada de {@code Warden#getHeartBeatDelay}: 40 .. 10 ticks. (o_o) */
    private static int vanilla(Warden warden) {
        float anger = (float) warden.getClientAngerLevel()
                / (float) AngerLevel.ANGRY.getMinimumAnger();
        return 40 - Mth.floor(Mth.clamp(anger, 0.0F, 1.0F) * 30.0F);
    }

    /**
     * Un paso del reloj del cliente: <b>tira los ids que ya no son un Warden vivo</b>. (o_o)
     *
     * <p>Un mapa por id que solo crece es una fuga en una sesion larga, y las ids se reusan entre
     * mundos: el Warden nuevo heredaria el latido del viejo. Se limpia por el mismo camino que la
     * musica, una vez por tick. (o_o)</p>
     */
    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null) {
            AGGROS.clear();
            return;
        }
        Iterator<Map.Entry<Integer, Integer>> entries = AGGROS.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, Integer> entry = entries.next();
            Entity entity = minecraft.level.getEntity(entry.getKey());
            if (!(entity instanceof Warden warden) || !warden.isAlive()) {
                SINCE_BEAT.remove(entry.getKey());
                entries.remove();
            }
        }
    }

    /** Un mundo se cierra: los latidos del anterior no son de este. (o_o) */
    public static void clear() {
        AGGROS.clear();
        SINCE_BEAT.clear();
    }
}
