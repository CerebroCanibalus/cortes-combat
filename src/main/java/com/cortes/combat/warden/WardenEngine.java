package com.cortes.combat.warden;

import com.cortes.combat.anim.EntityAnimations;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.fx.Shake;
import com.cortes.combat.fx.ShakeKind;
import com.cortes.combat.net.WardenAggroPayload;
import com.cortes.combat.net.WardenInfestPayload;
import com.cortes.combat.net.WardenMusicPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkSensorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SculkSensorPhase;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * El motor del Warden reworkeado: un paso de reloj, el dano que lo cansa y la muerte que infesta.
 * (o_o)
 *
 * <p><b>Aca no hay ni un import de evento.</b> Eso es a proposito: los eventos de 1.21.1 viven en
 * {@code net.neoforged} y los de 1.20.1 en {@code net.minecraftforge}, y el tick ni siquiera tiene
 * el mismo nombre ({@code EntityTickEvent} contra {@code LivingEvent.LivingTickEvent}). El motor es
 * SHARED y compila en las dos patas; lo unico version-especifico son dos bridges chiquitos que
 * traducen evento -> motor. (^_^)</p>
 *
 * <p><b>El servidor decide, el cliente dibuja.</b> Todo lo de aca corre en el hilo del server: el
 * aggro, la fatiga, la exposicion y lo que se invoca. El cliente nunca mueve estos numeros. (o_o)</p>
 */
public final class WardenEngine {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /**
     * Cada cuantos ticks el aggro decae un paso, y cada cuantos se cuenta el rumor. (o_o)
     *
     * <p><b>El sangrado es lento a proposito, pero empieza mucho antes.</b> La gracia ahora dura
     * tres segundos (`wardenAggroCalmTicks` 60) y de ahi baja de a un punto cada medio segundo: el
     * latido se va frenando durante casi un minuto y el jugador LEE que el jefe se calma, en vez de
     * verlo pasar de pelea a nada. (o_o)</p>
     */
    private static final int DECAY_INTERVAL = 10;
    private static final int RUMOR_INTERVAL = 20;

    /** Cada cuantos ticks se revisa el grupo de illagers (pelea, huida y curacion). (o_o) */
    private static final int ILLAGER_TICK_INTERVAL = 10;

    /**
     * Radio maximo de caza de mobs en el escondite: <b>30 bloques</b>. (o_o)
     *
     * <p><b>El mismo radio mide la presa y el limite de persecucion.</b> Mas lejos que esto el
     * Warden suelta al mob y empieza a calmarse; contarlo hasta los cincuenta del aggro de jugador
     * era lo que mantenia el medidor de mobs clavado arriba. (o_o)</p>
     */
    private static final double MOB_CHASE_RADIUS = 30.0D;

    /**
     * Las dos habilidades a distancia que el Warden usa contra mobs: <b>zarcillos y vomito</b>.
     * (o_o)
     *
     * <p>La lanza sonica queda afuera a proposito: su efecto es el control mental, que solo tiene
     * sentido contra un jugador ({@code ServerPlayer} adentro). (o_o)</p>
     */
    private static final WardenAttack[] MOB_HUNT_ATTACKS = {
            WardenAttack.SCULK_TENDRILS, WardenAttack.SCULK_VOMIT};

    /** Descanso entre ataques a distancia contra mobs, en ticks (60 = 3 s). (o_o) */
    private static final int MOB_HUNT_COOLDOWN_TICKS = 60;

    /**
     * Velocidad pre-aggro hacia un sonido (POI del escondite y sensor disparado): +40 % de 0.9.
     * (o_o)
     */
    private static final double PRE_AGGRO_SPEED = 1.26D;

    /**
     * El cuadrado de la velocidad horizontal (bloques por tick) que ya cuenta como "el jugador se
     * mueve". (o_o)
     *
     * <p><b>Es la linea entre "se mueve bastante" y "esta quieto".</b> Caminar ronda 0.1 bloques por
     * tick (0.01 aca) y agacharse ronda 0.03 (0.0009): 0.0025 deja pasar al que camina y no al que
     * se arrastra agachado, que es justo el jugador que el diseno premia por moverse poco. El
     * sprint se pregunta aparte porque el impulso tambien lo mueve. (o_o)</p>
     */
    private static final double MOVE_NOISE_SQR = 0.0025D;

    /** Cada cuantos ticks un infestado revisa si sigue habiendo un Warden y si tiene objetivo. (o_o) */
    private static final int INFESTED_CHECK_INTERVAL = 40;

    /** Cada cuantos ticks un infestado suelta su polvo de sculk, para que se lea como infestado. (o_o) */
    private static final int INFESTED_GLOW_INTERVAL = 12;

    /** Cada cuantos ticks se miran los sensores sembrados alrededor del jugador. (o_o) */
    private static final int SENSOR_SCAN_INTERVAL = 20;

    /** El radio del barrido de sensores, en bloques, alrededor del jugador. (o_o) */
    private static final int SENSOR_SCAN_RADIUS = 8;

    /** Cuantos sensores activos cuentan de una vez: un coro de diez no es diez veces mas ruido. (o_o) */
    private static final int SENSOR_MAX_AT_ONCE = 3;

    /** Cada cuantos ticks el Warden corrompe un bloque del suelo que pisa. (o_o) */
    private static final int INFECT_INTERVAL = 10;

    /** El radio en que un infestado existe: fuera de esto, no hay Warden y se va. (o_o) */
    private static final double INFESTED_KEEP_RADIUS = 64.0D;

    /**
     * Ticks sin actividad antes de que el jefe se retire (600 = 30 s). (o_o)
     *
     * <p><b>No es balance: es el "se fue" de vanilla.</b> El Warden del juego base se entierra y
     * desaparece cuando se queda solo; el nuestro tiene que hacer lo mismo o el mundo se llena de
     * jefes enojados en arenas vacias. Treinta segundos alcanzan para dar la vuelta a una esquina y
     * volver sin perderlo, y evitan que un chunk quede con un jefe de adorno para siempre.</p>
     */
    private static final int LEAVE_GRACE_TICKS = 600;

    /**
     * Lo que dura la emergencia y el entierro de la retirada, en ticks. (o_o)
     *
     * <p><b>Son los numeros de vanilla, no balance.</b> {@code WardenAi.EMERGE_DURATION} es
     * {@code ceil(133.6)} = <b>134</b> -- justo lo que dura el clip de emerger -- y
     * {@code WardenAi.DIGGING_DURATION} son <b>100</b> (cinco segundos), que es lo que dura la
     * animacion de excavar. Si estos no coinciden con los clips, se ve un salto al final. (o_o)</p>
     */
    private static final int EMERGE_TICKS = 134;

    private static final int RETREAT_TICKS = 100;

    /**
     * Amenazas base de los sonidos fuertes del jugador: <b>explosiones, caidas y disparos pesan
     * mucho mas que un segundo de caminar</b> (el ruido comun suma 3 por segundo). (o_o)
     */
    public static final int SOUND_EXPLOSION_THREAT = 30;
    public static final int SOUND_HARD_FALL_THREAT = 18;
    public static final int SOUND_ARCABUZ_SHOT_THREAT = 20;
    public static final int SOUND_COLIMADOR_SHOT_THREAT = 18;
    public static final int SOUND_ARCABUZ_RELOAD_THREAT = 6;
    public static final int SOUND_LENS_INSTALL_THREAT = 6;

    /** Ticks del rugido de apertura de la fase 2, antes de la primera garra. (o_o) */
    private static final int BOSS_OPENING_TICKS = 40;

    /** Cada cuantos ticks viaja el aviso del ataque a los clientes cercanos. (o_o) */
    private static final int TELL_INTERVAL = 5;

    /**
     * Cada cuantos ticks se vuelve a preguntar si hay un ataque que sirva.
     *
     * <p><b>Corto a proposito:</b> esto no es un descanso, es "todavia no". El Warden esta
     * caminando hacia vos y en cuanto la distancia entra en la ventana de algun ataque, dispara.
     * (o_o)</p>
     */
    private static final int OUT_OF_RANGE_RETRY_TICKS = 10;

    private WardenEngine() {
    }

    /**
     * Si a ese cuerpo se le puede pegar: ni creativo ni espectador. (o_o)
     *
     * <p><b>Existe porque nosotros elegimos el objetivo a mano.</b> Las metas de vanilla preguntan
     * por {@code EntitySelector.NO_CREATIVE_OR_SPECTATOR} solas, pero los infestados y el punto de
     * interes preguntan "quien esta mas cerca" y despues hacen {@code setTarget}, que no pregunta
     * nada. El resultado era un zombi mordiendo a un jugador en creativo: inmune, pero empujado y
     * rodeado como si no lo fuera. Toda eleccion de jugador pasa por aca. (o_o)</p>
     */
    public static boolean attackable(Entity entity) {
        return !(entity instanceof Player player) || (!player.isCreative() && !player.isSpectator());
    }

    /** Lo que el jefe nunca considera objetivo: sus infestados y otros Wardens. (o_o) */
    private static boolean ignoreForTargeting(LivingEntity entity) {
        return WardenStore.infested(entity) || entity instanceof Warden;
    }

    /** Un Warden nuevo: vida de diseno y estado limpio. Solo en spawn, no al cargar del disco. (o_o) */
    public static void onJoin(ServerLevel level, Warden warden) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return;
        }
        var health = warden.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(tuning.maxHealth());
        }
        warden.setHealth(warden.getMaxHealth());
        // **Mas lento que el jugador, a proposito.** Ver la nota de `WardenTuning#speed`: la
        // distancia se crea caminando y la cierra la excavacion, que se ve venir. Un jefe mas
        // rapido convierte cada esquiva en una persecucion perdida. (o_o)
        applySpeed(warden, tuning, WardenPhase.IDLE);
        WardenStore.setPhase(warden, WardenPhase.IDLE);
        // **La primera pista del recien aparecido siempre es muy certera.** (o_o)
        WardenStore.setFirstHintDone(warden, false);
        // **Un cuerpo re-agregado (teleport, cambio de dimension) no puede traer la tierra puesta.**
        // Las tres banderas viajan en el NBT; se limpian antes de la emergencia nueva. (o_o)
        setUnderground(warden, false);
        WardenStore.setEarthUntil(warden, 0L);
        // **Aparece saliendo de la tierra, como el del shrieker.** El juego base solo anima la
        // emergencia de los nacidos del shrieker (`MobSpawnType.TRIGGERED`); invocado, el jefe
        // aparecia de pie de la nada. La pose la dibuja el cliente y el reloj la saca. (o_o)
        if (!warden.hasPose(Pose.EMERGING)) {
            startEmerge(level, warden);
        }
    }

    /**
     * La entrada: <b>la pose {@code EMERGING}, con su reloj y sin depender del brain</b>. (o_o)
     *
     * <p><b>Es la emergencia de vanilla copiada en lo que se ve.</b> El cliente arranca la
     * animacion de emerger y el polvo con solo ver la pose, y {@code WARDEN_EMERGE} suena igual que
     * en la conducta {@code Emerging}. Lo unico distinto es el mando: el reloj vive en el NBT, asi
     * que la animacion termina aunque el brain este ocupado en otra actividad. (o_o)</p>
     */
    private static void startEmerge(ServerLevel level, Warden warden) {
        WardenStore.setEmergeUntil(warden, level.getGameTime() + EMERGE_TICKS);
        warden.setPose(Pose.EMERGING);
        warden.getNavigation().stop();
        warden.setDeltaMovement(Vec3.ZERO);
        warden.playSound(SoundEvents.WARDEN_EMERGE, 5.0F, 1.0F);
    }

    /**
     * La salida: <b>se entierra como el de vanilla y recien despues se va</b>. (o_o)
     *
     * <p><b>Era un borrado.</b> El motor lo sacaba del mundo de un tick y el jefe desaparecia de la
     * nada; la conducta {@code Digging} del juego base dura {@link #RETREAT_TICKS} con la pose
     * puesta, el sonido de excavar y el polvo que dibuja el cliente. Se copia ese tramo, y el
     * enfriamiento de excavar se pone en el brain para que no arranque <b>su</b> excavacion en
     * paralelo y suene dos veces. (o_o)</p>
     *
     * <p>En agua o en el aire la excavacion no se puede hacer: vanilla avisa con
     * {@code WARDEN_AGITATED} y se retira igual, y aca se hace lo mismo. (o_o)</p>
     */
    private static void startRetreat(ServerLevel level, Warden warden, WardenTuning tuning) {
        clearAttackTarget(warden);
        if (warden.onGround() || warden.isInWater() || warden.isInLava()) {
            long now = level.getGameTime();
            WardenStore.setRetreatUntil(warden, now + RETREAT_TICKS);
            warden.setPose(Pose.DIGGING);
            warden.getNavigation().stop();
            warden.setDeltaMovement(Vec3.ZERO);
            warden.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE,
                    RETREAT_TICKS + 20L);
            warden.playSound(SoundEvents.WARDEN_DIG, 5.0F, 1.0F);
            LOG.info("[warden] sin actividad en {} bloques: se entierra y se retira",
                    Math.round(tuning.aggroRange()));
            return;
        }
        warden.playSound(SoundEvents.WARDEN_AGITATED, 5.0F, 1.0F);
        LOG.info("[warden] sin actividad en {} bloques: se retira sin poder excavar",
                Math.round(tuning.aggroRange()));
        warden.discard();
    }

    /**
     * Los dos relojes de la tierra: <b>la emergencia y el entierro de la retirada</b>. (o_o)
     *
     * <p><b>Se tickean antes que las poses de vanilla.</b> La puerta de mas abajo devuelve cuando ve
     * {@code EMERGING} o {@code DIGGING}, asi que si estos relojes no corrieran antes, la pose se
     * quedaria puesta para siempre y el motor no volveria a tocar al jefe. Devuelve {@code true}
     * mientras alguno manda: el combate no elige ataques en el medio de una entrada o una salida.
     * (o_o)</p>
     */
    private static boolean tickEarth(ServerLevel level, Warden warden) {
        long now = level.getGameTime();
        long emerge = WardenStore.emergeUntil(warden);
        if (emerge != 0L) {
            if (now < emerge) {
                warden.getNavigation().stop();
                return true;
            }
            WardenStore.setEmergeUntil(warden, 0L);
            warden.setPose(Pose.STANDING);
            return true;
        }
        long retreat = WardenStore.retreatUntil(warden);
        if (retreat != 0L) {
            if (now < retreat) {
                warden.getNavigation().stop();
                return true;
            }
            WardenStore.setRetreatUntil(warden, 0L);
            LOG.info("[warden] termino de enterrarse: se retira del mundo");
            warden.remove(Entity.RemovalReason.DISCARDED);
            return true;
        }
        return false;
    }

    /**
     * La velocidad que le toca: <b>la del escondite o la de la pelea</b>. (o_o)
     *
     * <p><b>Dos numeros y no uno con modificador.</b> El playtest del 2026-12-10 pidio un 20 % mas
     * en la fase 1 y un 30 % mas en la fase 2, las dos por debajo de un jugador caminando. Se aplica
     * en los cuatro momentos en que la fase puede cambiar de golpe (spawn, carga del disco, apertura
     * y boss-clear) para que el atributo nunca quede con el valor de la fase anterior. (o_o)</p>
     */
    private static void applySpeed(Warden warden, WardenTuning tuning, WardenPhase phase) {
        var speed = warden.getAttribute(
                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double base = phase.boss() ? tuning.bossSpeed() : tuning.speed();
            // **La velocidad se apaga con la vida.** El jefe arranca a la velocidad de la fase y a
            // cero conserva el 75 %: la pelea se vuelve una carrera que el jugador puede ganar. La
            // compensacion es el dano (ver `WardenRules#damageScale`), no el paso. (o_o)
            float health = warden.getMaxHealth() > 0.0F
                    ? warden.getHealth() / warden.getMaxHealth() : 1.0F;
            speed.setBaseValue(base * WardenRules.speedScale(health));
        }
    }

    /**
     * Un Warden cargado del disco: si la vida maxima cambio (config o version anterior), se
     * actualiza **conservando la fraccion**. No resetea el estado ni lo cura. (o_o)
     *
     * <p>Sin esto, el Warden de un mundo ya guardado se quedaba con la vida con la que nacio: el
     * `onJoin` de spawn solo corre para entidades nuevas, y un jefe que ya existia nunca veria el
     * cambio de config. La fraccion se guarda antes de tocar el atributo porque el atributo
     * clampea la vida actual al maximo nuevo. (o_o)</p>
     */
    public static void migrateHealth(Warden warden) {
        WardenPhase phase = WardenStore.phase(warden);
        // **El que se guardo a mitad de excavacion vuelve al mundo, con el rework apagado incluido.**
        // `invisible`/`invulnerable`/`noAi` viajan en el NBT. Si el estado dice que no esta
        // excavando se restauran en el acto; si dice que si y no tiene plazo (un guardado viejo) se
        // le cobra uno para que el perro guardian lo saque. (o_o)
        if (phase.digging()) {
            if (WardenStore.earthUntil(warden) == 0L) {
                WardenStore.setEarthUntil(warden,
                        warden.level().getGameTime() + WardenDig.DIG_DEADLINE_TICKS);
            }
        } else {
            setUnderground(warden, false);
            WardenStore.setEarthUntil(warden, 0L);
        }
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return;
        }
        // **La velocidad tambien se migra, y no depende de la vida.** Un jefe guardado con el mundo
        // trae la velocidad con la que nacio; sin esto, el mundo de siempre seguiria con el jefe
        // rapido y la config nueva no haria nada en el. Se pregunta la FASE, porque la pelea tiene
        // su propio numero. (o_o)
        applySpeed(warden, tuning, phase);
        var health = warden.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
        float oldMax = warden.getMaxHealth();
        if (health == null || oldMax <= 0.0F
                || Math.abs(oldMax - tuning.maxHealth()) <= 0.01F) {
            return;
        }
        float ratio = Math.max(0.0F, Math.min(1.0F, warden.getHealth() / oldMax));
        health.setBaseValue(tuning.maxHealth());
        warden.setHealth(ratio * warden.getMaxHealth());
    }

    /** Un paso del reloj del Warden. (o_o) */
    public static void tick(ServerLevel level, Warden warden) {
        WardenPhase phase = WardenStore.phase(warden);
        // **Antes que la config, la muerte y las poses: nadie se queda bajo tierra.** El plazo se
        // cobro al empezar a hundirse y viaja en el NBT; si el tramo se pierde, el chunk se guarda
        // o una pose de vanilla tapa el tick, esto lo saca igual. Se mira el plazo SOLO: si quedo
        // puesto y vencio, la excavacion no termino, diga lo que diga la fase. (o_o)
        if (WardenDig.earthExpired(WardenStore.earthUntil(warden), level.getGameTime())) {
            rescueFromTheGround(level, warden, phase);
            return;
        }
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return;
        }
        if (warden.tickCount % 100 == 0) {
            // Si el mixin del olfato no se aplico (otro mod toco el sensor), avisa una vez y sigue
            // con el olfato de vanilla: nunca se cae por incompatibilidad. (o_o)
            WardenCompat.reportIfMissing();
        }
        // **Un Warden muerto ya no pelea: su cadaver es un show.** El requiem se tickea antes que
        // nada porque el cuerpo sigue existiendo cuatro segundos mas (el mixin congela su
        // `deathTime`); sin esta puerta el motor le seguiria eligiendo ataques a un difunto. (o_o)
        if (WardenDeath.tick(level, warden)) {
            return;
        }
        // **La entrada y la salida de la tierra mandan sobre el combate.** Mientras el jefe emerge o
        // se entierra, el motor no elige ataques ni mueve nada: solo corre el reloj que saca la pose.
        // (o_o)
        if (tickEarth(level, warden)) {
            return;
        }
        phase = WardenStore.phase(warden);
        RandomSource random = warden.getRandom();

        // Los tres relojes bajan siempre; el que se usa lo vuelve a subir. (o_o)
        phase = phase.withCooldowns(phase.summonCooldown() - 1,
                phase.sensorCooldown() - 1, phase.poiCooldown() - 1);

        // **Las poses de vanilla mandan mientras duran.** El spawn (`EMERGING`, 6,7 s) y la retirada
        // (`DIGGING`, 5 s) son animaciones del juego base que no se pueden cortar desde el servidor:
        // si el motor empuja navegacion, objetivo o ataques en el medio, el cuerpo se mueve con la
        // animacion puesta. Nuestra excavacion ya no usa estas poses (tiene clips propios), asi que
        // verlas aca significa que es vanilla trabajando. (o_o)
        if (warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.DIGGING)) {
            WardenStore.setPhase(warden, phase);
            return;
        }

        // **El aggro ya no decae solo.** Decae en la fase de escondite y solo cuando la gracia se
        // agoto (ver `tickHiding`): la presencia del tipo lo sostiene. (o_o)

        if (warden.tickCount % INFECT_INTERVAL == 0 && tuning.infectTrail()) {
            WardenHorde.infectTrail(level, warden, random);
        }

        // **El que ya estaba tambien cambia de bando.** Cada pocos ticks el Warden recluta un mob
        // hostil que tenga al lado; la horda se llena de caras conocidas y no solo de invocaciones.
        // (o_o)
        if (tuning.infectMobs() && warden.tickCount % tuning.infectMobsInterval() == 0) {
            WardenHorde.infectMobs(level, warden, random, tuning.infectMobsRadius(), phase.hiding());
        }

        if (phase.hiding()) {
            phase = tickHiding(level, warden, tuning, phase, random);
        } else if (phase.exposed()) {
            // Expuesto: no ataca, y el reloj corre hacia que vuelva a levantarse. (o_o)
            clearAttackTarget(warden);
            phase = phase.withExposed(phase.exposedTicks() - 1);
        } else if (phase.boss()) {
            phase = tickBoss(level, warden, tuning, phase, random);
        }

        // **Los que no son suyos huyen.** La presencia del Warden no solo recluta: despeja. Cada
        // `fleeInterval` ticks se les ordena alejarse, no cada tick (re-pathear a todos cada tick
        // es una bomba de CPU para el mismo resultado). (o_o)
        if (tuning.fleeRadius() > 0.0D && warden.tickCount % tuning.fleeInterval() == 0) {
            scareTheLiving(level, warden, tuning);
        }
        // **Los illagers y los golems no entran en la huida generica.** El grupo sano de illagers
        // planta cara y el debil huye en el acto; los golems de hierro no huyen nunca. (o_o)
        if (warden.tickCount % ILLAGER_TICK_INTERVAL == 0) {
            WardenIllagers.tick(level, warden, tuning);
        }

        if (phase.boss()) {
            // **Idempotente y por rango.** Ademas de refrescar la vida, crea la barra si el Warden
            // venia de un guardado en fase 2 y agrega/saca jugadores por distancia.
            // `ServerBossEvent` deduplica, asi que por tick no manda nada. (o_o)
            var bossBarTuning = ServerConfig.bossTuning();
            WardenBossBar.show(level, warden, bossBarTuning.barShowRange(),
                    bossBarTuning.barHideRange());
        }

        WardenStore.setPhase(warden, phase);
    }

    private static WardenPhase tickHiding(ServerLevel level, Warden warden, WardenTuning tuning,
                                          WardenPhase phase, RandomSource random) {
        // **Una excavacion en curso manda sobre la caza.** El mob puede morir o alejarse a mitad
        // del viaje: la excavacion se termina igual, saliendo en el punto congelado si ya no hay
        // objetivo. (o_o)
        if (phase.digging()) {
            return tickDig(level, warden, tuning, phase, warden.getTarget());
        }
        // **Sin actividad de ningun tipo, el jefe se retira como el de vanilla.** El playtest
        // encontro que al cerrarse la fase 2 el jefe seguia plantado mirando a una camara vacia: el
        // motor le daba destinos aunque no hubiera nadie. Ahora, sin aggro de jugador, sin aggro de
        // mob y sin un jugador vivo en el rango, corre una gracia; si nadie aparece, se va. Si un
        // jugador vuelve, la gracia se borra y el muestreo retoma solo. (o_o)
        Player nearby = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(),
                tuning.aggroRange(), WardenEngine::livingTarget);
        if (nearby != null) {
            if (WardenStore.leaveUntil(warden) != 0L) {
                WardenStore.setLeaveUntil(warden, 0L);
            }
        } else if (phase.aggro() <= 0 && phase.mobAggro() <= 0) {
            long now = level.getGameTime();
            long deadline = WardenStore.leaveUntil(warden);
            if (deadline == 0L) {
                WardenStore.setLeaveUntil(warden, now + LEAVE_GRACE_TICKS);
                return phase;
            }
            if (now < deadline) {
                return phase;
            }
            WardenStore.setLeaveUntil(warden, 0L);
            startRetreat(level, warden, tuning);
            return phase;
        }
        // **El aggro tipado se muestrea una vez por segundo.** Dos medidores independientes: el de
        // jugador (solo por ruido o por dano del jugador, NUNCA por presencia quieta) y el de mob
        // (los no-sculk que el Warden detecta). Cada uno tiene su gracia y su sangrado. (o_o)
        if (warden.tickCount % RUMOR_INTERVAL == 0) {
            phase = sampleTypedAggro(level, warden, tuning, phase);
        }

        // **El sangrado, solo cuando la gracia se agoto.** Mientras el jugador este encima (o haciendo
        // ruido), el reloj no baja y el medidor no decae; cuando se aleja y se calla, la gracia
        // corre y despues el medidor sangra. Estar lejos ya no lo sostiene. (o_o)
        if (warden.tickCount % DECAY_INTERVAL == 0) {
            // **El de jugador lo sangra la tabla en el muestreo**, con el agregado y su gracia.
            // Aca solo queda el de mobs, que no pasa por la tabla. (o_o)
            if (phase.mobAggro() > 0 && phase.mobCalm() <= 0) {
                // **El de mobs sangra al doble.** La caza de mobs no es una pelea de jefe y no
                // puede quedarse pegada al tope: antes bajaba 1 punto cada medio segundo y, como
                // la gracia se refrescaba con cualquier presa lejana, en la practica nunca bajaba.
                // (o_o)
                phase = phase.withMobAggro(WardenRules.decayAggro(phase.mobAggro(),
                        tuning.aggroDecay() * 2));
            }
        }

        if (phase.summonCooldown() <= 0) {
            WardenHorde.trySpawn(level, warden, random, true);
            phase = phase.withCooldowns(randomBetween(random, tuning.summonMinTicks(),
                    tuning.summonMaxTicks()), phase.sensorCooldown(), phase.poiCooldown());
        }

        if (phase.sensorCooldown() <= 0) {
            WardenHorde.seedSensor(level, warden, random);
            phase = phase.withCooldowns(phase.summonCooldown(),
                    randomBetween(random, tuning.sensorMinTicks(), tuning.sensorMaxTicks()),
                    phase.poiCooldown());
        }

        if (phase.poiCooldown() <= 0 && warden.getTarget() == null) {
            // **La primera pista es muy certera; las demas siguen el aggro**: con poco aggro
            // caen lejos y espaciadas, y a mas aggro se acercan y se repiten mas seguido. (o_o)
            boolean firstHint = !WardenStore.firstHintDone(warden);
            steerToInterest(level, warden, tuning, phase.aggro(), random, firstHint);
            WardenStore.setFirstHintDone(warden, true);
            phase = phase.withCooldowns(phase.summonCooldown(), phase.sensorCooldown(),
                    WardenRules.poiInterval(phase.aggro()));
        }

        // **A quien persigue en el escondite.** Con aggro de mob caza la CLASE no-sculk: apunta al
        // mob mas cercano y, cuando muere, pasa a otro -- no se fija en uno solo. Sin aggro de mob
        // no persigue a nadie. Y en la fase 1 NUNCA persigue a un jugador: si la memoria apunta a
        // un jugador (vanilla lo puede fijar por vibracion), se borra en el mismo tick. El escaneo
        // de presas va una vez por segundo, no por tick. (o_o)
        // **La caza de mobs corre con `mobAggro` aunque el jugador haga ruido.** El aggro de
        // jugador domina en la fase de jefe (abre la pelea y la tabla elige entre todos); en el
        // escondite el de mob es lo unico que puede ponerse a perseguir a un cuerpo. (o_o)
        if (phase.mobAggro() > 0) {
            LivingEntity current = warden.getBrain()
                    .getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
            boolean mobTarget = current != null && current.isAlive()
                    && !(current instanceof Player) && !WardenStore.infested(current)
                    && !(current instanceof Warden);
            boolean flying = mobTarget && current instanceof Mob currentMob
                    && WardenHorde.isFlying(currentMob);
            if (!mobTarget) {
                clearAttackTarget(warden);
                phase = cancelHuntAttack(warden, phase);
                if (warden.tickCount % RUMOR_INTERVAL == 0) {
                    // **Solo se elige presa a 30 bloques o menos** (`MOB_CHASE_RADIUS`). (o_o)
                    Mob prey = WardenHorde.nearestPrey(level, warden, MOB_CHASE_RADIUS);
                    if (prey != null) {
                        focus(warden, prey);
                    }
                }
            } else if (warden.distanceTo(current) > (flying
                    ? WardenHorde.FLYING_PREY_RADIUS : MOB_CHASE_RADIUS)) {
                // **A 30+ bloques (u 8 si vuela) deja de perseguir y empieza a calmarse.** El
                // muestreo ya no cuenta a ese mob (mismo radio), asi que la gracia se agota y el
                // medidor baja. (o_o)
                clearAttackTarget(warden);
                phase = cancelHuntAttack(warden, phase);
                phase = phase.withTimers(phase.playerCalm(), 0, phase.evade());
            } else {
                if (warden.tickCount % RUMOR_INTERVAL == 0) {
                    // **Refrescar la furia del objetivo cada segundo.** La furia vanilla baja 1/tick:
                    // a los 21 ticks caia de 80 y `StopAttackingIfTargetInvalid` borraba el target,
                    // abriendo el hueco donde el cerebro disparaba el rugido. `focus` con el mismo
                    // objetivo solo sube la furia, no suena ni cambia nada. (o_o)
                    focus(warden, current);
                }
                // **Mientras un ataque a distancia corre, no se mide la excavacion.** El cuerpo
                // esta plantado por la telegrafia, asi que contar "no se mueve" como atasco
                // disparaba una excavacion en medio del ataque y dejaba los dos relojes vivos.
                // **Y por un mob volador no se excava**: no hay tunel que lo alcance. (o_o)
                if (phase.attack().isNone() && !flying) {
                    // **El mob tambien se persigue excavando y se castiga a distancia.** El
                    // camino del boss no corre en el escondite; estas dos piezas le dan las mismas
                    // armas para alcanzar a una presa que se le escapa o se atrinchera. (o_o)
                    phase = trackApproach(level, warden, phase, current);
                    phase = tickDig(level, warden, tuning, phase, current);
                    if (phase.digging()) {
                        return phase;
                    }
                }
                phase = tickMobHunt(level, warden, tuning, phase, current, random);
            }
        } else {
            clearAttackTarget(warden);
            phase = cancelHuntAttack(warden, phase);
        }

        // **El aggro de jugador al tope abre la pelea de jefe.** El de mob NUNCA la abre: por eso
        // la musica de jefe solo puede sonar con una amenaza de jugador. (o_o)
        if (phase.aggro() >= WardenRules.AGGRO_MAX) {
            // **La apertura: gruñido grave, temblor, rugido animado y un segundo de quietud.** El
            // primer ataque ya no sale en el mismo tick: el jugador que se gano un jefe tiene que
            // poder leer que la cosa cambio antes de que le peguen. Ver {@link WardenAwaken}. (o_o)
            phase = phase.withStage(WardenStage.BOSS)
                    .withAttack(WardenAttack.NONE, 0)
                    .withTimers(phase.playerCalm(), phase.mobCalm(), 0)
                    // La gracia de la excavacion viaja en su enfriamiento: un reloj mas de los
                    // cuatro que ya tiene, sin campo nuevo en el estado. (o_o)
                    .withDigReset(WardenDig.OPENING_GRACE_TICKS);
            // **El "no llego" del escondite no puede sobrevivir a la apertura.** Un fallo viejo
            // haria que el jefe excavara apenas termina la gracia aunque el jugador este a tiro.
            // (o_o)
            warden.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            // **Y la velocidad de la fase 2**, que es un 30 % mas que la del escondite.
            applySpeed(warden, tuning, phase);
            WardenStore.setHoldUntil(warden, level.getGameTime() + WardenAwaken.HOLD_TICKS);
            awaken(level, warden);
            LOG.info("[warden] fase 2: el aggro llego al tope");
            sendMusicState(warden, WardenMusicPayload.BOSS);
            // **El corazon vuelve al reloj de vanilla.** En la pelea el que late es el jefe y su
            // furia es la de la fase 2: nuestro medidor ya no dice nada. (o_o)
            sendAggro(warden, WardenAggroPayload.VANILLA);
            var openingBarTuning = ServerConfig.bossTuning();
            WardenBossBar.show(level, warden, openingBarTuning.barShowRange(),
                    openingBarTuning.barHideRange());
            return phase;
        }
        // **El latido, una vez por muestreo y con el medidor ya actualizado.** Es la unica lectura
        // que tiene el jugador del aggro: no hay barra, hay un corazon que se acelera. (o_o)
        if (warden.tickCount % RUMOR_INTERVAL == 0) {
            sendAggro(warden, phase.aggro());
        }
        return phase;
    }

    /** Manda el aggro de la fase 1 a los que trackean al Warden, para el latido del cliente. (o_o) */
    private static void sendAggro(Warden warden, int aggro) {
        CombatPackets.sendToPlayersTrackingEntity(warden,
                new WardenAggroPayload(warden.getId(), aggro));
    }

    /**
     * La ceremonia de apertura de la fase 2: <b>lo que el jugador ve, oye y siente</b>. (o_o)
     *
     * <p><b>Tres sentidos y un solo hecho.</b> El rugido va dos veces y las dos grave -- el de
     * vanilla a 0,55 (el tono mas bajo del kit) y el gruñido de enojo a 0,75 encima, para que no sea
     * una capa sola. El temblor de explosion alcanza cuarenta bloques: se siente antes de verse y
     * distingue esta apertura del grito de la horda, que no tiembla. Y el clip termina en un envion
     * hacia adelante en vez de volver a neutral. (o_o)</p>
     */
    private static void awaken(ServerLevel level, Warden warden) {
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ROAR,
                SoundSource.HOSTILE, 4.0F, WardenAwaken.ROAR_PITCH);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ANGRY,
                SoundSource.HOSTILE, 3.0F, WardenAwaken.GROWL_PITCH);
        Shake.around(level, warden.getX(), warden.getY() + 1.0D, warden.getZ(),
                ShakeKind.EXPLOSION);
        EntityAnimations.play(warden, WardenAnimationIds.AWAKEN, WardenAwaken.CLIP_TICKS);
        if (ServerConfig.particles()) {
            Vec3 chest = new Vec3(warden.getX(), warden.getY() + 1.4D, warden.getZ());
            level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 40,
                    0.6D, 0.6D, 0.6D, 0.03D);
        }
    }

    /**
     * La quietud de la apertura: <b>plantado, mirando al jugador</b>. (o_o)
     *
     * <p>La navegacion se frena cada tick y el destino de caminata del brain se borra, igual que
     * durante la excavacion; lo unico agregado es la mirada. El resultado es el segundo que el
     * jugador necesita para entender que la pelea cambio de fase. (o_o)</p>
     */
    private static void holdStill(Warden warden, LivingEntity target) {
        warden.getNavigation().stop();
        warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        warden.setDeltaMovement(0.0D, warden.getDeltaMovement().y, 0.0D);
        if (target != null) {
            warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
    }

    /**
     * Un muestreo del aggro tipado: quien esta cerca, cuanto ruido hace y como van las gracias.
     * (o_o)
     *
     * <p><b>El ruido del jugador es lo unico que sube su medidor.</b> Se mira la velocidad
     * horizontal, el sprint y el brazo en movimiento; un jugador quieto, aunque este a dos bloques,
     * no suma nada. Los sensores de sculk que siembra el Warden cuentan como actividad de CRIATURAS
     * (mob), no del jugador, para no reintroducir el aggro sin ruido. (o_o)</p>
     */
    private static WardenPhase sampleTypedAggro(ServerLevel level, Warden warden,
                                                WardenTuning tuning, WardenPhase phase) {
        double sustain = tuning.aggroRange();
        double hearing = Math.max(tuning.hearingBlocks(), sustain);
        double hearingSqr = tuning.hearingBlocks() * tuning.hearingBlocks();
        // **La presion es corta a proposito.** Sostener el medidor es "esta encima" (o hace
        // ruido), no "esta en el mismo bioma": la presencia a treinta bloques recargaba la gracia
        // para siempre y el aggro no bajaba nunca, que fue el bug del playtest. (o_o)
        double pressSqr = tuning.aggroPressBlocks() * tuning.aggroPressBlocks();
        long now = level.getGameTime();

        boolean held = false;
        List<Player> noisy = new java.util.ArrayList<>();
        for (Player player : level.getEntitiesOfClass(Player.class,
                warden.getBoundingBox().inflate(hearing), WardenEngine::attackable)) {
            double distanceSqr = warden.distanceToSqr(player);
            boolean noise = distanceSqr <= hearingSqr && isNoisy(player);
            if (noise) {
                noisy.add(player);
            }
            // **A menos de 1.5 bloques el Warden siente el paso propio del jugador**, y el medidor
            // sube de golpe. El input viene del cliente: rotar la camara no cuenta, y un empujon
            // ajeno tampoco. (o_o)
            if (WardenRules.feelsMovement(distanceSqr, WardenMoveInput.selfMoving(player))) {
                com.cortes.combat.boss.BossTargeting.gainPlayerThreat(warden, player,
                        WardenRules.FEEL_MOVE_THREAT, now);
            }
            if (distanceSqr <= pressSqr || noise) {
                held = true;
            }
        }

        // **El de mobs solo cuenta lo que esta a 30 bloques o menos.** Contar el radio de cincuenta
        // del aggro de jugador hacia que cualquier mob lejano refrescara la gracia y sumara cada
        // segundo aunque el Warden no pudiera alcanzarlo: el medidor de mobs no bajaba nunca. (o_o)
        int prey = WardenHorde.countPrey(level, warden, Math.min(sustain, MOB_CHASE_RADIUS));
        Cue cue = warden.tickCount % SENSOR_SCAN_INTERVAL == 0
                ? scanSensors(level, warden)
                : Cue.NONE;

        // **El medidor de jugador sale del agregado de la tabla**, no de la suma de ruidos: ocho
        // jugadores ya no llenan la barra ocho veces mas rapido, y el que pega pesa. (o_o)
        double aggregate = com.cortes.combat.boss.BossTargeting.update(level, warden,
                ServerConfig.bossTuning(), noisy, !held && phase.playerCalm() <= 0, now,
                WardenEngine::ignoreForTargeting);
        int aggro = Math.max(0, Math.min(WardenRules.AGGRO_MAX, (int) Math.round(aggregate)));
        int mobAggro = phase.mobAggro();
        if (prey > 0) {
            mobAggro = WardenRules.addAggro(mobAggro, tuning.aggroPerRumor() * Math.min(prey, 3));
        }
        // **Un sensor disparado sigue siendo actividad de CRIATURA.** Sumarle aggro de jugador
        // seria volver al bug de "aggro sin oido": el propio Warden camina sobre su red y se
        // abriria la pelea solo. Lo que gana es la otra mitad, la que faltaba: **sabe DONDE**, y
        // camina hacia el bloque que sono. (o_o)
        if (cue.found()) {
            mobAggro = WardenRules.addAggro(mobAggro,
                    tuning.aggroPerSensorBreak() * Math.min(cue.count(), SENSOR_MAX_AT_ONCE));
            // La navegacion directa es lo que ya usa el punto de interes del escondite; el brain no
            // la pisa mientras no tenga objetivo. En la fase 2 el objetivo manda, y esto se saltea.
            // (o_o)
            if (warden.getTarget() == null) {
                Vec3 at = Vec3.atBottomCenterOf(cue.at());
                // **El paseo hacia lo que escucha, +40 %**: 0.9 -> 1.26 sobre el atributo. (o_o)
                warden.getNavigation().moveTo(at.x, at.y, at.z, PRE_AGGRO_SPEED);
                warden.getLookControl().setLookAt(at.x, at.y + 1.0D, at.z, 30.0F, 30.0F);
            }
        }

        // **Un sensor es actividad de ENTIDAD, siempre.** Lo dispara un mob que camina, un objeto
        // arrojado al piso o el propio jefe, y ninguna de esas cosas es el ruido del jugador: por
        // eso no sostiene SU gracia. Es la pieza que hace de las piedras y los objetos arrojados un
        // senuelo: el jefe va a mirar el ruido, y el medidor de jugador sigue bajando. (o_o)
        int playerCalm = phase.playerCalm();
        int mobCalm = phase.mobCalm();
        int evade = phase.evade();
        if (held) {
            playerCalm = tuning.aggroCalmTicks();
            evade = 0;
        } else {
            playerCalm = Math.max(0, playerCalm - RUMOR_INTERVAL);
            if (aggro > 0) {
                evade += RUMOR_INTERVAL;
            }
        }
        mobCalm = prey > 0 ? tuning.aggroCalmTicks() : Math.max(0, mobCalm - RUMOR_INTERVAL);

        // El tope duro de evasion: un jugador que merodea el borde sin comprometerse pierde el
        // aggro a los dos minutos, aunque la gracia se haya recargado. (o_o)
        if (tuning.aggroEvadeTicks() > 0 && evade >= tuning.aggroEvadeTicks()) {
            // **El que merodea sin comprometerse pierde la tabla**, no solo el medidor. (o_o)
            com.cortes.combat.boss.BossTargeting.clearPlayers(warden);
            aggro = 0;
            evade = 0;
            playerCalm = tuning.aggroCalmTicks();
        }

        return phase.withAggro(aggro).withMobAggro(mobAggro)
                .withTimers(playerCalm, mobCalm, evade);
    }

    /**
     * Si el jugador "hace ruido": <b>camina o sprinta</b>. (o_o)
     *
     * <p><b>El brazo en movimiento NO cuenta.</b> {@code swinging} se prende al atacar, pero tambien
     * al lanzar una bola de nieve, un huevo o una perla: el ruido de un objeto arrojado tiene que
     * servir para DISTRAER al jefe, no para delatarte. Lo unico que sube el medidor de jugador es el
     * ruido del propio cuerpo, y el golpe que aterriza tiene su propia puerta (el dano, que abre la
     * fase 2). Los sonidos de entidades y objetos no tocan este medidor: alimentan el de mobs. (o_o)</p>
     */
    private static boolean isNoisy(Player player) {
        return player.isSprinting()
                || player.getDeltaMovement().horizontalDistanceSqr() > MOVE_NOISE_SQR;
    }

    /** Avisa a los que trackean al Warden que su musica cambio. (o_o) */
    private static void sendMusicState(Warden warden, int state) {
        CombatPackets.sendToPlayersTrackingEntity(warden,
                new WardenMusicPayload(warden.getId(), state));
    }

    /**
     * Un tick de la fase 2: el reloj del ataque, su disparo y el descanso entre uno y otro. (o_o)
     *
     * <p><b>{@code attackTicks} es DOS relojes con el mismo campo.</b> Con un ataque en curso es lo
     * que le queda a ese ataque; con {@link WardenAttack#NONE} es el descanso antes de elegir el
     * proximo. Son excluyentes (nunca hay ataque y descanso a la vez) y compartir el campo evita un
     * componente mas en el record, que se serializa y se lee en las dos patas. (o_o)</p>
     */
    private static WardenPhase tickBoss(ServerLevel level, Warden warden, WardenTuning tuning,
                                        WardenPhase phase, RandomSource random) {
        LivingEntity target = warden.getTarget();
        // **Un jefe metido en el piso no pega.** Las habilidades y el golpe basico piden suelo
        // firme: el unico momento en que el cuerpo esta dentro de la tierra es la excavacion, y ahi
        // el tick ya devolvio antes; esto cierra el resto (caer, salir de un bloque, empujones) y
        // es la otra mitad de la regla "solo ataca fuera de la tierra". (o_o)
        boolean grounded = warden.onGround();
        // **La pelea se limpia sola cuando ya no queda nadie.** `evade` mide lo mismo que en el
        // escondite -- ticks sin un jugador cerca -- y aca cuenta solo jugadores VIVOS y atacables:
        // un cadaver o un creativo no sostienen una pelea de jefe. Al llegar a la gracia, todo
        // vuelve a cero y la musica baja a calma; sin esto la fase 2 era terminal y el mundo se
        // quedaba con un jefe enojado para siempre. (o_o)
        if (tuning.bossClearTicks() > 0) {
            Player near = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(),
                    tuning.aggroRange(), WardenEngine::livingTarget);
            int evade = near != null ? 0 : phase.evade() + 1;
            if (evade >= tuning.bossClearTicks()) {
                return clearBoss(level, warden, phase, tuning);
            }
            if (evade != phase.evade()) {
                phase = phase.withTimers(phase.playerCalm(), phase.mobCalm(), evade);
            }
        }
        // **La excavacion manda sobre TODO lo demas.** El tick de la excavacion vivia dentro de la
        // rama de "no hay ataque", y cualquier salida temprana (objetivo creativo, objetivo nulo,
        // quietud de apertura) lo salteaba: el jefe se hundia y se quedaba bajo tierra con la
        // entidad viva y pegando. Ahora, si el estado dice que esta excavando, se tickea y se
        // devuelve antes de resolver objetivo, ataque o quietud. (o_o)
        if (phase.digging()) {
            return tickDig(level, warden, tuning, phase, target);
        }
        // Un jugador que pasa a creativo deja de ser objetivo tambien para el jefe: la memoria del
        // brain la escribio vanilla antes de que cambiara el modo. (o_o)
        if (target != null && (!target.isAlive() || !attackable(target))) {
            clearAttackTarget(warden);
            return phase.withAttack(WardenAttack.NONE, OUT_OF_RANGE_RETRY_TICKS);
        }
        // **El target lo elige la tabla de amenaza, no la cercania.** Se reevalua en el muestreo
        // (1 s) y entre medio se respeta el lock; el brain sigue el que ya tiene. Si la tabla esta
        // vacia (un guardado viejo), cae al mas cercano para que la pelea no quede muda. (o_o)
        var bossTuning = ServerConfig.bossTuning();
        if (warden.tickCount % bossTuning.scanInterval() == 0) {
            long now = level.getGameTime();
            com.cortes.combat.boss.BossTargeting.update(level, warden, bossTuning, List.of(), true,
                    now, WardenEngine::ignoreForTargeting);
            LivingEntity chosen = com.cortes.combat.boss.BossTargeting.choose(level, warden,
                    bossTuning, now);
            if (chosen != null) {
                focus(warden, chosen);
                target = chosen;
            } else if (target == null) {
                Player nearest = level.getNearestPlayer(warden.getX(), warden.getY(),
                        warden.getZ(), tuning.aggroRange(), WardenEngine::attackable);
                if (nearest != null) {
                    focus(warden, nearest);
                    target = nearest;
                }
            }
        } else if (target == null) {
            // **El primer tick no espera al muestreo**: sin objetivo, la pelea no arranca. (o_o)
            Player nearest = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(),
                    tuning.aggroRange(), WardenEngine::attackable);
            if (nearest != null) {
                focus(warden, nearest);
                target = nearest;
            }
        }
        // **La medida de la excavacion corre TODOS los ticks.** Si se muestreara solo en el
        // descanso entre ataques, la ventana de cinco segundos tendria agujeros y "da vueltas sin
        // llegar" no se veria. (o_o)
        phase = trackApproach(level, warden, phase, target);
        WardenAttack attack = phase.attack();

        // **Un ataque en vuelo se cancela si el objetivo desaparece.** Pasar a creativo, morir o
        // desconectarse a mitad del aviso deja el brain sin `ATTACK_TARGET`; el motor llegaba a
        // `fire`/`active` con `null` y la lanza reventaba midiendo la distancia. Cancelar aca
        // cierra la puerta para todas las habilidades de una vez. (o_o)
        if (!attack.isNone() && target == null) {
            return phase.withAttack(WardenAttack.NONE, OUT_OF_RANGE_RETRY_TICKS);
        }

        // **La quietud de la apertura manda sobre todo lo demas.** Ya con el objetivo resuelto
        // (arriba), el Warden se planta y lo mira: no elige ataque, no golpea, no excava y no
        // camina. Es el segundo que el jugador tiene para leer que la fase cambio. (o_o)
        if (WardenAwaken.holding(level.getGameTime(), WardenStore.holdUntil(warden))) {
            holdStill(warden, target);
            return phase;
        }

        if (attack.isNone()) {
            // **La excavacion se mide en todo el tiempo sin ataque, tambien durante el descanso.**
            // Antes se apagaba mientras el Warden esperaba la proxima habilidad, y un jefe que
            // ataca a alguien inalcanzable pasa la vida en ese descanso: nunca excavaba. El
            // contador ahora mide "no se mueve", que es justo el caso. (o_o)
            phase = tickDig(level, warden, tuning, phase, target);
            if (phase.digging()) {
                return phase;
            }
            // **El golpe basico, en el lugar del melee de vanilla.** El reloj baja siempre, pero el
            // golpe solo sale cuando no hay descanso ni apertura: la pausa de una habilidad es del
            // ataque que acaba de hacer, no una ventana para pegar gratis. (o_o)
            phase = phase.withMeleeCooldown(Math.max(0, phase.meleeCooldown() - 1));
            if (phase.attackTicks() > 0) {
                return phase.withAttack(WardenAttack.NONE, phase.attackTicks() - 1);
            }
            if (phase.meleeCooldown() == 0 && grounded && target != null && target.isAlive()
                    && warden.distanceTo(target) <= WardenAttacks.MAUL_REACH
                    && warden.hasLineOfSight(target)) {
                WardenAttacks.maul(level, warden, target, tuning);
                return phase.withMeleeCooldown(tuning.meleeCooldownTicks());
            }
            if (target == null) {
                return phase;
            }
            double distance = warden.distanceTo(target);
            float ratio = healthRatio(warden);
            long now = level.getGameTime();
            int available = availableMask(warden, now);
            if (!grounded || !WardenRules.canAttack(ratio, distance, tuning, available)) {
                // Fuera de la ventana de enganche, o todas las habilidades enfriando: el Warden
                // camina (la IA de vanilla lo hace sola) y vuelve a preguntar enseguida. (o_o)
                return phase.withAttack(WardenAttack.NONE, OUT_OF_RANGE_RETRY_TICKS);
            }
            WardenAttack next = WardenRules.pickAttack(ratio, distance, random.nextInt(100), tuning,
                    available);
            if (next.isNone()) {
                return phase.withAttack(WardenAttack.NONE, BOSS_OPENING_TICKS);
            }
            WardenStore.markAbilityUsed(warden, next, now);
            WardenAttacks.telegraph(level, warden, next);
            LOG.debug("[warden] ataque: {} (entidad {}) a {} bloques (vida {}%)", next, warden.getId(),
                    Math.round(distance), Math.round(ratio * 100.0F));
            return phase.withAttack(next, next.totalTicks());
        }

        int remaining = phase.attackTicks() - 1;
        int elapsed = attack.totalTicks() - remaining;
        boolean inActiveWindow = elapsed >= attack.telegraphTicks()
                && elapsed < attack.telegraphTicks() + attack.activeTicks();

        // El aviso viaja mientras la telegrafia corre, cada pocos ticks: el cliente lo temporiza
        // solo y el refresco es la verdad completa si uno se pierde. (o_o)
        if (elapsed <= attack.telegraphTicks() && elapsed % TELL_INTERVAL == 0) {
            WardenAttacks.sendTell(level, warden, attack, attack.telegraphTicks() - elapsed);
        }

        // **La embestida ya no se corta contra la pared: rompe lo que tiene adelante.** Lo que
        // queda es el final del tramo, que siempre la cobra como "mucho mas cansancio": el jefe
        // termina expuesto igual que despues de gastar la fatiga. (o_o)
        if (elapsed == attack.telegraphTicks()) {
            int mind = WardenAttacks.fire(level, warden, target, attack, tuning);
            if (mind > 0) {
                // **El coste de atrapar a alguien: caminar muy lento.** El control tira del jugador
                // hacia el Warden, asi que el Warden paga la otra mitad: mientras dura el control se
                // mueve a paso de tortuga y el jugador puede resistirse sin que lo alcance. El
                // efecto se aplica UNA vez y expira solo; no hace falta un reloj en la fase. (o_o)
                warden.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, mind,
                        tuning.mindSlowness(), false, false, false));
            }
            // **El grito se paga con agotamiento, y no es un tramo de la tabla.** Es el mismo
            // estado de fase que deja la fatiga ("expuesto"): no ataca, no contraataca y se queda
            // clavado donde grito. Por eso el reloj del ataque se corta aca mismo y el castigo lo
            // cobra el agotamiento, que se lee en el cuerpo y en la musica. (o_o)
            if (attack == WardenAttack.HORDE_CALL && tuning.hordeExhaustTicks() > 0) {
                WardenAttacks.exhaust(level, warden, tuning.hordeExhaustTicks());
                LOG.info("[warden] grito de horda: agotado {} ticks",
                        tuning.hordeExhaustTicks());
                return phase.withAttack(WardenAttack.NONE, 0)
                        .withExposed(tuning.hordeExhaustTicks());
            }
        }
        if (inActiveWindow
                && WardenAttacks.active(level, warden, target, attack, tuning, elapsed)) {
            return phase.withAttack(WardenAttack.NONE, WardenRules.attackCooldown(healthRatio(warden), tuning));
        }

        // **El agotamiento de la embestida.** Se cobra al terminar el tramo, no al chocar: el jefe
        // pasa de largo y se queda sin aire, y esa es toda la contra del ataque. (o_o)
        if (remaining <= 0) {
            if (attack == WardenAttack.CHARGE && tuning.exposedTicks() > 0) {
                WardenAttacks.exhaust(level, warden, tuning.exposedTicks());
                LOG.info("[warden] embestida terminada: expuesto {} ticks", tuning.exposedTicks());
                return phase.withAttack(WardenAttack.NONE, 0)
                        .withExposed(tuning.exposedTicks());
            }
            return phase.withAttack(WardenAttack.NONE, WardenRules.attackCooldown(healthRatio(warden), tuning));
        }
        return phase.withAttack(attack, remaining);
    }

    /** Un jugador que puede sostener una pelea de jefe: ni creativo, ni espectador, ni muerto. (o_o) */
    private static boolean livingTarget(Entity entity) {
        return entity instanceof Player player && attackable(player) && player.isAlive();
    }

    /**
     * Vuelve al escondite cuando la pelea se quedo sin gente. (o_o)
     *
     * <p><b>El estado de jefe era terminal.</b> Una vez abierta la fase 2 no habia vuelta: los
     * jugadores morian o se iban y el Warden seguia enojado, con la musica de jefe y sin objetivo.
     * Esta es la salida, y vuelve TODO a cero: aggro, fatiga, exposicion, ataque y excavacion. La
     * gracia de {@code bossClearTicks} evita que un kite de dos segundos la dispare. (o_o)</p>
     */
    private static WardenPhase clearBoss(ServerLevel level, Warden warden, WardenPhase phase,
                                         WardenTuning tuning) {
        clearAttackTarget(warden);
        warden.getNavigation().stop();
        warden.setPose(Pose.STANDING);
        WardenStore.clearDigTarget(warden);
        WardenStore.setEarthUntil(warden, 0L);
        // **Se cerro la pelea: la tabla y el lock no sobreviven.** (o_o)
        com.cortes.combat.boss.BossTargeting.clear(warden);
        warden.getBrain().eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        WardenStore.clearLeap(warden);
        WardenStore.clearAim(warden);
        // La quietud de la apertura no puede sobrevivir a la vuelta al escondite: si la pelea se
        // cerro a mitad del rugido, el Warden se iria a esconder plantado. (o_o)
        WardenStore.setHoldUntil(warden, 0L);
        // **Y el cuerpo vuelve a neutral de verdad.** El playtest reporto al jefe "bugeado en la
        // animacion de aggro": el clip de la apertura o el ultimo ataque quedaban aplicados porque
        // nadie los cortaba, y el brazo seguia donde lo dejo la pelea. Se corta el clip, se borran
        // los relojes de golpe/brazo y las memorias de mirada y caminata, y el brain recupera su
        // actividad por defecto. Sin esto, volver a fase 1 era cambiar un numero, no un cuerpo.
        // (o_o)
        EntityAnimations.stop(warden);
        warden.attackAnim = 0.0F;
        warden.oAttackAnim = 0.0F;
        warden.swingTime = 0;
        warden.getBrain().eraseMemory(MemoryModuleType.LOOK_TARGET);
        warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_COOLING_DOWN);
        // Y si se rinde a mitad de una excavacion, sale de la tierra: un jefe invisible e
        // invulnerable escondido para siempre es el peor final posible. (o_o)
        setUnderground(warden, false);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_LISTENING,
                SoundSource.HOSTILE, 2.0F, 0.8F);
        sendMusicState(warden, WardenMusicPayload.CALM);
        // El latido vuelve a leer el medidor nuestro, que acaba de quedar en cero. (o_o)
        sendAggro(warden, 0);
        WardenBossBar.hide(warden);
        LOG.info("[warden] sin jugadores vivos en {} bloques: vuelve a esconderse",
                Math.round(tuning.aggroRange()));
        WardenPhase hidden = phase.withStage(WardenStage.HIDING)
                .withAggro(0)
                .withMobAggro(0)
                .withFatigue(0)
                .withExposed(0)
                .withAttack(WardenAttack.NONE, 0)
                .withDigReset(0)
                .withMeleeCooldown(0)
                .withTimers(0, 0, 0);
        // **Y vuelve a la velocidad del escondite.** Si la pelea se cerro, el jefe no puede quedar
        // caminando a la velocidad de la fase 2 por el resto del mundo. (o_o)
        applySpeed(warden, tuning, hidden);
        return hidden;
    }

    /**
     * La excavacion para alcanzar: el aviso, el hundimiento y la salida. (o_o)
     *
     * <p><b>Solo en la fase de jefe y con dos puertas distintas.</b> {@link WardenDig#shouldReach}
     * excava cuando no se llega caminando: el desnivel de dos bloques, la ventana sin progreso o la
     * pista del pathfinder. {@link WardenDig#shouldChase} persigue al que se aleja, con su propio
     * enfriamiento largo. El punto de salida se calcula medio segundo por detras del jugador; y el
     * enfriamiento hace que cada intento cueste. (o_o)</p>
     */
    private static WardenPhase tickDig(ServerLevel level, Warden warden, WardenTuning tuning,
                                       WardenPhase phase, LivingEntity target) {
        if (!phase.digging()) {
            if (target == null) {
                return phase;
            }
            double distance = warden.distanceTo(target);
            double horizontal = Math.hypot(target.getX() - warden.getX(),
                    target.getZ() - warden.getZ());
            double gap = Math.abs(target.getY() - warden.getY());
            // **La fisica manda sobre el grafo.** Dos bloques arriba y diez o menos en horizontal
            // no se alcanzan, diga lo que diga `canReach()`. (o_o)
            boolean hard = WardenDig.reachesByGap(gap, horizontal);
            boolean soft = pathEvidence(warden);
            boolean noProgress = WardenDig.noProgress(phase.progress());
            // **Primero la fuga.** Si el jugador se aleja, el enfriamiento largo (60 s) manda sobre
            // el de dieciocho segundos del bloqueo. (o_o)
            if (WardenDig.shouldChase(phase.digFlee(), distance, phase.digChaseCooldown(),
                    tuning.chaseDigMinBlocks(), tuning.digMaxBlocks())) {
                startDig(level, warden, target);
                return beginDig(phase, true, tuning);
            }
            if (WardenDig.shouldReach(phase.stuck(), hard, soft, noProgress, horizontal, distance,
                    phase.digCooldown(), tuning.digMaxBlocks())) {
                startDig(level, warden, target);
                return beginDig(phase, false, tuning);
            }
            // **Si el jugador es inalcanzable, el enfriamiento se acorta.** Un jefe que no puede
            // llegar ni pegar esperando dieciocho segundos es un jefe apagado. (o_o)
            int cooldown = WardenDig.quickCooldown(phase.digCooldown(), hard || soft || noProgress,
                    WardenDig.QUICK_COOLDOWN_TICKS);
            return phase.withDig(WardenPhase.DIG_NONE, 0, cooldown, phase.stuck());
        }

        // **Mientras dura la excavacion la IA no lo mueve.** La navegacion se frena cada tick, se
        // borra el destino de caminata del brain y la velocidad horizontal se clava: el Warden es
        // una roca que se hunde, no un bicho que corre con la animacion de excavar puesta. (o_o)
        warden.getNavigation().stop();
        warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        warden.setDeltaMovement(0.0D, warden.getDeltaMovement().y, 0.0D);
        int ticks = phase.digTicks() - 1;
        int stage = phase.digStage();
        int cooldown = Math.max(0, phase.digCooldown() - 1);

        if (stage == WardenPhase.DIG_SINKING) {
            digDebris(level, warden);
            if (ticks > 0) {
                return phase.withDig(WardenPhase.DIG_SINKING, ticks, cooldown, 0);
            }
            // **Se mete y desaparece.** La ida es vulnerable (se le puede pegar mientras se hunde);
            // el viaje no. (o_o)
            setUnderground(warden, true);
            return phase.withDig(WardenPhase.DIG_UNDERGROUND, WardenDig.TRAVEL_TICKS, cooldown, 0);
        }

        if (stage == WardenPhase.DIG_UNDERGROUND) {
            // Bajo tierra solo se oye y se ve el suelo moverse: ni ataques ni objetivos. (o_o)
            digDebris(level, warden);
            if (ticks % 4 == 0) {
                level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_BLOCK_BREAK,
                        SoundSource.HOSTILE, 1.2F, 0.6F + warden.getRandom().nextFloat() * 0.2F);
            }
            if (ticks > 0) {
                return phase.withDig(WardenPhase.DIG_UNDERGROUND, ticks, cooldown, 0);
            }
            // **Se sale donde el jugador estaba hace medio segundo, no donde estaba al hundirse.**
            // El punto congelado es el respaldo (si se desconecto o murio en el viaje); con un
            // jugador vivo se recalcula al emerger, como la punteria de las habilidades. (o_o)
            Vec3 frozen = WardenStore.digTarget(warden);
            // **Primero el objetivo actual, sea jugador o mob.** Si ya no esta (murio en el viaje)
            // la fase de jefe cae al jugador que manda en la tabla; en el escondite se sale en el
            // punto congelado, que es donde estaba la presa, sin ir a buscar a un jugador. (o_o)
            LivingEntity live = target != null && target.isAlive() ? target : null;
            if (live == null && !phase.hiding()) {
                // **Emerger cerca del que pelea, no del que pasa.** La tabla ya sabe quien manda.
                Player top = com.cortes.combat.boss.BossTargeting.topPlayer(level, warden,
                        ServerConfig.bossTuning());
                if (top != null && warden.distanceTo(top) > tuning.digMaxBlocks()) {
                    top = null;
                }
                if (top == null) {
                    top = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(),
                            tuning.digMaxBlocks(), WardenEngine::attackable);
                }
                live = top;
            }
            Vec3 at = frozen;
            Vec3 avoid = frozen != null ? frozen : warden.position();
            if (live != null) {
                Vec3 velocity = live.getDeltaMovement();
                WardenAim.Point point = WardenAim.lagged(live.getX(), live.getY(), live.getZ(),
                        velocity.x, velocity.y, velocity.z, WardenDig.AIM_LAG_TICKS);
                at = new Vec3(point.x(), point.y(), point.z());
                avoid = live.position();
            }
            boolean placed = at != null && emergeAt(level, warden, at, tuning.digRadiusBlocks(),
                    avoid, WardenDig.EMERGE_MIN_BLOCKS);
            WardenStore.clearDigTarget(warden);
            if (!placed) {
                // **La primera red: no hay hueco.** Sale donde esta y la excavacion termina. (o_o)
                setUnderground(warden, false);
                EntityAnimations.stop(warden);
                WardenStore.setEarthUntil(warden, 0L);
                LOG.info("[warden] la excavacion no encontro donde salir: se cancela");
                return phase.withDig(WardenPhase.DIG_NONE, 0, cooldown, 0);
            }
            setUnderground(warden, false);
            // **Sale con su propio clip**, no con la pose de vanilla: la de emerger dura 6,7 s y
            // mientras corre el jefe ya podria caminar y pegar (media molecula fuera del piso).
            // Este clip dura el tramo de emerger y termina de pie. (o_o)
            EntityAnimations.play(warden, WardenAnimationIds.RISE, WardenDig.EMERGE_TICKS);
            level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_EMERGE,
                    SoundSource.HOSTILE, 4.0F, 0.6F);
            if (ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(),
                        warden.getY() + 0.2D, warden.getZ(), 30, 1.0D, 0.2D, 1.0D, 0.02D);
            }
            return phase.withDig(WardenPhase.DIG_EMERGING, WardenDig.EMERGE_TICKS, cooldown, 0);
        }

        if (ticks > 0) {
            return phase.withDig(WardenPhase.DIG_EMERGING, ticks, cooldown, 0);
        }
        // **Al salir se levanta, no pega.** El reloj del ataque arranca en la recuperacion: un
        // segundo parado, mirando, antes de que la primera habilidad sea elegible. Es la misma
        // regla que la apertura de la fase 2, aplicada al otro momento en que el jefe sale del
        // suelo: el cuerpo entero afuera antes del primer golpe. (o_o)
        // **El plazo se cierra con la excavacion.** El cuerpo ya esta afuera y la recuperacion corre
        // por el reloj del ataque. (o_o)
        WardenStore.setEarthUntil(warden, 0L);
        return phase.withDig(WardenPhase.DIG_NONE, 0, cooldown, 0)
                .withAttack(WardenAttack.NONE, WardenDig.EMERGE_RECOVERY_TICKS);
    }

    /**
     * Bajo tierra: <b>escondido e invulnerable</b>, o de vuelta al mundo. (o_o)
     *
     * <p><b>Las dos mitades de la regla, en un solo lugar.</b> Mientras viaja no se lo puede pegar
     * ({@code invulnerable}) ni ver ({@code invisible}) ni elegir como objetivo (los ataques del
     * motor ya devuelven antes), y el tampoco pega. Al salir, todo se restaura: la ventana de
     * vulnerabilidad es la ida y la vuelta, que es donde el jugador tiene algo que hacer. (o_o)</p>
     */
    private static void setUnderground(Warden warden, boolean underground) {
        warden.setInvisible(underground);
        warden.setInvulnerable(underground);
        // **La IA de vanilla se apaga bajo tierra.** La invisibilidad tapa el modelo, no el brain:
        // sin esto el Warden podia seguir mirando, re-tomando objetivo y disparando conductas
        // mientras viajaba. `setNoAi` es la unica puerta que las apaga todas de una. (o_o)
        warden.setNoAi(underground);
        // **El plazo de respaldo.** El normal lo cobra `startDig`; esto cubre un guardado viejo que
        // entra al viaje sin haber pasado por ahi. Si el plazo no existe, el perro guardian no
        // tendria que esperar a nada. (o_o)
        if (underground && WardenStore.earthUntil(warden) == 0L) {
            WardenStore.setEarthUntil(warden,
                    warden.level().getGameTime() + WardenDig.DIG_DEADLINE_TICKS);
        }
        if (!underground) {
            return;
        }
        // Bajo tierra no persigue a nadie: si el brain conserva el objetivo, al salir dispara una
        // habilidad con el cuerpo todavia en el piso. (o_o)
        clearAttackTarget(warden);
        warden.getNavigation().stop();
        warden.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * El perro guardian: <b>lo que este bajo tierra sale, sepa o no en que tramo estaba</b>. (o_o)
     *
     * <p><b>Es la ultima red y no depende de la maquina de estados.</b> Limpia las tres banderas,
     * corta el clip, borra el punto congelado y resetea la excavacion. Cubre el tramo perdido, el
     * chunk guardado a mitad, la version vieja sin plazo y el motor bloqueado por una pose. (o_o)</p>
     */
    private static void rescueFromTheGround(ServerLevel level, Warden warden, WardenPhase phase) {
        setUnderground(warden, false);
        EntityAnimations.stop(warden);
        WardenStore.clearDigTarget(warden);
        WardenStore.setEarthUntil(warden, 0L);
        WardenStore.setPhase(warden, phase.withDigReset(0));
        warden.setPose(Pose.STANDING);
        LOG.warn("[warden] la excavacion se paso de largo: sale a la superficie");
    }

    /** El polvo de la excavacion: bloques de verdad, no chispas. (o_o) */
    private static void digDebris(ServerLevel level, Warden warden) {
        if (!ServerConfig.particles()) {
            return;
        }
        BlockState below = level.getBlockState(warden.blockPosition().below());
        level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(
                        ParticleTypes.BLOCK, below.isAir() ? Blocks.DIRT.defaultBlockState() : below),
                warden.getX(), warden.getY() + 0.15D, warden.getZ(),
                10, 0.5D, 0.15D, 0.5D, 0.08D);
    }

    /**
     * El aviso: se hunde y deja el punto de salida congelado. (o_o)
     *
     * <p><b>Con un clip propio y sin tocar la pose.</b> La animacion de excavar de vanilla dura
     * cinco segundos y termina con el cuerpo a −40; su {@code AnimationState} se congela en el
     * ultimo keyframe, asi que el modelo quedaba enterrado para siempre mientras la entidad seguia
     * viva. {@code SINK} dura lo que el aviso y termina donde el motor lo vuelve invisible. (o_o)</p>
     */
    private static void startDig(ServerLevel level, Warden warden, LivingEntity target) {
        Vec3 velocity = target.getDeltaMovement();
        WardenAim.Point lagged = WardenAim.lagged(target.getX(), target.getY(), target.getZ(),
                velocity.x, velocity.y, velocity.z, WardenDig.AIM_LAG_TICKS);
        WardenStore.setDigTarget(warden, new Vec3(lagged.x(), lagged.y(), lagged.z()));
        // **El plazo del perro guardian, cobrado al empezar.** Cubre el hundimiento, el viaje y la
        // salida; si cualquier tramo se pierde, el tick del mundo lo saca. (o_o)
        WardenStore.setEarthUntil(warden, level.getGameTime() + WardenDig.DIG_DEADLINE_TICKS);
        warden.getNavigation().stop();
        EntityAnimations.play(warden, WardenAnimationIds.SINK, WardenDig.SINK_TICKS);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_DIG,
                SoundSource.HOSTILE, 4.0F, 0.8F);
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), warden.getY() + 0.2D,
                    warden.getZ(), 40, 1.2D, 0.2D, 1.2D, 0.02D);
        }
        LOG.info("[warden] el objetivo no se alcanza: excava hacia {} bloques",
                Math.round(warden.distanceTo(target)));
    }

    /**
     * El muestreo de la excavacion: <b>progreso, evidencia y fuga, una vez por tick</b>. (o_o)
     *
     * <p><b>Se mide todos los ticks aunque el jefe este atacando.</b> La ventana de cinco segundos
     * solo vale si es continua; si se muestreara en el descanso, un ataque en el medio la reiniciaria
     * y "da vueltas sin llegar" nunca se detectaria. Los dos enfriamientos bajan aca. (o_o)</p>
     */
    private static WardenPhase trackApproach(ServerLevel level, Warden warden, WardenPhase phase,
                                             LivingEntity target) {
        WardenPhase.Dig dig = phase.dig();
        int cooldown = Math.max(0, dig.cooldown() - 1);
        int chaseCooldown = Math.max(0, dig.chaseCooldown() - 1);
        if (target == null) {
            return phase.withDig(new WardenPhase.Dig(dig.ticks(), dig.stage(), cooldown,
                    chaseCooldown, 0, 0, -1, 0));
        }
        double distance = warden.distanceTo(target);
        WardenDig.Progress progress = WardenDig.track(phase.progress(), distance);
        double horizontal = Math.hypot(target.getX() - warden.getX(),
                target.getZ() - warden.getZ());
        double gap = Math.abs(target.getY() - warden.getY());
        boolean evidence = WardenDig.reachesByGap(gap, horizontal) || pathEvidence(warden);
        int stuck = evidence ? dig.stuck() + 1 : 0;
        boolean separating = WardenDig.separating(
                target.getDeltaMovement().horizontalDistanceSqr(), approachRate(warden, target));
        int flee = WardenDig.nextFlee(dig.flee(), separating);
        return phase.withDig(new WardenPhase.Dig(dig.ticks(), dig.stage(), cooldown, chaseCooldown,
                flee, stuck, progress.refCm(), progress.flat()));
    }

    /**
     * La pista del pathfinder: <b>avisa cuando puede, no promete cuando no</b>. (o_o)
     *
     * <p>Las tres senales son de apoyo: cuando el grafo miente (un techo que "alcanza"), las que
     * deciden son la fisica y la ventana sin progreso. (o_o)</p>
     */
    private static boolean pathEvidence(Warden warden) {
        if (warden.getBrain().getMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE).isPresent()) {
            return true;
        }
        Path path = warden.getNavigation().getPath();
        if (path != null && !path.canReach() && path.getDistToTarget() >= 1.5F) {
            return true;
        }
        return warden.getNavigation().isStuck();
    }

    /** La velocidad con la que crece la distancia horizontal: positiva es alejarse. (o_o) */
    private static double approachRate(Warden warden, LivingEntity target) {
        double dx = target.getX() - warden.getX();
        double dz = target.getZ() - warden.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-4D) {
            return 0.0D;
        }
        Vec3 velocity = target.getDeltaMovement();
        return (dx * velocity.x + dz * velocity.z) / length;
    }

    /**
     * El arranque: <b>la fase de hundimiento y el enfriamiento que corresponde</b>. (o_o)
     *
     * <p><b>Son dos enfriamientos distintos.</b> El bloqueo paga dieciocho segundos; la persecucion,
     * un minuto. Cada uno se cobra en el suyo y el otro se conserva, o la persecucion reiniciaria la
     * espera del bloqueo. (o_o)</p>
     */
    private static WardenPhase beginDig(WardenPhase phase, boolean chase, WardenTuning tuning) {
        WardenPhase.Dig dig = phase.dig();
        int cooldown = chase ? dig.cooldown() : tuning.digCooldownTicks();
        int chaseCooldown = chase ? tuning.chaseDigCooldownTicks() : dig.chaseCooldown();
        return phase.withDig(new WardenPhase.Dig(WardenDig.SINK_TICKS, WardenPhase.DIG_SINKING,
                cooldown, chaseCooldown, 0, 0, dig.bestCm(), dig.flat()));
    }

    /**
     * Busca un hueco valido cerca del punto congelado y lo planta ahi. (o_o)
     *
     * <p><b>La cuenta se hace con la pose de PIE, no con la de excavar.</b> Mientras se hunde mide
     * uno de alto; al levantarse mide casi tres. Colocarlo con la caja chica lo dejaria dentro del
     * techo. Y se exige suelo solido debajo: salir en el aire es caerse, no "salir al lado". (o_o)</p>
     */
    private static boolean emergeAt(ServerLevel level, Warden warden, Vec3 around, double radius,
                                    Vec3 avoid, double minBlocks) {
        warden.setPose(Pose.STANDING);
        double half = warden.getBbWidth() / 2.0D;
        double height = warden.getBbHeight();
        double base = Math.floor(around.y);
        // **Nunca por debajo del jugador.** El nivel de sus pies es el piso de la busqueda: un
        // desnivel se resuelve subiendo hacia el, no saliendo debajo de su caja. (o_o)
        double minY = Math.floor(avoid.y);
        // **Nunca en su bloque.** La separacion minima se mide contra la posicion ACTUAL, no contra
        // el punto retrasado: el anillo se corre si el jugador se movio. Primero el anillo de un
        // bloque y despues dos mas; el suelo y la caja libre se exigen en todos. (o_o)
        for (int ring = 0; ring < 3; ring++) {
            double distance = ring == 0 ? minBlocks : Math.min(radius, 2.5D + (ring - 1) * 1.5D);
            int steps = 8;
            for (int step = 0; step < steps; step++) {
                double angle = Math.PI * 2.0D * step / steps;
                double x = around.x + Math.cos(angle) * distance;
                double z = around.z + Math.sin(angle) * distance;
                double dx = x - avoid.x;
                double dz = z - avoid.z;
                if (dx * dx + dz * dz < minBlocks * minBlocks) {
                    continue;
                }
                for (int lift = 0; lift <= WardenDig.MAX_LIFT; lift++) {
                    double y = base + lift;
                    if (y < minY) {
                        continue;
                    }
                    BlockPos below = BlockPos.containing(x, y - 0.01D, z);
                    if (!level.getBlockState(below).isFaceSturdy(level, below,
                            net.minecraft.core.Direction.UP)) {
                        continue;
                    }
                    AABB box = new AABB(x - half, y, z - half, x + half, y + height, z + half);
                    if (!level.noCollision(warden, box)) {
                        continue;
                    }
                    warden.moveTo(x, y, z, warden.getYRot(), 0.0F);
                    warden.setDeltaMovement(Vec3.ZERO);
                    warden.fallDistance = 0.0F;
                    return true;
                }
            }
        }
        return false;
    }

    /** La vida como fraccion, con el cero protegido. (o_o) */
    private static float healthRatio(Warden warden) {
        return warden.getMaxHealth() <= 0.0F ? 0.0F : warden.getHealth() / warden.getMaxHealth();
    }

    /** La mascara de las habilidades que ya se enfriaron, para el selector puro. (o_o) */
    private static int availableMask(Warden warden, long now) {
        int mask = 0;
        for (WardenAttack attack : WardenAttack.values()) {
            if (!attack.isNone() && WardenStore.abilityReady(warden, attack, now)) {
                mask |= attack.bit();
            }
        }
        return mask;
    }

    /** Camina hacia una zona alrededor del jugador, a la distancia que dicta el aggro. (o_o) */
    private static void steerToInterest(ServerLevel level, Warden warden, WardenTuning tuning,
                                        int aggro, RandomSource random, boolean firstHint) {
        Player player = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(),
                tuning.hearingBlocks() * 2.0D, WardenEngine::attackable);
        if (player == null) {
            return;
        }
        double distance = WardenRules.poiDistance(aggro, tuning, firstHint);
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double x = player.getX() + Math.cos(angle) * distance;
        double z = player.getZ() + Math.sin(angle) * distance;
        warden.getNavigation().moveTo(x, player.getY(), z, PRE_AGGRO_SPEED);
    }

    /**
     * El Warden recibio un golpe. En la fase 1 despierta; en la fase 2 suma fatiga y se agota. (o_o)
     */
    public static void onWardenDamaged(ServerLevel level, Warden warden, float amount,
                                       DamageSource source) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled() || amount <= 0.0F) {
            return;
        }
        // **La tabla compartida se entera de cada golpe, con atribucion.** El que pega es el que
        // sube; una mascota reparte con su dueno. (o_o)
        com.cortes.combat.boss.BossTargeting.onDamaged(warden, source, amount,
                ServerConfig.bossTuning(), level.getGameTime());
        boolean playerCaused = source.getEntity() instanceof Player;
        WardenPhase phase = WardenStore.phase(warden);
        if (playerCaused && phase.hiding()) {
            // **El golpe del jugador abre la pelea y no puede caerse al muestrear.** Se le pone un
            // piso de amenaza para que el agregado de la tabla no lo baje de cien. (o_o)
            com.cortes.combat.boss.BossTargeting.forceThreat(warden,
                    source.getEntity().getUUID(), WardenRules.AGGRO_MAX, level.getGameTime());
            // **Un golpe DEL JUGADOR ES la pelea.** Antes el dano sumaba seis de aggro y habia que
            // insistir; el playtest lo dejo claro: si le pegas, el jefe deja de fingir que no te vio
            // y abre la fase 2 en el acto. El golpe es una decision, no un tanteo. (o_o)
            //
            // **Solo del jugador.** Una caida, el fuego o un mob no abren la pelea: el jefe
            // enojandose solo por el mundo seria una derrota que el jugador no causo. (o_o)
            phase = phase.withAggro(WardenRules.AGGRO_MAX)
                    .withTimers(tuning.aggroCalmTicks(), phase.mobCalm(), 0);
        }
        // **Cualquier mob que le pegue enciende su aggro contra mobs.** No abre la pelea de jefe (eso
        // es solo del jugador), pero el Warden ya no se queda quieto: pasa a cazar mobs. El de
        // jugador sigue mandando via `aggroKind`. (o_o)
        boolean mobCaused = source.getEntity() instanceof Mob attacker
                && !WardenStore.infested(attacker);
        if (mobCaused) {
            phase = phase.withMobAggro(WardenRules.AGGRO_MAX)
                    .withTimers(phase.playerCalm(), tuning.aggroCalmTicks(), phase.evade());
            // **Y contesta en el acto**: en el escondite el que le pego es el objetivo, sin esperar
            // al muestreo de un segundo. (o_o)
            if (phase.hiding() && source.getEntity() instanceof Mob attacker
                    && attacker.isAlive() && attacker != warden) {
                focus(warden, attacker);
            }
        }
        if (phase.boss() && !phase.exposed()) {
            int fatigue = phase.fatigue() + tuning.fatiguePerHit();
            float ratio = warden.getMaxHealth() <= 0.0F
                    ? 0.0F
                    : warden.getHealth() / warden.getMaxHealth();
            if (WardenRules.tires(fatigue, ratio, tuning)) {
                phase = phase.withFatigue(0).withExposed(tuning.exposedTicks());
                level.playSound(null, warden, SoundEvents.WARDEN_HURT, SoundSource.HOSTILE,
                        1.6F, 0.7F);
                LOG.info("[warden] agotado: expuesto {} ticks", tuning.exposedTicks());
            } else {
                phase = phase.withFatigue(fatigue);
            }
        }
        WardenStore.setPhase(warden, phase);
    }

    /** Un infestado recibio un golpe: el ruido sube el aggro del Warden mas cercano. (o_o) */
    public static void onInfestedDamaged(ServerLevel level, LivingEntity entity, float amount) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled() || amount <= 0.0F) {
            return;
        }
        Warden warden = nearestWarden(level, entity, tuning.hearingBlocks());
        if (warden != null) {
            addAggro(warden, tuning.aggroPerHit());
        }
    }

    /**
     * Una explosion de un infestado siembra sculk y no rompe el mundo.
     *
     * <p><b>El Creeper de Sculk es la misma entidad con otra explosion.</b> No hay entidad nueva: el
     * {@code ExplosionEvent.Detonate} trae la lista de bloques antes de que se rompan, y si el que
     * estallo es un infestado se vacia. El dano a las criaturas queda intacto -- lo que cambia es que
     * el suelo no se destruye, se corrompe. (o_o)</p>
     *
     * <p><b>Y el sculk protege a los suyos.</b> El Warden y los demas infestados salen de la lista de
     * victimas: un esbirro que se inmola no puede matar a su dueno, o el jugador solo tendria que
     * llevar un creeper de la mano. El jugador sigue comiendose el dano entero. (^_^)</p>
     */
    public static void onExplosion(ServerLevel level, Entity source, List<BlockPos> blocks,
                                   List<Entity> victims) {
        if (!(source instanceof LivingEntity living) || !WardenStore.infested(living)) {
            return;
        }
        if (!ServerConfig.wardenTuning().enabled()) {
            // Rework apagado: vanilla, aunque quede un infestado viejo en el mundo. (o_o)
            return;
        }
        blocks.clear();
        victims.removeIf(victim -> victim instanceof Warden || WardenStore.infested(victim));
        WardenHorde.spreadSculk(level, living.blockPosition(), level.getRandom());
        LOG.debug("[warden] el infestado {} estallo sembrando sculk", living.getType());
    }

    /**
     * Murio un infestado: sube el aggro y siembra sculk alrededor. (o_o)
     *
     * <p><b>Y si el que murio es el jefe, arranca el requiem.</b> El cadaver se queda cuatro
     * segundos con su propio clip, nueve almas sembrando sculk y un estallido final. La animacion
     * de muerte del juego base dura veinte ticks: sin esto, la pelea mas larga del mod termina con
     * un cuerpo que se cae de costado y se borra. (o_o)</p>
     */
    public static void onDeath(ServerLevel level, LivingEntity entity) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (entity instanceof Warden warden) {
            if (tuning.enabled()) {
                WardenDeath.start(level, warden);
            }
            return;
        }
        if (!tuning.enabled() || !WardenStore.infested(entity)) {
            return;
        }
        Warden warden = nearestWarden(level, entity, tuning.hearingBlocks());
        if (warden != null) {
            addAggro(warden, tuning.aggroPerHit());
        }
        // **El cliente suelta el id del muerto.** El tinte vive en un set de ids que solo se
        // limpiaba al cambiar de mundo o al curar un evoker: cada infestado muerto dejaba su id
        // ahi para siempre (y matar infestados es el bucle normal de la pelea). (o_o)
        CombatPackets.sendToPlayersTrackingEntity(entity,
                new WardenInfestPayload(-entity.getId()));
        WardenHorde.spreadSculk(level, entity.blockPosition(), level.getRandom());
    }

    /** El latido de un infestado: sin Warden cerca, se va; sin objetivo, busca uno. (o_o) */
    public static void tickInfested(ServerLevel level, Mob mob) {
        if (!WardenStore.infested(mob)) {
            return;
        }
        // **La salida de la tierra congela al mob.** El cliente lo dibuja subiendo; el servidor le
        // niega la IA y la velocidad los ticks que dura, para que no camine mientras sale. (o_o)
        long rise = WardenStore.riseUntil(mob);
        if (rise > 0L) {
            if (level.getGameTime() < rise) {
                mob.setNoAi(true);
                mob.setDeltaMovement(0.0D, 0.0D, 0.0D);
                mob.getNavigation().stop();
                return;
            }
            WardenStore.setRiseUntil(mob, 0L);
            mob.setNoAi(false);
        }
        // **El polvo es el recubrimiento barato.** Un infestado suelta sculk del cuerpo cada medio
        // segundo: se lee como infestado a veinte bloques sin una textura horneada por mob. (o_o)
        if (mob.tickCount % INFESTED_GLOW_INTERVAL == 0 && ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    mob.getX(), mob.getY() + mob.getBbHeight() * 0.6D, mob.getZ(),
                    3, 0.25D, 0.3D, 0.25D, 0.005D);
        }
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return;
        }
        // **El dueno se resuelve por id, no barriendo el mundo.** Antes cada infestado buscaba al
        // Warden en un cubo de 64 bloques en su propio tick: con ocho infestados eso era un barrido
        // de entidades por infestado por tick. El id se guarda al reclutarlo, y solo si falta (o
        // se alejo del jefe) se repite la busqueda, cada INFESTED_CHECK_INTERVAL ticks. (o_o)
        Warden warden = homeWarden(level, mob);
        if (warden == null) {
            // **Sin jefe cerca, el infestado se deshace.** No se queda como un mob cualquiera
            // despues de que la pelea termino. (o_o)
            if (mob.tickCount % INFESTED_CHECK_INTERVAL != 0) {
                return;
            }
            warden = nearestWarden(level, mob, INFESTED_KEEP_RADIUS);
            if (warden == null) {
                // El que se deshace sin jefe tambien avisa al cliente para soltar su id. (o_o)
                CombatPackets.sendToPlayersTrackingEntity(mob,
                        new WardenInfestPayload(-mob.getId()));
                mob.discard();
                return;
            }
            WardenStore.setHomeWarden(mob, warden.getId());
        }
        if (mob.tickCount % INFESTED_CHECK_INTERVAL == 0) {
            // **Un infestado no puede tener al Warden (ni a otro infestado) como objetivo.** Un
            // illager convertido a mitad de la pelea conservaba el target al jefe y lo seguia
            // atacando; la conversion lo borra y esto lo limpia tambien para cualquier camino que
            // lo vuelva a poner. (o_o)
            if (mob.getTarget() instanceof Warden
                    || (mob.getTarget() != null && WardenStore.infested(mob.getTarget()))) {
                mob.setTarget(null);
            }
            // Un objetivo que se volvio creativo (o espectador) deja de servir, y las metas de
            // vanilla no lo limpian porque el target lo puso el motor. (o_o)
            if (mob.getTarget() != null && !attackable(mob.getTarget())) {
                mob.setTarget(null);
            }
            if (mob.getTarget() == null) {
                Player player = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 32.0D,
                        WardenEngine::attackable);
                if (player != null) {
                    mob.setTarget(player);
                }
            }
        }
        // **El papel corre TODOS los ticks.** Sus relojes propios son de 5, 8, 10 y 20 ticks: si se
        // colgara del mantenimiento de cuarenta, el ronquido rapido del cerdo no existiria. (o_o)
        tickRole(level, mob, warden, tuning);
    }

    /**
     * El papel de cada infestado: <b>un verbo por cuerpo, y ninguno es "vanilla con buffs"</b>.
     * (o_o)
     *
     * <p><b>Por que existe este metodo y no metas de IA nuevas.</b> Las cinco criaturas son
     * entidades de vanilla: no se puede tocar su {@code goalSelector} sin un mixin por mob, y el
     * costo de mantener cinco no se paga. Lo que si se puede es <em>empujar</em> desde el tick del
     * server -- navegacion, efectos, sonido y una que otra accion -- que es lo mismo que ya hace
     * el resto del rework. (^_^)</p>
     */
    private static void tickRole(ServerLevel level, Mob mob, Warden warden, WardenTuning tuning) {
        if (mob instanceof net.minecraft.world.entity.ambient.Bat bat) {
            tickEchoBat(level, bat, warden, tuning);
        } else if (mob instanceof net.minecraft.world.entity.animal.Pig pig) {
            tickSwarmPig(level, pig, warden, tuning);
        } else if (mob instanceof net.minecraft.world.entity.monster.Pillager pillager) {
            tickSwarmCrossbow(level, pillager);
        } else if (mob instanceof net.minecraft.world.entity.monster.Creeper creeper) {
            tickCradle(level, creeper, warden);
        } else if (mob instanceof net.minecraft.world.entity.monster.EnderMan enderman) {
            tickCarrier(level, enderman);
        }
    }

    // --- el murcielago de eco: te ronda, te ve y te delata -----------------------------------

    /** La correa: mas lejos que esto y el murcielago deja de ser un detector. (o_o) */
    private static final double BAT_LEASH = 8.0D;

    /** El radio al que ronda al jugador. (o_o) */
    private static final double BAT_ORBIT = 4.0D;

    /** La vista: <b>corta</b>, para que esconderse detras de algo sirva. (o_o) */
    private static final double BAT_SIGHT = 8.0D;

    /** Ticks entre pias. (o_o) */
    private static final int BAT_PING_COOLDOWN = 80;

    /** Lo que dura el resplandor que delata al jugador. (o_o) */
    private static final int BAT_GLOW_TICKS = 100;

    /**
     * El Ojo de Eco: <b>no pega, encuentra</b>. (o_o)
     *
     * <p><b>La correa es la justicia del ataque.</b> Un murcielago que se va a treinta bloques no
     * es un detector, es un adorno: el jugador no puede matarlo ni aprender de donde vino. Por eso
     * ronda a cuatro bloques y, si se aleja mas de ocho, vuelve <em>cerca del jugador</em> con un
     * puff de sculk (no del jefe: del jugador, que es a quien tiene que delatar). (o_o)</p>
     *
     * <p><b>Y la vista es corta a proposito.</b> Ocho bloques con linea de vision: esconderse
     * detras de una pared o de un arbol lo deja ciego, que es la contra que el ataque pide. (o_o)</p>
     */
    private static void tickEchoBat(ServerLevel level, net.minecraft.world.entity.ambient.Bat bat,
                                    Warden warden, WardenTuning tuning) {
        Player player = nearestPlayer(level, bat, 24.0D);
        if (player == null) {
            return;
        }
        if (bat.distanceTo(player) > BAT_LEASH) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            double x = player.getX() + Math.cos(angle) * BAT_ORBIT;
            double z = player.getZ() + Math.sin(angle) * BAT_ORBIT;
            if (bat.randomTeleport(x, player.getY() + 2.5D, z, false)
                    && ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, bat.getX(), bat.getY(), bat.getZ(),
                        8, 0.2D, 0.2D, 0.2D, 0.01D);
            }
            return;
        }
        if (bat.tickCount % BAT_PING_COOLDOWN != 0 || bat.distanceTo(player) > BAT_SIGHT
                || !bat.hasLineOfSight(player)) {
            return;
        }
        // **El pia.** Shrieker grave + el chillido del bicho, el resplandor y el aggro: el jefe
        // sabe donde estas aunque no te vea, y los infestados cercanos giran hacia vos. (o_o)
        level.playSound(null, player.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                SoundSource.HOSTILE, 2.0F, 1.15F);
        level.playSound(null, bat.blockPosition(), SoundEvents.BAT_AMBIENT,
                SoundSource.HOSTILE, 1.6F, 0.6F);
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, BAT_GLOW_TICKS, 0, false, false));
        // **Un punto, no el rumor entero.** El playtest dijo que el murcielago y el cerdo subian el
        // aggro "casi como hacer ruido"; con 1 por pia el jugador que corre (3 por segundo) pesa
        // mucho mas, y la criatura queda como lo que es: un aviso, no un medidor. (o_o)
        addAggro(warden, CUE_AGGRO);
        for (Mob other : level.getEntitiesOfClass(Mob.class,
                player.getBoundingBox().inflate(24.0D), WardenStore::infested)) {
            if (other != bat && other.getTarget() == null) {
                other.setTarget(player);
            }
        }
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(),
                    player.getY() + 1.0D, player.getZ(), 18, 0.5D, 0.7D, 0.5D, 0.02D);
        }
    }

    // --- el cerdo de sculk: te persigue y te canta --------------------------------------------

    /** A esta distancia el cerdo ronca rapido. (o_o) */
    private static final double PIG_NEAR = 4.0D;

    /** Y a esta, cada tanto. <b>Ocho y no doce:</b> mas lejos ya no es "cerca del jugador". (o_o) */
    private static final double PIG_FAR = 8.0D;

    /**
     * Cada cuanto ronca el cerdo, en ticks. (o_o)
     *
     * <p><b>2,5 veces por segundo era un medidor, no un chismoso.</b> Un cerdo plantado al lado
     * subia el aggro casi tanto como correr; ahora cerca suma 1 por segundo y lejos 1 cada cuatro,
     * contra los 3 por segundo del ruido del jugador. La criatura delata, no reemplaza el oido.
     * (o_o)</p>
     */
    private static final int PIG_SNORT_NEAR = 20;
    private static final int PIG_SNORT_FAR = 80;

    /** Lo que suma una criatura que delata: un punto, siempre menos que el ruido del jugador. (o_o) */
    private static final int CUE_AGGRO = 1;

    /**
     * El cerdo de sculk: <b>el chismoso de la fase 1</b>. (o_o)
     *
     * <p><b>No pega: delata.</b> Te sigue y ronca; cada ronquido le suma aggro al jefe, y de cerca
     * los ronquidos se aceleran. Es el reemplazo del enderman en el escondite: en vez de un cuerpo
     * que aparece al lado, un bicho lento que <em>te va cantando</em> y que se puede matar en dos
     * golpes. La contra es obvia y por eso funciona: callalo. (o_o)</p>
     */
    private static void tickSwarmPig(ServerLevel level, net.minecraft.world.entity.animal.Pig pig,
                                     Warden warden, WardenTuning tuning) {
        // **Solo cuenta si esta cerca del jugador.** El cerdo te sigue; si anda a veinte bloques
        // persiguiendo otra cosa, su ronquido no es informacion sobre vos. (o_o)
        Player player = nearestPlayer(level, pig, 16.0D);
        if (player == null) {
            return;
        }
        // **Te sigue.** Camina hacia vos; no corre (sin Velocidad II), porque su trabajo es
        // alcanzarte y quedarse roncando al lado. (o_o)
        if (pig.tickCount % 10 == 0 && pig.distanceTo(player) > 1.8D) {
            pig.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 1.15D);
        }
        double distance = pig.distanceTo(player);
        if (distance <= PIG_NEAR) {
            if (pig.tickCount % PIG_SNORT_NEAR == 0) {
                level.playSound(null, pig.blockPosition(), SoundEvents.PIG_AMBIENT,
                        SoundSource.HOSTILE, 1.5F, 0.55F);
                addAggro(warden, CUE_AGGRO);
                if (ServerConfig.particles()) {
                    level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, pig.getX(),
                            pig.getY() + pig.getBbHeight() * 0.8D, pig.getZ(),
                            3, 0.2D, 0.1D, 0.2D, 0.0D);
                }
            }
        } else if (distance <= PIG_FAR && pig.tickCount % PIG_SNORT_FAR == 0) {
            level.playSound(null, pig.blockPosition(), SoundEvents.PIG_AMBIENT,
                    SoundSource.HOSTILE, 1.1F, 0.7F);
            addAggro(warden, CUE_AGGRO);
        }
    }

    // --- el ballestero: tres bloques, ni se pega ni se raja -----------------------------------

    /** Lo cerca que se deja tener: a tres bloques ya es un duelo, no un tiroteo. (o_o) */
    private static final double CROSSBOW_KEEP = 2.5D;

    /** Mas lejos que esto y camina. (o_o) */
    private static final double CROSSBOW_CHASE = 9.0D;

    /**
     * El Ballestero de Enjambre: <b>vive a tres bloques</b>. (o_o)
     *
     * <p><b>La contra es la recarga, no la distancia.</b> Un pillager con ballesta que se queda
     * lejos es un problema de punteria; uno que se te planta a tres bloques obliga a decidir: comes
     * el perno o lo matas mientras recarga. Por eso el empujon de repliegue es un
     * {@code setDeltaMovement} y no una meta: la de vanilla le frena la navegacion cada tick cuando
     * esta en rango, asi que lo unico que queda es moverlo a mano y <em>despacio</em> (0,18, que no
     * es una carrera). (o_o)</p>
     */
    private static void tickSwarmCrossbow(ServerLevel level,
                                          net.minecraft.world.entity.monster.Pillager pillager) {
        LivingEntity target = pillager.getTarget();
        if (!(target instanceof Player player) || pillager.tickCount % 8 != 0) {
            return;
        }
        double distance = pillager.distanceTo(player);
        if (distance < CROSSBOW_KEEP) {
            Vec3 away = pillager.position().subtract(player.position());
            Vec3 flat = new Vec3(away.x, 0.0D, away.z);
            if (flat.lengthSqr() > 0.01D) {
                flat = flat.normalize().scale(0.18D);
                pillager.setDeltaMovement(flat.x, pillager.getDeltaMovement().y, flat.z);
                pillager.hurtMarked = true;
            }
        } else if (distance > CROSSBOW_CHASE) {
            pillager.getNavigation().moveTo(player.getX(), player.getY(), player.getZ(), 0.85D);
        }
    }

    // --- la crisalida: el creeper que reclama el piso ----------------------------------------

    /** Lo que tarda en reventar desde que se enciende. (o_o) */
    private static final int CRADLE_TICKS = 60;

    /**
     * A esta distancia se enciende. (o_o)
     *
     * <p><b>Cuatro y no siete: se acerca antes de encenderse.</b> Siete bloques es el borde de la
     * pelea, no el de la carga: el jugador veia la crisalida prender desde lejos y le sobraba
     * tiempo para irse. A cuatro tiene que comprometerse, y el pulso de 4,5 sigue alcanzando al que
     * se queda quieto.</p>
     */
    private static final double CRADLE_TRIGGER = 4.0D;

    /**
     * El radio del pulso: <b>4,5 bloques</b>, un poco mas que los 3,5 de la primera version. (o_o)
     *
     * <p><b>Y el numero sube con la conducta, no contra ella.</b> Mientras se clavaba, 3,5 eran un
     * area que el jugador veia venir; ahora el creeper camina mientras carga, asi que la
     * <em>posicion</em> del pulso es una pregunta abierta y el area tiene que perdonar ese
     * movimiento. El que se va derecho lo come igual; el que corre al costado todavia sale.</p>
     */
    private static final double CRADLE_RADIUS = 4.5D;

    /**
     * El amplificador de la lentitud mientras carga: <b>Slowness II</b>. (o_o)
     *
     * <p><b>Slowness V lo dejaba en el 65 % y no alcanzaba ni a un jugador que camina.</b> Se suma
     * al Speed II que trae todo infestado: con Slowness II queda practicamente a su velocidad
     * normal, que es lo que hace que la crisalida sea una persecucion y no una torreta. La contra
     * sigue siendo el pie -- pero ahora hay que moverse. (o_o)</p>
     */
    private static final int CRADLE_SLOW = 2;

    /** El dano del pulso: bajo, porque lo que cobra es el empujon y la oscuridad. (o_o) */
    private static final float CRADLE_DAMAGE = 3.0F;

    /** Lo que dura la oscuridad. (o_o) */
    private static final int CRADLE_DARKNESS = 160;

    /**
     * La Crisalida: <b>el creeper no explota, se enciende y persigue mas lento</b>. (o_o)
     *
     * <p><b>El creeper de vanilla es un creeper mejorado, y eso estaba mal.</b> Con la explosion
     * sin romper bloques y sin lastimar a los suyos, el infestado hacia lo mismo que el original
     * pero gratis. Ahora hace otra cosa: se <em>enciende</em> a siete bloques, camina detras del
     * jugador al 65 % de su velocidad durante tres segundos con un anillo que crece, y revienta en
     * un <b>pulso de piso</b> -- dano bajo, empujon fuerte, oscuridad ocho segundos y dos sensores
     * sembrados. No rompe nada, y el que se va caminando o salta no lo come. (o_o)</p>
     *
     * <p><b>Ya no se clava, y la vuelta tiene playtest.</b> La primera version lo congelaba
     * ({@code setNoAi(true)} + delta en cero) para que la carga fuese un aviso quieto. Se leia como
     * una torreta: se rodea, se mata y el ataque no llega nunca. Ahora la crisalida <em>persigue</em>
     * mientras carga, asi que la amenaza es que se te pega -- y la contra sigue siendo el pie. Un
     * creeper que se detiene no persigue a nadie.</p>
     *
     * <p><b>La mecha de vanilla queda apagada todos los ticks</b> ({@code setSwellDir(-1)}), asi
     * que el jugador nunca ve el "ssss" del creeper: lo que ve es la carga, que si se puede leer.
     * (o_o)</p>
     */
    private static void tickCradle(ServerLevel level,
                                   net.minecraft.world.entity.monster.Creeper creeper, Warden warden) {
        // **La mecha de vanilla no existe para un infestado.** (o_o)
        creeper.setSwellDir(-1);
        long until = WardenStore.cradleUntil(creeper);
        if (until <= 0L) {
            Player player = nearestPlayer(level, creeper, 16.0D);
            if (player == null || creeper.distanceTo(player) > CRADLE_TRIGGER) {
                return;
            }
            WardenStore.setCradleUntil(creeper, level.getGameTime() + CRADLE_TICKS);
            // **Se enciende y SIGUE.** El `setNoAi(false)` es el salvavidas de un creeper que
            // quedo clavado por la version anterior y se guardo asi en el mundo. (o_o)
            creeper.setNoAi(false);
            creeper.setTarget(player);
            creeper.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    CRADLE_TICKS + 100, CRADLE_SLOW, false, false));
            level.playSound(null, creeper.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE,
                    SoundSource.HOSTILE, 2.2F, 0.5F);
            return;
        }
        // **Mientras carga, camina.** El anillo se mueve con el, asi que el aviso sigue al cuerpo
        // en vez de quedarse en el punto donde se encendio. (o_o)
        long remaining = until - level.getGameTime();
        if (remaining > 0L) {
            if (creeper.tickCount % 5 == 0) {
                float progress = 1.0F - remaining / (float) CRADLE_TICKS;
                level.playSound(null, creeper.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE,
                        SoundSource.HOSTILE, 1.0F + progress, 0.55F + 0.65F * progress);
                if (ServerConfig.particles()) {
                    cradleRing(level, creeper, progress);
                }
            }
            return;
        }
        WardenStore.setCradleUntil(creeper, 0L);
        // **El freno se va con el pulso.** Si el creeper sobrevive, vuelve a perseguir a su ritmo.
        creeper.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        cradlePulse(level, creeper, warden);
    }

    /** El anillo que se cierra sobre el creeper durante la carga. (o_o) */
    private static void cradleRing(ServerLevel level,
                                   net.minecraft.world.entity.monster.Creeper creeper,
                                   float progress) {
        double radius = CRADLE_RADIUS * (1.25D - 0.25D * progress);
        double y = creeper.getY() + 0.12D;
        int points = 20;
        for (int index = 0; index < points; index++) {
            double angle = Math.PI * 2.0D * index / points;
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    creeper.getX() + Math.cos(angle) * radius, y,
                    creeper.getZ() + Math.sin(angle) * radius, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    /** El pulso: dano bajo, empujon fuerte, oscuridad y dos sensores. Y se va sin estallar. (o_o) */
    private static void cradlePulse(ServerLevel level,
                                    net.minecraft.world.entity.monster.Creeper creeper,
                                    Warden warden) {
        DamageSource source = level.damageSources().mobAttack(warden);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                creeper.getBoundingBox().inflate(CRADLE_RADIUS))) {
            if (victim == warden || victim.isSpectator() || !victim.isAlive()
                    || victim instanceof Warden || WardenStore.infested(victim)) {
                continue;
            }
            if (victim.distanceTo(creeper) > CRADLE_RADIUS) {
                continue;
            }
            // **El pulso es del PISO.** Un cuerpo en el aire lo salta, igual que la ola del
            // pisoton: es la contra que el ataque comparte con el resto del kit. (o_o)
            if (!victim.onGround() && !victim.isInWater()) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (!victim.hurt(source, CRADLE_DAMAGE)) {
                continue;
            }
            Vec3 away = victim.position().subtract(creeper.position());
            Vec3 flat = new Vec3(away.x, 0.0D, away.z);
            if (flat.lengthSqr() < 0.01D) {
                flat = new Vec3(1.0D, 0.0D, 0.0D);
            }
            flat = flat.normalize();
            victim.knockback(0.9D, flat.x, flat.z);
            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, 0.6D, 0.0D));
            victim.hurtMarked = true;
            victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, CRADLE_DARKNESS, 0,
                    false, false));
        }
        level.playSound(null, creeper.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                SoundSource.HOSTILE, 2.4F, 0.7F);
        level.playSound(null, creeper.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM,
                SoundSource.HOSTILE, 2.0F, 0.6F);
        Shake.around(level, creeper.getX(), creeper.getY() + 1.0D, creeper.getZ(),
                ShakeKind.EXPLOSION);
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, creeper.getX(),
                    creeper.getY() + 0.6D, creeper.getZ(), 40, 1.2D, 0.5D, 1.2D, 0.02D);
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, creeper.getX(),
                    creeper.getY() + 0.4D, creeper.getZ(), 24, 1.0D, 0.3D, 1.0D, 0.03D);
            cradleRing(level, creeper, 1.0F);
        }
        BlockPos at = creeper.blockPosition();
        WardenHorde.plantSensor(level, at, 4, level.getRandom());
        WardenHorde.plantSensor(level, at, 4, level.getRandom());
        creeper.discard();
    }

    // --- el acarreador: mueve el enjambre -----------------------------------------------------

    /** Ticks entre acarreos: el enjambre no puede teletransportarse entero. (o_o) */
    private static final int CARRIER_COOLDOWN = 100;

    /** Lo lejos que busca carga. (o_o) */
    private static final double CARRIER_RANGE = 20.0D;

    /** A que distancia del jugador la deja. (o_o) */
    private static final double CARRIER_DROP = 5.0D;

    /** Desde donde vale la pena mover a un infestado (mas cerca ya esta en la pelea). (o_o) */
    private static final double CARRIER_MIN_GAP = 10.0D;

    /**
     * El Acarreador: <b>no te ataca, te trae el enjambre</b>. (o_o)
     *
     * <p><b>Resuelve el problema real de la horda: no llega.</b> Detras de una pared o arriba de un
     * techo, los zombis se quedan abajo golpeando el aire. Cada {@link #CARRIER_COOLDOWN} ticks el
     * enderman toma al infestado mas lejano y lo deja a cinco bloques del jugador. (o_o)</p>
     *
     * <p><b>La contra es la de su propio bicho: mirarlo.</b> Un enderman no teleporta si lo estas
     * mirando, y aca se respeta tal cual (cono de treinta grados + linea de vision). El jugador que
     * lo encara le corta el acarreo, y el que mira para otro lado se encuentra la mitad del enjambre
     * encima. (o_o)</p>
     */
    private static void tickCarrier(ServerLevel level,
                                    net.minecraft.world.entity.monster.EnderMan enderman) {
        if (enderman.tickCount % 20 != 0) {
            return;
        }
        Player player = nearestPlayer(level, enderman, 24.0D);
        if (player == null || staredAt(player, enderman)) {
            return;
        }
        if (enderman.tickCount % CARRIER_COOLDOWN != 0) {
            return;
        }
        List<Mob> pack = level.getEntitiesOfClass(Mob.class,
                enderman.getBoundingBox().inflate(CARRIER_RANGE),
                mob -> WardenStore.infested(mob) && mob != enderman
                        && mob.distanceToSqr(player) > CARRIER_MIN_GAP * CARRIER_MIN_GAP);
        if (pack.isEmpty()) {
            return;
        }
        Mob load = pack.get(level.getRandom().nextInt(pack.size()));
        Vec3 from = load.position();
        double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
        double x = player.getX() + Math.cos(angle) * CARRIER_DROP;
        double z = player.getZ() + Math.sin(angle) * CARRIER_DROP;
        if (!load.randomTeleport(x, player.getY() + 1.0D, z, true)) {
            return;
        }
        level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.HOSTILE, 1.0F, 0.6F);
        level.playSound(null, load.getX(), load.getY(), load.getZ(), SoundEvents.ENDERMAN_TELEPORT,
                SoundSource.HOSTILE, 1.0F, 0.8F);
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y + 0.6D, from.z,
                    12, 0.3D, 0.4D, 0.3D, 0.02D);
            level.sendParticles(ParticleTypes.SCULK_SOUL, load.getX(), load.getY() + 0.6D,
                    load.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.02D);
        }
    }

    /** Si el jugador lo esta encarando: el cono de treinta grados del enderman de vanilla. (o_o) */
    private static boolean staredAt(Player player, LivingEntity target) {
        Vec3 toTarget = target.getEyePosition().subtract(player.getEyePosition());
        if (toTarget.lengthSqr() < 0.01D) {
            return false;
        }
        return player.getViewVector(1.0F).dot(toTarget.normalize()) > 0.86D
                && player.hasLineOfSight(target);
    }

    /** El jugador peleable mas cercano a una criatura. (o_o) */
    private static Player nearestPlayer(ServerLevel level, Entity at, double radius) {
        return level.getNearestPlayer(at.getX(), at.getY(), at.getZ(), radius,
                WardenEngine::attackable);
    }

    /**
     * Los mobs que no son del Warden le huyen: un empujon de navegacion lejos y el target borrado.
     * (o_o)
     *
     * <p><b>No es IA nueva: es reusar la que ya tienen.</b> Cada {@code fleeInterval} ticks se les
     * pone un destino a ocho bloques de distancia y se les limpia el objetivo. Los infestados y el
     * propio Warden quedan afuera; el resto (animales, aldeanos y hostiles por igual) corre, que es
     * lo que hace que la corrupcion se lea como una marea y no como un buff de area. (o_o)</p>
     */
    private static void scareTheLiving(ServerLevel level, Warden warden, WardenTuning tuning) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class,
                warden.getBoundingBox().inflate(tuning.fleeRadius()))) {
            if (mob == warden || !mob.isAlive() || mob.isPassenger() || WardenStore.infested(mob)
                    // **Los golems de hierro no huyen** y los illagers los maneja `WardenIllagers`
                    // (el grupo sano pelea; el debil huye en el acto). (o_o)
                    || mob instanceof net.minecraft.world.entity.animal.IronGolem
                    || mob instanceof net.minecraft.world.entity.monster.AbstractIllager) {
                continue;
            }
            Vec3 away = mob.position().subtract(warden.position());
            Vec3 flat = new Vec3(away.x, 0.0D, away.z);
            if (flat.lengthSqr() < 0.01D) {
                flat = new Vec3(1.0D, 0.0D, 0.0D);
            }
            Vec3 to = mob.position().add(flat.normalize().scale(8.0D));
            mob.getNavigation().moveTo(to.x, to.y, to.z, 1.25D);
            mob.setTarget(null);
        }
    }

    /**
     * Lo que un sensor disparado le cuenta al Warden: <b>cuantos y donde</b>. (o_o)
     *
     * <p>Un entero no alcanzaba. El conteo servia para el medidor; la posicion es la que convierte
     * el sensor en informacion ("el ruido esta ALLI") y no en un simple empujon de aggro. `NONE`
     * es el valor de todos los ticks en que no toca barrer, para no asignar nada. (o_o)</p>
     */
    private record Cue(int count, BlockPos at) {

        private static final Cue NONE = new Cue(0, BlockPos.ZERO);

        private boolean found() {
            return count > 0;
        }
    }

    /**
     * Cuantos sensores de sculk activos hay alrededor del Warden, y donde esta el primero. (o_o)
     *
     * <p><b>El barrido va alrededor del WARDEN, no del jugador.</b> Los sensores se siembran cerca
     * de el (son su red, no una trampa del mapa) y el radio y la pausa son fijos y chicos: ocho
     * bloques cada segundo es una lectura barata comparada con un evento por vibracion. (o_o)</p>
     */
    private static Cue scanSensors(ServerLevel level, Warden warden) {
        BlockPos center = warden.blockPosition();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int count = 0;
        BlockPos first = BlockPos.ZERO;
        for (int dx = -SENSOR_SCAN_RADIUS; dx <= SENSOR_SCAN_RADIUS; dx++) {
            for (int dy = -SENSOR_SCAN_RADIUS; dy <= SENSOR_SCAN_RADIUS; dy++) {
                for (int dz = -SENSOR_SCAN_RADIUS; dz <= SENSOR_SCAN_RADIUS; dz++) {
                    cursor.setWithOffset(center, dx, dy, dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.is(Blocks.SCULK_SENSOR)
                            && state.getValue(SculkSensorBlock.PHASE) == SculkSensorPhase.ACTIVE) {
                        if (count == 0) {
                            first = cursor.immutable();
                        }
                        count++;
                        if (count >= SENSOR_MAX_AT_ONCE) {
                            return new Cue(count, first);
                        }
                    }
                }
            }
        }
        return count == 0 ? Cue.NONE : new Cue(count, first);
    }

    /**
     * Corta un ataque de caza a mobs y borra sus relojes. (o_o)
     *
     * <p>Si el mob muere, se infesta o se aleja a 30+ bloques a mitad de la telegrafia, el clip y
     * el estado no pueden quedar colgados en el cuerpo para el proximo objetivo. (o_o)</p>
     */
    private static WardenPhase cancelHuntAttack(Warden warden, WardenPhase phase) {
        if (phase.attack().isNone() && phase.attackTicks() <= 0) {
            return phase;
        }
        EntityAnimations.stop(warden);
        return phase.withAttack(WardenAttack.NONE, 0);
    }

    /**
     * La caza de mobs del escondite: <b>reloj del ataque, y solo zarcillos o vomito cuando no
     * llega el cuerpo a cuerpo</b>. (o_o)
     *
     * <p><b>Por que vive aca y no en {@code tickBoss}.</b> La fase 1 no elige ataques: sus
     * unicas armas eran el melee de vanilla y la excavacion del jefe. Contra un mob que corre o
     * se refugia, el Warden caminaba sin hacer nada; esta pasada minima le da las dos habilidades
     * que no necesitan al jugador para funcionar (los zarcillos y el gob) y respeta el mismo reloj
     * de telegrafia/disparo, el aviso al cliente y el enfriamiento por habilidad. La lanza sonica
     * queda afuera porque su efecto es el control mental de un jugador. (o_o)</p>
     *
     * <p><b>Solo a distancia de cuerpo a cuerpo para arriba y con linea de vista.</b> Mas cerca el
     * golpe de vanilla ya alcanza; detras de una pared lo que toca es excavar, no lanzar una
     * habilidad contra el muro; y nunca se dispara contra algo a 30+ bloques. (o_o)</p>
     */
    private static WardenPhase tickMobHunt(ServerLevel level, Warden warden, WardenTuning tuning,
                                           WardenPhase phase, LivingEntity target,
                                           RandomSource random) {
        WardenAttack attack = phase.attack();
        if (!attack.isNone()) {
            if (target == null || !target.isAlive()) {
                EntityAnimations.stop(warden);
                return phase.withAttack(WardenAttack.NONE, 0);
            }
            int remaining = phase.attackTicks() - 1;
            int elapsed = attack.totalTicks() - remaining;
            boolean inActiveWindow = elapsed >= attack.telegraphTicks()
                    && elapsed < attack.telegraphTicks() + attack.activeTicks();
            if (elapsed <= attack.telegraphTicks() && elapsed % TELL_INTERVAL == 0) {
                WardenAttacks.sendTell(level, warden, attack, attack.telegraphTicks() - elapsed);
            }
            if (elapsed == attack.telegraphTicks()) {
                WardenAttacks.fire(level, warden, target, attack, tuning);
            }
            if (inActiveWindow
                    && WardenAttacks.active(level, warden, target, attack, tuning, elapsed)) {
                return phase.withAttack(WardenAttack.NONE, MOB_HUNT_COOLDOWN_TICKS);
            }
            if (remaining <= 0) {
                return phase.withAttack(WardenAttack.NONE, MOB_HUNT_COOLDOWN_TICKS);
            }
            return phase.withAttack(attack, remaining);
        }
        if (phase.attackTicks() > 0) {
            return phase.withAttack(WardenAttack.NONE, phase.attackTicks() - 1);
        }
        if (target == null || !warden.onGround()) {
            return phase;
        }
        double distance = warden.distanceTo(target);
        // Cuerpo a cuerpo: el golpe de vanilla ya alcanza (el melee de la fase 1 no esta apagado).
        if (distance <= WardenAttacks.MAUL_REACH || distance > MOB_CHASE_RADIUS) {
            return phase;
        }
        // Detras de una pared no se tira una habilidad: para eso esta la excavacion.
        if (!warden.hasLineOfSight(target)) {
            return phase;
        }
        long now = level.getGameTime();
        int available = availableMask(warden, now);
        WardenAttack pick = null;
        int candidates = 0;
        for (WardenAttack candidate : MOB_HUNT_ATTACKS) {
            if ((available & candidate.bit()) == 0 || !candidate.fits(distance, tuning)) {
                continue;
            }
            candidates++;
            if (random.nextInt(candidates) == 0) {
                pick = candidate;
            }
        }
        if (pick == null) {
            return phase;
        }
        WardenStore.markAbilityUsed(warden, pick, now);
        WardenAttacks.telegraph(level, warden, pick);
        LOG.debug("[warden] caza: ataque {} a mob {} a {} bloques", pick, target.getId(),
                Math.round(distance));
        return phase.withAttack(pick, pick.totalTicks());
    }

    /** Borra la memoria de objetivo del brain. En el Warden esa memoria ES el target. (o_o) */
    private static void clearAttackTarget(Warden warden) {
        warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        // **La memoria del rugido de vanilla tampoco sobrevive.** Sin esto, el cerebro en IDLE
        // veia furia >= 80 con el target borrado y disparaba la actividad ROAR. (o_o)
        warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
    }

    /**
     * Apunta al Warden a un objetivo y <b>lo enoja de verdad</b>. (o_o)
     *
     * <p><b>Sin la furia vanilla la actividad FIGHT borra el target en el tick siguiente.</b>
     * `WardenAi` registra `StopAttackingIfTargetInvalid` con la condicion
     * `!getAngerLevel().isAngry()`, y `getAngerLevel()` lee la furia del objetivo actual (necesita
     * 80+). El motor escribe {@code ATTACK_TARGET}; esta puerta sube la furia a 100 para que el
     * cerebro lo respete tanto en el escondite (caza de mobs) como en la pelea de jefe. (o_o)</p>
     *
     * <p><b>Un cambio de objetivo suena, no ruge.</b> La actividad {@code Roar} de vanilla (pose
     * ROARING 40 ticks + WARDEN_ROAR a los 25) interrumpia la pelea y dejaba al jefe sin atacar
     * cada vez que el target cambiaba; ahora la conducta se apaga en el rework
     * ({@code RoarBehaviorMixin}) y aca queda un gruñido corto que marca el cambio. (o_o)</p>
     */
    private static void focus(Warden warden, LivingEntity target) {
        if (target == null) {
            return;
        }
        LivingEntity previous = warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET)
                .orElse(null);
        // **Elimina cualquier resto de la conducta de rugido.** (o_o)
        warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
        warden.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        warden.increaseAngerAt(target, 100, false);
        if (previous != null && previous != target) {
            // Un gruñido seco del cambio de objetivo: identifica al nuevo blanco sin tocar la
            // pose ni interrumpir el ataque en curso. (o_o)
            warden.playSound(SoundEvents.WARDEN_ANGRY, 1.4F, 1.4F);
        }
    }

    private static void addAggro(Warden warden, int amount) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        WardenPhase phase = WardenStore.phase(warden);
        // Refrescar la gracia: un ruido nuevo (golpe a un infestado, muerte de uno) es presencia
        // de jugador ahora, y el reloj de calma se recarga. (o_o)
        WardenStore.setPhase(warden, phase
                .withAggro(WardenRules.addAggro(phase.aggro(), amount))
                .withTimers(tuning.aggroCalmTicks(), phase.mobCalm(), 0));
    }

    /** La racha de sonidos por jugador: cuantos seguidos y cuando fue el ultimo. (o_o) */
    private record SoundStreak(int streak, long lastTick) {
    }

    /** Rachas de sonidos (solo hilo del servidor); se limpian al apagar el servidor. (o_o) */
    private static final java.util.Map<java.util.UUID, SoundStreak> SOUND_STREAKS =
            new java.util.HashMap<>();

    /** Ticks minimos entre dos senales visuales/sonoras del Warden a un ruido. (o_o) */
    private static final int SOUND_SIGNAL_COOLDOWN_TICKS = 10;

    /** Hasta que tick cada Warden ya emitio su senal por un ruido (anti-spam). (o_o) */
    private static final java.util.Map<java.util.UUID, Long> SOUND_SIGNAL_UNTIL =
            new java.util.HashMap<>();

    /** El servidor se apago: las rachas de sonido no son de otro mundo. (o_o) */
    public static void clearSoundHistory() {
        SOUND_STREAKS.clear();
        SOUND_SIGNAL_UNTIL.clear();
    }

    /**
     * Un sonido del jugador que el Warden puede oir: <b>suma aggro con racha</b>. (o_o)
     *
     * <p><b>Sonidos seguidos en menos de 3 s pagan bono creciente.</b> La ventana se reinicia
     * con cada sonido; tras 3 s de silencio la racha vuelve a uno y el sonido paga la base. El
     * bono lo calcula {@link WardenRules#soundThreat(int, int)} y el evento entra a la tabla de
     * amenaza y al medidor de la fase a la vez, para que el target y el HUD se enteren ya. (o_o)</p>
     *
     * @param baseThreat lo que pesa el sonido sin racha
     */
    public static void onPlayerSound(ServerLevel level, Player player, int baseThreat) {
        if (player == null || baseThreat <= 0 || !attackable(player)) {
            return;
        }
        onSound(level, player, player.getX(), player.getY(), player.getZ(), baseThreat);
    }

    /**
     * Una caida fuerte del jugador: <b>sonido pesado</b>. (o_o)
     *
     * <p>Cuanta mas distancia (mas dano de caida), mas aggro. Las caidas chicas (menos de dos de
     * dano) no suenan. (o_o)</p>
     */
    public static void onHardFall(ServerLevel level, Player player, float damage) {
        if (player == null || damage < 2.0F) {
            return;
        }
        int base = Math.min(50, SOUND_HARD_FALL_THREAT + Math.round(damage * 2.0F));
        onPlayerSound(level, player, base);
    }

    /**
     * Una explosion: <b>el sonido mas pesado del juego</b>, atribuido hacia un jugador. (o_o)
     *
     * <p>Si el que exploto es un infestado (su propio Creeper de Sculk) no cuenta: el jefe no se
     * enoja consigo mismo. Si no hay un jugador claro, se le atribuye al mas cercano al estallido
     * (dieciséis bloques). (o_o)</p>
     */
    public static void onExplosionNoise(ServerLevel level, Entity source, List<BlockPos> blocks,
                                        List<Entity> victims) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()
                || (source != null && (source instanceof Warden || WardenStore.infested(source)))) {
            return;
        }
        Vec3 at = null;
        if (source != null) {
            at = source.position();
        } else if (victims != null && !victims.isEmpty()) {
            at = victims.get(0).position();
        } else if (blocks != null && !blocks.isEmpty()) {
            at = Vec3.atCenterOf(blocks.get(0));
        }
        if (at == null) {
            return;
        }
        Player player = source instanceof Player p && attackable(p) ? p : null;
        if (player == null) {
            player = level.getNearestPlayer(at.x, at.y, at.z, 16.0D, WardenEngine::attackable);
        }
        if (player == null) {
            return;
        }
        onSound(level, player, at.x, at.y, at.z, SOUND_EXPLOSION_THREAT);
    }

    /** Aplica la racha y reparte el sonido a todos los Wardens que lo oyen. (o_o) */
    private static void onSound(ServerLevel level, Player player, double x, double y, double z,
                                int baseThreat) {
        WardenTuning tuning = ServerConfig.wardenTuning();
        if (!tuning.enabled()) {
            return;
        }
        long now = level.getGameTime();
        SoundStreak previous = SOUND_STREAKS.get(player.getUUID());
        int streak = WardenRules.soundStreak(previous == null ? 0 : previous.streak(),
                previous == null ? -1L : previous.lastTick(), now);
        SOUND_STREAKS.put(player.getUUID(), new SoundStreak(streak, now));
        int threat = WardenRules.soundThreat(baseThreat, streak);
        double radius = tuning.hearingBlocks();
        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        for (Warden target : level.getEntitiesOfClass(Warden.class, box, Warden::isAlive)) {
            com.cortes.combat.boss.BossTargeting.gainPlayerThreat(target, player, threat, now);
            addAggro(target, threat);
            signalHeardSound(level, target, x, y, z, threat, now);
        }
    }

    /**
     * La senal de que el Warden oyo el ruido: <b>no es solo un numero en el medidor</b>. (o_o)
     *
     * <p><b>Un gruñido de escucha, un pulso de sculk en el cuerpo y en el origen, y el ojo y el
     * paso girados hacia el sonido.</b> Es lo mismo que pasa cuando un sensor de sculk dispara una
     * pista o cuando un infestado delata: el jugador ve y oye que el jefe se entero. Sin esto, los
     * sonidos nuevos subian el aggro en silencio y se sentian desconectados del resto del gameplay.
     * (^_^)</p>
     *
     * <p>El sonido y las particulas tienen un cooldown corto por Warden para que una rafaga de
     * disparos no lo convierta en una ametralladora de gruñidos; el giro y la navegacion se
     * actualizan con cada ruido. En la pelea de jefe (con objetivo) solo mira, no suelta el
     * objetivo; en el escondite camina hacia el ruido como hacia la pista de un sensor. (o_o)</p>
     */
    private static void signalHeardSound(ServerLevel level, Warden warden, double x, double y,
                                         double z, int threat, long now) {
        Long until = SOUND_SIGNAL_UNTIL.get(warden.getUUID());
        boolean fresh = until == null || now >= until;
        if (fresh) {
            SOUND_SIGNAL_UNTIL.put(warden.getUUID(), now + SOUND_SIGNAL_COOLDOWN_TICKS);
            // Los ruidos pesados suenan mas graves: el oido distingue un tiro de un paso. (o_o)
            float pitch = threat >= SOUND_ARCABUZ_SHOT_THREAT ? 0.75F : 1.0F;
            warden.playSound(SoundEvents.WARDEN_LISTENING_ANGRY, 2.2F, pitch);
            if (ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(),
                        warden.getY() + warden.getBbHeight() * 0.8D, warden.getZ(),
                        12, 0.35D, 0.35D, 0.35D, 0.015D);
                level.sendParticles(ParticleTypes.SCULK_SOUL, x, y + 0.3D, z,
                        16, 0.5D, 0.4D, 0.5D, 0.02D);
            }
        }
        // **La cabeza y el paso van hacia el ruido.** Con objetivo solo mira; sin objetivo, la
        // misma navegacion directa que usa la pista de un sensor. (o_o)
        warden.getLookControl().setLookAt(x, y + 0.5D, z, 30.0F, 30.0F);
        if (warden.getTarget() == null) {
            warden.getNavigation().moveTo(x, y, z, PRE_AGGRO_SPEED);
        }
        // **El cliente se entera en el acto**: el corazon acelera en el mismo tick del ruido. (o_o)
        WardenPhase after = WardenStore.phase(warden);
        if (after.hiding()) {
            sendAggro(warden, after.aggro());
        }
    }

    /** El Warden que recluto a este infestado, si sigue vivo y dentro de la correa. (o_o) */
    private static Warden homeWarden(ServerLevel level, Mob mob) {
        int id = WardenStore.homeWarden(mob);
        if (id <= 0) {
            return null;
        }
        Entity entity = level.getEntity(id);
        if (entity instanceof Warden warden && warden.isAlive()
                && warden.distanceToSqr(mob) <= INFESTED_KEEP_RADIUS * INFESTED_KEEP_RADIUS) {
            return warden;
        }
        return null;
    }

    private static Warden nearestWarden(ServerLevel level, LivingEntity from, double radius) {
        Warden best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Warden candidate : level.getEntitiesOfClass(Warden.class,
                from.getBoundingBox().inflate(radius))) {
            double distance = candidate.distanceToSqr(from);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private static int randomBetween(RandomSource random, int min, int max) {
        int low = Math.min(min, max);
        int high = Math.max(min, max);
        return low + random.nextInt(high - low + 1);
    }
}
