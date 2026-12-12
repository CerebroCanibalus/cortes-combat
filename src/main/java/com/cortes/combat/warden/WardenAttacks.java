package com.cortes.combat.warden;

import com.cortes.combat.anim.EntityAnimations;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.fx.Shake;
import com.cortes.combat.fx.ShakeKind;
import com.cortes.combat.net.WardenTellPayload;
import com.cortes.combat.particle.SlashParticles;
import com.cortes.combat.particle.SlashSprite;
import com.cortes.combat.platform.CombatPackets;
import com.cortes.combat.registry.ModEntities;
import com.cortes.combat.registry.ModParticleTypes;
import com.cortes.combat.sound.CombatSounds;
import com.cortes.combat.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Los siete ataques de la fase 2, ya con mundo: sonidos, particulas, colmillos y dano. (o_o)
 *
 * <p><b>Que hace cada ataque lo decide el motor; aca solo se ejecuta.</b> {@link WardenAttack} trae
 * el reloj y {@link WardenRules} la eleccion, los dos puros y con test. Esta clase es la parte que
 * necesita el juego: se llama en tres momentos del ataque (el aviso, el disparo y cada tick del
 * tramo activo) y nada mas. (^_^)</p>
 *
 * <p><b>La garra, el pisoton y la embestida son {@code mobAttack}:</b> la armadura, las protecciones
 * y la guardia del mod cuentan, que es la promesa de la fase 2 ("la guardia lo come"). La lanza
 * sonica ya NO hace dano: es la habilidad de control mental. El haz se apunta a la posicion VIEJA
 * del jugador ({@link WardenAttack#aimLagTicks()}) y solo engancha si el trazo cruza su caja
 * actual; moverse esquiva. La cobertura y el parry son las otras dos contras. (o_o)</p>
 *
 * <p><b>Una sola entidad nueva: el zarcillo.</b> La pared de sculk ({@link SculkTendril}) no se
 * puede dibujar con particulas porque lastima y se salta, asi que tiene cuerpo propio. El resto ya
 * existe en el juego o en el mod: ceguera = {@code DARKNESS} y {@code BLINDNESS}; temblor = la tabla
 * {@link ShakeKind}; infestados = {@link WardenHorde}. (o_o)</p>
 */
public final class WardenAttacks {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /** Cada cuantos bloques cae una onda del haz dibujado. (o_o) */
    private static final double BEAM_RING_STEP = 2.0D;

    /** Margen de la caja del jugador para el veredicto del haz (esquiva justa, no de pixel). (o_o) */
    private static final double BEAM_HIT_MARGIN = 0.55D;

    /** El salto de la garra: velocidad horizontal, impulso vertical y radio del garrazo. (o_o) */
    private static final double LEAP_SPEED = 0.55D;
    private static final double LEAP_UP = 0.42D;

    /**
     * La distancia a la que el salto usa su impulso entero, y los topes del escalado. (o_o)
     *
     * <p><b>El salto ya no es un numero fijo.</b> Con el jugador a un bloque, el impulso completo
     * lo pasaba de largo y el garrazo caia detras; con el jugador a cinco, se quedaba corto. La
     * distancia manda: {@code LEAP_MIN_SCALE} es el brinco corto y {@code LEAP_MAX_SCALE} el techo
     * (un objetivo a diez bloques no se salta, se camina o se excava). (o_o)</p>
     */
    private static final double LEAP_FULL_BLOCKS = 4.0D;
    private static final double LEAP_MIN_SCALE = 0.30D;
    private static final double LEAP_MAX_SCALE = 1.15D;
    private static final double LEAP_HIT_RADIUS = 2.6D;
    private static final double LEAP_HIT_HEIGHT = 2.0D;

    /** Ticks minimos de vuelo antes de dar por aterrizado al Warden. (o_o) */
    private static final int LEAP_MIN_TICKS = 4;

    /**
     * Alcance del golpe basico: el reemplazo del melee de vanilla. (o_o)
     *
     * <p><b>3,3 y no 3,0: un 10 % mas, pedido por el playtest.</b> Con 3,0 el golpe entraba solo
     * cuando el Warden ya estaba encima y el cuerpo a cuerpo se leia como un empujon; el numero
     * acompana el brazo, que es largo. Y como el swing de vanilla se apaga en la fase 2
     * ({@code WardenNoVanillaMeleeMixin}), este es el unico alcance que decide si hay golpe. (o_o)</p>
     */
    public static final double MAUL_REACH = 3.3D;

    /**
     * El radio maximo de la ola: se sale caminando o se salta cuando pasa. (o_o)
     *
     * <p><b>13 y no 10: un 30 % mas, pedido por el playtest.</b> Diez bloques dejaban el ataque con
     * el alcance de un grito, no de un pisoton: el que estaba al borde del combate ni se enteraba.
     * El frente sigue corriendo a la misma cantidad de ticks (el paso se recalcula con el radio),
     * asi que el aviso no se estira con el alcance. (o_o)</p>
     */
    private static final double STOMP_RADIUS = 13.0D;

    /**
     * Cuanto mas rapido crece el frente que la version anterior: <b>30 %</b>. (o_o)
     *
     * <p>El paso se reparte sobre los ticks del tramo activo, asi que el frente corre a
     * {@code radio * 1,3 / activos} y llega al borde antes; el resto del tramo es cola sin cobro.
     * Con la velocidad vieja, diez bloques de ola en veinte ticks se leian como una ola lenta que se
     * podia mirar de cerca. (o_o)</p>
     */
    private static final double STOMP_SPEED = 1.3D;

    /** Altura a la que la ola deja de alcanzar: un cuerpo en el aire se libra. (o_o) */
    private static final double STOMP_CEILING = 4.0D;

    /** Puntos de la circunferencia del frente; cada tres va una chispa sonica. (o_o) */
    private static final int STOMP_RING_POINTS = 24;

    /** Puntos del anillo de carga, que se cierra sobre el Warden. (o_o) */
    private static final int STOMP_CHARGE_POINTS = 18;

    /** Cuantos zarcillos brotan como maximo en una linea: el techo de la pared. (o_o) */
    private static final int TENDRIL_MAX = 28;

    /** Cada cuantos bloques avanza la linea. <b>2,5 y no 2,0</b>: el zarcillo crecio un 25 %. (o_o) */
    private static final double TENDRIL_STEP = 2.5D;

    /**
     * Cuanto mas alla del jugador sigue creciendo la pared, en bloques. (o_o)
     *
     * <p><b>La pared no se detiene en tus pies.</b> Contar solo la distancia al objetivo ataba el
     * numero de brotes a lo cerca que estuvieras: a diez bloques eran siete y la linea se leia corta.
     * Sumando seis bloques de cola, el muro siempre tiene dos o tres picos detras del jugador que le
     * cortan la retirada, sin bajar la separacion entre brotes. (o_o)</p>
     */
    private static final double TENDRIL_OVERSHOOT = 6.0D;

    /** Cuanto se aparta del camino recto cada zarcillo: el zigzag. (o_o) */
    private static final double TENDRIL_ZIGZAG = 1.25D;

    /**
     * Ticks entre un brote y el siguiente: <b>el orden es la mitad de la lectura</b>. (o_o)
     *
     * <p><b>Uno por tick ahora que la linea mide treinta bloques.</b> Con catorce brotes y dos
     * ticks tardaba casi un segundo en cruzar veinte bloques y el ataque se leia lento; con uno por
     * tick el muro cruza treinta en un segundo y la fila sigue teniendo orden y arpegio. Sigue sin
     * ser una pared de golpe: cada brote tiene su tick, su sonido y su aviso. (o_o)</p>
     */
    private static final int TENDRIL_STAGGER = 1;

    /** Cuantas paredes puede llegar a tirar la rafaga con el jefe casi muerto. (o_o) */
    private static final int TENDRIL_WALLS_MAX = 5;

    /**
     * El abanico entre paredes de una misma rafaga, en grados. (o_o)
     *
     * <p><b>Sin abanico las cinco paredes son una sola.</b> La pared es una linea hacia un punto
     * congelado: cinco copias exactas se pisan y no se ven. Siete grados por pared abren hasta
     * catorce grados por lado con cinco, que a treinta bloques son unos siete bloques de ancho: la
     * rafaga cubre el paso, no solo la linea. (o_o)</p>
     */
    private static final double TENDRIL_FAN_DEGREES = 7.0D;

    /**
     * Cuanto se dobla la fila hacia el jugador en tiempo real, de cero a uno por indice. (o_o)
     *
     * <p><b>Sutil pero no tanto.</b> El jugador tiene que poder salir de la linea corriendo al
     * costado, y eso muere si cada brote persigue su posicion exacta; con 0,5 el que se movia
     * dejaba atras la mitad y se salvaba casi sin mirar. A 0,72 los ultimos brotes corrigen de
     * verdad y correrse sigue siendo la contra, pero hay que correrse. (o_o)</p>
     */
    private static final float TENDRIL_HOMING = 0.72F;

    /** El tono del primer zarcillo de la linea, y cuanto sube cada uno. (o_o) */
    private static final float TENDRIL_PITCH_BASE = 0.70F;
    private static final float TENDRIL_PITCH_STEP = 0.035F;

    /**
     * El radio del grito de la horda: solo los que estan encima. (o_o)
     *
     * <p><b>4 y no 5: un 20 % menos, pedido por el playtest.</b> La esfera de cinco bloques
     * aturdia desde una distancia en la que el jugador todavia se sentia afuera; el aviso dibuja
     * este mismo radio, asi que lo que se ve es lo que alcanza. (o_o)</p>
     */
    private static final double HORDE_STUN_RADIUS = 4.0D;

    /** Ticks de aturdimiento del grito: lentitud extrema y confusion. (o_o) */
    private static final int HORDE_STUN_TICKS = 40;

    /** Amplificador de la lentitud del aturdimiento (6 = lentitud VII, casi clavado). (o_o) */
    private static final int HORDE_STUN_SLOWNESS = 6;

    /** Radio y duracion de la ceguera que trae el grito. (o_o) */
    private static final double HORDE_BLIND_RADIUS = 24.0D;
    private static final int HORDE_BLIND_TICKS = 60;

    /** Intentos de invocacion del grito: mas que la camada normal, es su razon de ser. (o_o) */
    private static final int HORDE_SPAWNS = 6;

    /**
     * La velocidad de la embestida: <b>0,92 y no 1,15</b> (un 20 % menos, pedido por el playtest).
     * (o_o)
     *
     * <p><b>La carrera era una teletransportacion con particulas.</b> A 1,15 el Warden cruzaba los
     * ultimos metros antes de que el aviso terminara de leerse, y el giro de seis grados por tick
     * alcanzaba para pegar igual. Con 0,92 conserva la ventaja sobre su marcha (0,208) y el jugador
     * que corre al costado gana el angulo. (o_o)</p>
     */
    private static final double CHARGE_SPEED = 0.92D;

    /** El tope de giro de la embestida por tick: sigue un poco, no es teledirigida. (o_o) */
    private static final double CHARGE_TURN_DEGREES = 6.0D;

    /** La resistencia maxima de un bloque que la embestida rompe: adoquin si, obsidiana no. (o_o) */
    private static final float CHARGE_BREAK_RESISTANCE = 50.0F;

    /** A que alturas y a que distancia adelante muerde la embestida. (o_o) */
    private static final double[] CHARGE_BREAK_HEIGHTS = { 0.3D, 1.15D };
    private static final double[] CHARGE_BREAK_AHEAD = { 0.55D, 1.15D };

    /** El alcance del aviso de ataque: quien lo va a comer, no quien pasa. (o_o) */
    private static final double TELL_RANGE = 48.0D;

    /**
     * La rafaga del vomito: <b>cuatro gobs como maximo, uno cada dos ticks</b>. (o_o)
     *
     * <p><b>La secuencia es de 0,1 s y el ataque dura diez ticks.</b> Cuatro disparos en 0, 2, 4 y
     * 6 ticks entran en el tramo activo con margen; cada uno se apunta a la posicion del jugador de
     * hace 0,08 s, asi que si el jugador camina los cuatro caen en cuatro lugares distintos y la
     * rafaga barre el paso en vez de golpear un punto. (o_o)</p>
     */
    private static final int VOMIT_SHOTS_MAX = 4;

    /** Ticks entre gob y gob de la rafaga (0,1 s). (o_o) */
    private static final int VOMIT_STAGGER = 2;

    /** La debilidad que deja el haz: cinco segundos de debilidad I. (o_o) */
    private static final int LANCE_WEAKNESS_TICKS = 100;

    private WardenAttacks() {
    }

    /**
     * Un sonido <b>propio del mod</b> por nombre corto, con el pitch de la pieza. (o_o)
     *
     * <p><b>Los dos sonidos custom del Warden ya existian y no se usaban aca.</b>
     * {@code cortescombat:warden_guante_charge} y {@code cortescombat:sonic_beam} sonaban solo en
     * el guantelete del Guardian; el jefe tenia la version de vanilla. Un sonido declarado,
     * registrado y con archivo que nadie toca desde la entidad que lo inspiro es la mitad de
     * trabajo: estos son los mismos, en el bicho. (o_o)</p>
     *
     * <p>{@link CombatSounds#event} devuelve {@code null} solo si el nombre no parsea, y aca los
     * nombres son literales: la guarda esta para que un dia un typo sea silencio y no un crash en
     * el tick del jefe. (o_o)</p>
     */
    private static void own(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        SoundEvent event = CombatSounds.event("cortescombat:" + name);
        if (event != null) {
            level.playSound(null, at.x, at.y, at.z, event, SoundSource.HOSTILE, volume, pitch);
        }
    }

    /**
     * El aviso: lo que el jugador tiene que poder LEER antes de que duela. (o_o)
     *
     * <p>El sonido es la firma y el polvo de sculk en el pecho la confirmacion visual. Cada ataque
     * tiene el suyo para que el oido aprenda a distinguirlos sin mirar la barra de vida. (o_o)</p>
     */
    public static void telegraph(ServerLevel level, Warden warden, WardenAttack attack) {
        switch (attack) {
            case SONIC_LANCE -> {
                // **La carga es larga (dos segundos) y tiene su propio sonido.** El de vanilla dice
                // "hay algo en el pecho"; el custom del guantelete dice "esto ya lo viste antes en
                // tus manos". Las dos capas juntas son el aviso mas largo del kit. (o_o)
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE,
                        SoundSource.HOSTILE, 3.0F, 1.0F);
                own(level, chest(warden), "warden_guante_charge", 2.0F, 0.85F);
                // **Se planta y se arma.** La lanza era el unico ataque en el que el jefe podia
                // caminar mientras cargaba: el haz salia de un cuerpo en movimiento y el jugador no
                // tenia donde leerlo. La lentitud lo clava y el clip lo dice. (o_o)
                plantFor(warden, attack.telegraphTicks() + attack.activeTicks(), 6);
                // **La punteria NO se congela aca: sigue al jugador.** El veredicto se cierra 0,1 s
                // antes del disparo (ver `sonicLance`), asi que la linea del aviso tiene que moverse
                // con el objetivo o el jugador leeria un ataque que no va a salir. (o_o)
                Vec3 aim = lagged(warden.getTarget(), WardenAttack.SONIC_LANCE, true);
                WardenStore.setAim(warden, aim != null ? aim : chest(warden));
                EntityAnimations.play(warden, WardenAnimationIds.SONIC_LANCE,
                        attack.telegraphTicks() + attack.activeTicks());
            }
            case CLAW_SWEEP -> {
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ANGRY,
                        SoundSource.HOSTILE, 2.0F, 1.2F);
                // **El aviso es una carga, no un salto en movimiento.** El Warden se clava donde
                // esta y arma el brazo: el jugador tiene dieciocho ticks para salir del triangulo.
                // Antes saltaba caminando y el despegue llegaba sin aviso de cuerpo. (o_o)
                plantFor(warden, attack.telegraphTicks(), 5);
                // **La libreria de animaciones, no un payload del Warden.** El clip y la duracion
                // alcanzan; la definicion vive en el cliente. (o_o)
                EntityAnimations.play(warden, WardenAnimationIds.CLAW_LEAP,
                        attack.totalTicks());
            }
            case SCULK_TENDRILS -> {
                // **Dos capas y un pitch.** El clic del sensor de sculk es el que dice "brota", y
                // los chasquidos del zarcillo de vanilla lo confirman; el primero va un poco
                // grave para que la linea suene a algo grande. (o_o)
                level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_CLICKING,
                        SoundSource.HOSTILE, 1.4F, 0.8F);
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS,
                        SoundSource.HOSTILE, 1.6F, 1.05F);
                // **La fila sale de sus manos: se queda quieto mientras dura.** Y la linea se
                // congela aca, con el punto de los pies, para que los brotes caigan sobre el mismo
                // camino que el jugador vio armarse. (o_o)
                plantFor(warden, attack.telegraphTicks() + attack.activeTicks(), 6);
                Vec3 aim = lagged(warden.getTarget(), WardenAttack.SCULK_TENDRILS, false);
                if (aim != null) {
                    WardenStore.setAim(warden, aim);
                }
                EntityAnimations.play(warden, WardenAnimationIds.TENDRILS,
                        attack.telegraphTicks() + attack.activeTicks());
            }
            case SEISMIC_STOMP -> {
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_STEP,
                        SoundSource.HOSTILE, 4.0F, 0.6F);
                // **La carga se VE, y es de vanilla.** La pose ROARING yergue al bicho con los
                // brazos abiertos: es la animacion que el juego ya usa para el rugido, y leida
                // como "se prepara para pegar contra el piso" es exactamente lo que hace. Se
                // planta con lentitud para que el aviso no se lo lleve caminando. (o_o)
                warden.setPose(Pose.ROARING);
                warden.getNavigation().stop();
                warden.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        attack.telegraphTicks(), 3, false, false, false));
            }
            case HORDE_CALL -> {
                // **El grito se oye antes de verse.** El shrieker de sculk va grave (0,55) y el
                // rugido de vanilla agudo (1,25): las dos capas del sonido del jefe, y el grave es
                // el que dice "esto alcanza a los de al lado". (o_o)
                level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                        SoundSource.HOSTILE, 3.0F, 0.55F);
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ROAR,
                        SoundSource.HOSTILE, 3.0F, 1.25F);
                // **Inmovil durante el grito.** Se planta y la lentitud lo clava: si caminara
                // mientras grita, el aviso se lo llevaria andando y la ventana de castigo se
                // mudaria de lugar. (o_o)
                warden.getNavigation().stop();
                warden.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                        attack.telegraphTicks(), HORDE_STUN_SLOWNESS, false, false, false));
                EntityAnimations.play(warden, WardenAnimationIds.HORDE_CALL,
                        attack.telegraphTicks());
            }
            case CHARGE -> {
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_AGITATED,
                        SoundSource.HOSTILE, 2.4F, 1.35F);
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_STEP,
                        SoundSource.HOSTILE, 2.2F, 0.8F);
                // **Cabeza baja y brazos tapandola**: la silueta del aviso, distinta de la garra.
                // Cubre el aviso y la carrera, que es lo que dura el ataque de verdad. (o_o)
                EntityAnimations.play(warden, WardenAnimationIds.CHARGE,
                        attack.telegraphTicks() + attack.activeTicks());
            }
            case SCULK_VOMIT -> {
                // **Se detiene a cargar.** La carga se oye (sculk cargando) y el clip lo hecha
                // atras: el aviso es el cuerpo, no el proyectil. (o_o)
                level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE,
                        SoundSource.HOSTILE, 1.8F, 0.7F);
                // **Y el olfato.** El Warden aspira antes de escupir: es el sonido de vanilla que
                // dice "esta tomando aire" sin inventar nada. (o_o)
                level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_SNIFF,
                        SoundSource.HOSTILE, 1.6F, 0.8F);
                // **Se clava de verdad, mucho antes de disparar.** Antes solo frenaba la
                // navegacion y la lentitud caia durante el aviso; ahora usa el mismo `plantFor` que
                // la garra y los zarcillos (freno + WALK_TARGET borrado + lentitud VII) y dura
                // cuatro ticks mas que el aviso, asi el cuerpo no arranca justo cuando sale el gob.
                // (o_o)
                plantFor(warden, attack.telegraphTicks() + 4, 6);
                EntityAnimations.play(warden, WardenAnimationIds.VOMIT, attack.telegraphTicks());
                // **La nube de la garganta.** Un puff en el pecho para que el aviso tambien se lea
                // desde atras. (o_o)
                if (ServerConfig.particles()) {
                    Vec3 chest = chest(warden);
                    level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z,
                            20, 0.3D, 0.35D, 0.3D, 0.02D);
                    level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, chest.x, chest.y, chest.z,
                            10, 0.2D, 0.2D, 0.2D, 0.0D);
                }
            }
            default -> {
            }
        }
        if (ServerConfig.particles()) {
            Vec3 chest = chest(warden);
            level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 14,
                    0.3D, 0.4D, 0.3D, 0.02D);
        }
    }

    /** El momento en que el ataque hace lo suyo, despues de la telegrafia. (o_o) */
    public static int fire(ServerLevel level, Warden warden, LivingEntity target, WardenAttack attack,
                           WardenTuning tuning) {
        return switch (attack) {
            case CLAW_SWEEP -> {
                clawLeapStart(level, warden, target);
                yield 0;
            }
            // La lanza devuelve los ticks de control que consiguio; el motor los usa para frenar
            // al Warden mientras dura. (o_o)
            case SONIC_LANCE -> sonicLance(level, warden, target, tuning);
            // **Los zarcillos ya no brotan todos de una.** El disparo deja la linea lista y el
            // tramo activo los va sacando en fila, como los colmillos del evoker. (o_o)
            case SCULK_TENDRILS -> 0;
            case SEISMIC_STOMP -> {
                stompSlam(level, warden);
                yield 0;
            }
            case HORDE_CALL -> {
                horde(level, warden, tuning);
                yield 0;
            }
            case CHARGE -> {
                dash(level, warden, target);
                yield 0;
            }
            case SCULK_VOMIT -> {
                vomit(level, warden, target, tuning);
                yield 0;
            }
            // La mirada no hace nada de golpe: tira durante TODO el tramo activo. (o_o)
            default -> 0;
        };
    }

    /**
     * Un tick del tramo activo. Devuelve {@code true} si el ataque se corta ahi. (o_o)
     *
     * <p>{@code elapsed} se cuenta desde que empezo el ataque, asi que
     * {@code elapsed == attack.telegraphTicks()} es el primer tick activo. La lanza usa ese numero
     * para pegar un segundo pulso a mitad del haz; el resto lo ignora. (o_o)</p>
     */
    public static boolean active(ServerLevel level, Warden warden, LivingEntity target,
                                 WardenAttack attack, WardenTuning tuning, int elapsed) {
        return switch (attack) {
            case SONIC_LANCE -> lanceSustain(level, warden, elapsed);
            case CLAW_SWEEP -> clawLeapTick(level, warden, tuning, elapsed);
            case SEISMIC_STOMP -> stompWave(level, warden, attack, tuning, elapsed);
            case CHARGE -> charge(level, warden, target, tuning);
            case SCULK_TENDRILS -> tendrilsTick(level, warden, tuning, attack, elapsed);
            case SCULK_VOMIT -> vomitVolley(level, warden, target, tuning, attack, elapsed);
            default -> false;
        };
    }

    /**
     * <b>Planta al Warden mientras el ataque dura</b>: navegacion frenada y lentitud encima. (o_o)
     *
     * <p><b>La regla del genero es que el ataque se vea venir, y un cuerpo que camina mientras
     * carga no se ve venir.</b> El aviso de la garra, la lanza y los zarcillos estaba pensado sobre
     * una silueta quieta -- el brazo que sube, los brazos al pecho, las manos al piso -- y el jefe
     * la rompia andando. La lentitud cubre el tramo entero y el freno de navegacion lo deja en el
     * lugar donde el jugador lo leyo. (o_o)</p>
     */
    private static void plantFor(Warden warden, int ticks, int slowness) {
        warden.getNavigation().stop();
        warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        warden.setDeltaMovement(0.0D, warden.getDeltaMovement().y, 0.0D);
        warden.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                Math.max(1, ticks), slowness, false, false, false));
    }

    /**
     * La linea del aviso: <b>el camino congelado, dibujado antes de que pegue</b>. (o_o)
     *
     * <p>Es lo que convierte "esquivable" en algo que el jugador puede hacer: sin la linea, el
     * ataque se apunta a un punto que nadie ve y la unica salida es adivinar. Se dibuja con menos
     * densidad que el haz real para que la diferencia se lea (aviso tenue, golpe denso). (o_o)</p>
     */
    private static void drawPreview(ServerLevel level, Warden warden, Vec3 aim) {
        if (!ServerConfig.particles()) {
            return;
        }
        Vec3 from = chest(warden);
        Vec3 delta = aim.subtract(from);
        double length = delta.length();
        if (length < 0.5D) {
            return;
        }
        Vec3 step = delta.scale(1.0D / length);
        for (double travelled = 1.0D; travelled < length; travelled += 2.0D) {
            Vec3 at = from.add(step.scale(travelled));
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 1,
                    0.05D, 0.05D, 0.05D, 0.0D);
        }
    }

    /**
     * Manda el aviso del ataque a los que estan cerca. (o_o)
     *
     * <p>Va cada pocos ticks durante la telegrafia y no una vez: un paquete que se pierde dejaria
     * al cliente con un pecho que nunca deja de latir. El alcance es corto porque el aviso es para
     * el que lo va a comer, no para el que pasa. (o_o)</p>
     */
    public static void sendTell(ServerLevel level, Warden warden, WardenAttack attack, int remaining) {
        CombatPackets.sendToPlayersNear(level, null, warden.getX(), warden.getY() + 1.0D,
                warden.getZ(), TELL_RANGE, new WardenTellPayload(warden.getId(), attack.ordinal(),
                        remaining));
        // **La carga del pisoton se dibuja en el piso.** Cada refresco del aviso deja un anillo de
        // polvo que se cierra sobre el Warden; en el ultimo tramo casi lo toca y el golpe sale.
        // Asi la carga no depende de que el jugador mire la animacion del cuerpo. (o_o)
        if (attack == WardenAttack.SEISMIC_STOMP) {
            stompCharge(level, warden, remaining);
        }
        if (attack == WardenAttack.HORDE_CALL) {
            // **La esfera del grito se dibuja sobre el aviso, no encima del estruendo.** Es el
            // unico ataque cuya area no se ve de otra forma: el jugador tiene que saber que el
            // borde de los cinco bloques es el borde antes de que lo agarre. (o_o)
            hordeSphere(level, warden, remaining);
        }
        if (attack == WardenAttack.SCULK_VOMIT) {
            // **El arco y el charco.** El gob tarda en caer y se esquiva con un paso, pero solo si
            // se sabe DONDE cae: la parabola se dibuja cada refresco y el anillo marca el area del
            // veneno. (o_o)
            vomitPreview(level, warden, remaining);
        }

        // **Y la linea del aviso se ve y SIGUE al jugador.** La de la lanza se recalcula en cada
        // refresco (se cierra 0,1 s antes del disparo); la de los zarcillos sigue siendo el camino
        // que se congelo al empezar. (o_o)
        if (attack == WardenAttack.SONIC_LANCE) {
            Vec3 live = lagged(warden.getTarget(), attack, true);
            if (live != null) {
                WardenStore.setAim(warden, live);
                drawPreview(level, warden, live);
            }
        } else if (attack == WardenAttack.SCULK_TENDRILS) {
            Vec3 aim = WardenStore.aim(warden);
            if (aim != null) {
                drawPreview(level, warden, aim);
            }
        }
    }

    // --- 2. Lanza Sonica ---------------------------------------------------------------------

    /**
     * El haz que no hace dano: te obliga a caminar hacia el Warden. (o_o)
     *
     * <p><b>Se apunta a la posicion VIEJA del jugador.</b> El punto de mira es donde estaba hace
     * {@link WardenAttack#aimLagTicks()} ticks (0,5 s), no donde esta: un jugador que se mueve deja
     * atras el trazo y esquiva, que es la contra que este ataque no tenia. Si el trazo no cruza su
     * caja actual, no hay control aunque el haz se haya dibujado. (o_o)</p>
     *
     * <p><b>La cobertura sigue contando.</b> El haz se corta en el primer bloque, y sin linea de
     * vision al jugador no engancha. (o_o)</p>
     *
     * @return los ticks de control aplicados, o cero si el objetivo no era un jugador alcanzable.
     */
    private static int sonicLance(ServerLevel level, Warden warden, LivingEntity target,
                                  WardenTuning tuning) {
        // **El bloqueo es 0,1 s antes de disparar, no antes del aviso.** La linea del aviso siguio
        // al jugador durante dos segundos; aca se vuelve a calcular con el retraso de
        // `aimLagTicks` (2): lo que se congela es donde estaba hace un decimo de segundo, y mover
        // el cuerpo en ese decimo es la esquiva. (o_o)
        Vec3 aim = lagged(target, WardenAttack.SONIC_LANCE, true);
        if (aim != null) {
            warden.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, aim);
            // El tramo activo redibuja ESTA linea: el haz que sale es el que se cobro. (o_o)
            WardenStore.setAim(warden, aim);
        }
        Beam beam = aim != null ? beamTo(level, warden, aim) : beam(level, warden);
        draw(level, beam);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM,
                SoundSource.HOSTILE, 3.0F, 1.0F);
        // **Y el haz custom encima.** El de vanilla es el golpe; este es el zumbido largo que se
        // lleva el control mental y que ya usa el guantelete prestado. (o_o)
        own(level, beam.from(), "sonic_beam", 3.0F, 1.0F);
        Shake.around(level, warden.getX(), warden.getY() + 1.0D, warden.getZ(), ShakeKind.SONIC_BEAM);

        // **El veredicto, con el motivo.** El haz es la unica pieza del kit que puede quedar muda
        // sin romper nada: si el jugador no es un jugador, si no hay linea de vision, o si la linea
        // no lo cruza, no pasa nada y el log no lo dice. Un rechazo sin motivo es un bug que se
        // busca a ciegas. (o_o)
        String reject = null;
        if (!(target instanceof ServerPlayer player)) {
            reject = "el objetivo no es un jugador";
        } else if (!WardenEngine.attackable(player)) {
            reject = "el jugador es creativo o espectador";
        } else if (!player.isAlive()) {
            reject = "el jugador esta muerto";
        } else if (!warden.hasLineOfSight(player)) {
            reject = "sin linea de vision";
        } else if (warden.distanceTo(player) > WardenAttack.SONIC_LANCE.maxBlocks()) {
            reject = "fuera del alcance del haz";
        } else if (!beamHits(beam, player)) {
            reject = "la linea no lo cruza (se movio en el ultimo decimo)";
        }
        if (reject != null) {
            // **El objetivo puede ser nulo.** Un jugador que pasa a creativo (o muere) en pleno
            // aviso deja al brain sin `ATTACK_TARGET` y el motor llega aca con `null`; medir la
            // distancia sin preguntar era el NPE del playtest del 2026-12-11. (o_o)
            LOG.debug("[warden] lanza sonica sin enganchar: {} ({})", reject,
                    target == null ? "sin objetivo"
                            : "a " + Math.round(warden.distanceTo(target)) + " bloques");
            return 0;
        }
        ServerPlayer player = (ServerPlayer) target;
        int ticks = tuning.mindTicks();
        // **El golpe va ANTES del control, y no es un detalle de orden.** Recibir dano suelta el
        // control mental (`WardenEvents.onDamage` llama a `WardenMind.releaseIfControlled`), asi que
        // un haz que cobrara despues de enganchar se soltaria solo en el mismo tick. Primero el
        // golpe, despues la mano: el paseo dura lo que dice la config. (o_o)
        player.hurt(level.damageSources().mobAttack(warden), damage(warden, tuning.lanceDamage()));
        // **La debilidad es el castigo del control, no del haz.** Cinco segundos de debilidad I: el
        // jugador sale del paseo con el brazo flojo, y ese es el precio de haber comido el rayo.
        // (o_o)
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, LANCE_WEAKNESS_TICKS, 0,
                false, true, true));
        WardenMind.apply(player, warden, ticks);
        LOG.info("[warden] control mental en {} por {} ticks (linea cerrada 0,1 s antes)", 
                player.getName().getString(), ticks);
        // **La particula es la de vanilla.** El SONIC_BOOM es el sello visual del ataque: la del
        // mod es un anillo propio y aca el jugador tiene que reconocer el haz del Warden, no el del
        // guantelete prestado. (o_o)
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SONIC_BOOM, player.getX(),
                    player.getY() + player.getBbHeight() * 0.5D, player.getZ(),
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        return ticks;
    }

    /** El redibujo del tramo activo: el haz sigue apuntando a la linea que se cobro, sin volver a pegar. */
    private static boolean lanceSustain(ServerLevel level, Warden warden, int elapsed) {
        // **El cuerpo no se mueve mientras el haz existe.** La lentitud del aviso cubre el tramo
        // activo; aca se frena la navegacion por si el brain la retoma. (o_o)
        warden.getNavigation().stop();
        if (elapsed % 2 == 0) {
            Vec3 aim = WardenStore.aim(warden);
            if (aim == null) {
                aim = lagged(warden.getTarget(), WardenAttack.SONIC_LANCE, true);
            }
            draw(level, aim != null ? beamTo(level, warden, aim) : beam(level, warden));
        }
        return false;
    }

    // --- 3. Salto con Garra ------------------------------------------------------------------

    /**
     * El despegue: se agacha, se tira hacia el punto VIEJO del jugador y deja la direccion
     * congelada. (o_o)
     *
     * <p><b>La garra es un salto, no un golpe de pie.** La direccion se congela al despegar: si el
     * jugador se movio desde la posicion vieja, el Warden cae donde ya no esta y el garrazo no
     * conecta. Es la misma contra de punteria que el resto del kit, con 8 ticks de retraso. (o_o)</p>
     *
     * <p><b>Si no llega, sirve para acercarse.** El salto siempre se paga; el dano solo aparece si
     * el jugador sigue cerca del punto de caida. (o_o)</p>
     */
    private static void clawLeapStart(ServerLevel level, Warden warden, LivingEntity target) {
        Vec3 aim = lagged(target, WardenAttack.CLAW_SWEEP, false);
        Vec3 delta = aim == null ? Vec3.ZERO : aim.subtract(warden.position());
        Vec3 flat = new Vec3(delta.x, 0.0D, delta.z);
        if (flat.length() < 0.1D) {
            flat = warden.getLookAngle();
        }
        Vec3 direction = new Vec3(flat.x, 0.0D, flat.z).normalize();
        // **El salto mide la distancia, no siempre lo mismo.** Antes era un impulso fijo: con el
        // jugador pegado saltaba los mismos cuatro bloques y pasaba de largo. Ahora el impulso
        // escala con lo que hay que recorrer, con un piso (un brinco corto sigue pegando) y un
        // techo (no despega tres veces el alcance de la garra). (o_o)
        double reach = flat.length();
        double scale = Math.max(LEAP_MIN_SCALE, Math.min(LEAP_MAX_SCALE, reach / LEAP_FULL_BLOCKS));
        WardenStore.setLeap(warden, direction);
        warden.getNavigation().stop();
        warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        warden.setYRot((float) Math.toDegrees(Math.atan2(-direction.x, direction.z)));
        warden.setYHeadRot(warden.getYRot());
        warden.setDeltaMovement(direction.x * LEAP_SPEED * scale,
                LEAP_UP * Math.min(1.0D, scale), direction.z * LEAP_SPEED * scale);
        warden.hasImpulse = true;
        warden.hurtMarked = true;
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ANGRY,
                SoundSource.HOSTILE, 2.5F, 1.2F);
        // **El aire del despegue.** El barrido de vanilla, grave: no es un arma, es el cuerpo
        // tirandose. Sin esto el salto empieza en silencio y el unico aviso sonoro llega al
        // aterrizar, que es tarde. (o_o)
        level.playSound(null, warden.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.HOSTILE, 1.8F, 0.6F);
    }

    /**
     * El vuelo, tick a tick: mantiene la direccion, y al aterrizar (o al final del tramo) resuelve
     * el garrazo. (o_o)
     */
    private static boolean clawLeapTick(ServerLevel level, Warden warden, WardenTuning tuning,
                                        int elapsed) {
        Vec3 direction = WardenStore.leap(warden);
        if (direction == null) {
            return true;
        }
        warden.getNavigation().stop();
        warden.setDeltaMovement(direction.x * LEAP_SPEED, warden.getDeltaMovement().y,
                direction.z * LEAP_SPEED);
        warden.hurtMarked = true;

        int active = elapsed - WardenAttack.CLAW_SWEEP.telegraphTicks();
        boolean landed = active >= LEAP_MIN_TICKS && (warden.onGround() || warden.horizontalCollision);
        if (!landed && active < WardenAttack.CLAW_SWEEP.activeTicks() - 1) {
            return false;
        }
        clawLeapImpact(level, warden, tuning);
        WardenStore.clearLeap(warden);
        return true;
    }

    /**
     * El garrazo del aterrizaje: dano alto, debilidad 10 s y un empujon grande, con el corte azul.
     * (o_o)
     *
     * <p><b>Solo engancha a quien sigue cerca del punto de caida.</b> Un jugador que se corrio
     * deja al Warden aterrizando en el aire y el salto le sirvio para acercarse, no para pegar.
     * (o_o)</p>
     */
    private static void clawLeapImpact(ServerLevel level, Warden warden, WardenTuning tuning) {
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                warden.getBoundingBox().inflate(LEAP_HIT_RADIUS))) {
            if (victim == warden || victim.isSpectator() || WardenStore.infested(victim)) {
                continue;
            }
            if (Math.abs(victim.getY() - warden.getY()) > LEAP_HIT_HEIGHT) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (!victim.hurt(level.damageSources().mobAttack(warden), damage(warden, tuning.clawLeapDamage()))) {
                continue;
            }
            victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0, false, true, true));
            Vec3 away = victim.position().subtract(warden.position());
            Vec3 flat = new Vec3(away.x, 0.0D, away.z);
            if (flat.length() < 0.05D) {
                flat = new Vec3(1.0D, 0.0D, 0.0D);
            }
            victim.knockback(1.1D, flat.x, flat.z);
            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, 0.45D, 0.0D));
            victim.hurtMarked = true;
            SlashParticles.sweep(level, SlashSprite.spriteId(SlashSprite.CLAW_BLUE),
                    victim.getX(), victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ());
        }
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT,
                SoundSource.HOSTILE, 3.0F, 0.9F);
        Shake.around(level, warden.getX(), warden.getY(), warden.getZ(), ShakeKind.CHARGED_HIT);
    }

    /**
     * El golpe basico: 13,44 y el 80 % de la armadura y la resistencia ignoradas. (o_o)
     *
     * <p><b>Es el reemplazo del melee de vanilla, no una novena habilidad.</b> El brain del Warden
     * tenia una conducta {@code MeleeAttack} que pegaba 30 sin preguntar nada; esta apagada por
     * {@code WardenNoVanillaMeleeMixin} y el dano lo pone este metodo, con su tipo de dano propio
     * ({@code cortescombat:warden_maul}) para que la penetracion del 80 % se distinga del 30 % de
     * las habilidades. La guardia y el escudo lo siguen viendo como un golpe de criatura: el tipo
     * no esta en {@code bypasses_shield}. (o_o)</p>
     *
     * <p><b>El orden es dano primero y animacion despues, y eso mata al golpe fantasma.</b> El
     * playtest reporto "hace la animacion pero no pega": era el {@code swing} del brazo saliendo
     * aunque {@code hurt} devolviera {@code false} (guardia, invulnerabilidad, immune). Ahora el
     * brazo solo se mueve si el golpe entro, asi que lo que se ve es lo que se cobro. El evento 4
     * es el que arranca la animacion propia del Warden ({@code attackAnimationState}); sin el, el
     * swing generico no mueve su modelo. (o_o)</p>
     */
    public static void maul(ServerLevel level, Warden warden, LivingEntity target, WardenTuning tuning) {
        if (target == null || !target.isAlive() || target.isSpectator()) {
            return;
        }
        target.invulnerableTime = 0;
        boolean landed = target.hurt(com.cortes.combat.registry.ModDamageTypes.wardenMaul(warden),
                damage(warden, tuning.meleeDamage()));
        if (!landed) {
            return;
        }
        // **Recien aca se mueve el cuerpo.** Ver la nota de la clase: un swing sin dano es la
        // definicion del golpe fantasma. (o_o)
        warden.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        level.broadcastEntityEvent(warden, (byte) 4);
        target.knockback(0.5D, warden.getX() - target.getX(), warden.getZ() - target.getZ());
        target.hurtMarked = true;
        level.playSound(null, target.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT,
                SoundSource.HOSTILE, 2.0F, 0.85F);
        // **Chispas de golpe, no de haz.** Esto es un punetazo: el SONIC_BEAM es el sello del rayo
        // del pecho y verlo en un cuerpo a cuerpo hacia que el ataque se leyera como otra cosa.
        // (o_o)
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(),
                    target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    6, 0.25D, 0.25D, 0.25D, 0.2D);
        }
    }

    // --- 4. Zarcillos de Sculk ---------------------------------------------------------------

    /**
     * Un tick del tramo activo de los zarcillos: <b>saca uno por tick, en orden</b>. (o_o)
     *
     * <p><b>Los colmillos del evoker son la referencia y el disparo de todos juntos era el error.</b>
     * La pared entera en el mismo tick es un bloque que aparece de golpe: no hay orden, no hay
     * sonido que siga una direccion y no hay forma de leer por donde va. En fila, uno por tick, el
     * jugador ve la linea crecer desde el jefe, oye el arpegio subir y puede correrse al costado del
     * tramo que todavia no salio. (o_o)</p>
     *
     * <p><b>El camino sale del punto congelado al empezar el aviso</b> ({@code WardenStore#aim}):
     * lo que se congela es a donde apunta, no cuando brota. Y el Warden no se mueve: la lentitud del
     * aviso y el freno de la navegacion cubren todo el tramo, porque un ataque que te sigue
     * mientras brota no se puede esquivar. (o_o)</p>
     */
    private static boolean tendrilsTick(ServerLevel level, Warden warden, WardenTuning tuning,
                                        WardenAttack attack, int elapsed) {
        warden.getNavigation().stop();
        int step = elapsed - attack.telegraphTicks();
        if (step < 0) {
            return false;
        }
        Vec3 aim = WardenStore.aim(warden);
        if (aim == null) {
            return false;
        }
        Vec3 delta = aim.subtract(warden.position());
        Vec3 flat = new Vec3(delta.x, 0.0D, delta.z);
        if (flat.length() < 0.5D) {
            return false;
        }
        float health = health(warden);
        int walls = WardenRules.volleyCount(health, 1, TENDRIL_WALLS_MAX, attack.unlockRatio());
        float range = WardenRules.tendrilRange(health, attack.unlockRatio());
        int count = Math.min(TENDRIL_MAX, Math.max(1,
                (int) Math.ceil((flat.length() + TENDRIL_OVERSHOOT) * range / TENDRIL_STEP)));
        Vec3 base = flat.normalize();
        // **Una pared por tick y en abanico.** La rafaga no repite la misma linea: cada pared gira
        // medio abanico a un lado y al otro, asi que cinco paredes cubren el paso en vez de pisarse
        // en la misma recta. Y la fila de cada pared sigue saliendo de a un brote por tick, asi que
        // la secuencia se lee sin perder el orden. (o_o)
        for (int wall = 0; wall < walls; wall++) {
            int wallStep = step - wall * TENDRIL_STAGGER;
            if (wallStep < 0 || wallStep % TENDRIL_STAGGER != 0) {
                continue;
            }
            int index = wallStep / TENDRIL_STAGGER + 1;
            if (index > count) {
                continue;
            }
            double angle = Math.toRadians(TENDRIL_FAN_DEGREES * (wall - (walls - 1) * 0.5D));
            Vec3 forward = rotate(base, angle);
            Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
            spawnTendril(level, warden, warden.getTarget(), tuning, forward, side, index, count);
        }
        return false;
    }

    /** Rota un vector horizontal en Y, sin tocar la altura. (o_o) */
    private static Vec3 rotate(Vec3 flat, double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(flat.x * cos - flat.z * sin, 0.0D, flat.x * sin + flat.z * cos);
    }

    /**
     * El punto del brote: <b>el camino congelado se dobla un poco hacia donde esta el jugador
     * AHORA</b>. (o_o)
     *
     * <p><b>Sutil y no homing.</b> Los brotes salen en ticks distintos, asi que usar la posicion
     * actual del jugador ya hace que la linea se curve sola; el peso ({@link #TENDRIL_HOMING}) se
     * aplica con el indice, asi que los primeros salen por donde el aviso dijo y los ultimos son los
     * que corrigen. Un peso de uno seria un ataque que no se puede esquivar; con medio, el que se
     * corre al costado todavia sale de la linea. (o_o)</p>
     */
    private static Vec3 tendrilPath(Warden warden, LivingEntity target, Vec3 forward,
                                    int index, int count) {
        Vec3 straight = warden.position().add(forward.scale(TENDRIL_STEP * index));
        if (target == null || count <= 1) {
            return straight;
        }
        Vec3 delta = target.position().subtract(warden.position());
        Vec3 flat = new Vec3(delta.x, 0.0D, delta.z);
        if (flat.length() < 0.5D) {
            return straight;
        }
        Vec3 live = warden.position().add(flat.normalize().scale(TENDRIL_STEP * index));
        float t = Math.min(TENDRIL_HOMING, TENDRIL_HOMING * index / (float) count);
        return straight.lerp(live, t);
    }

    /**
     * El piso del brote: <b>se busca hacia abajo desde la altura del jefe</b>, no con el heightmap.
     * (o_o)
     *
     * <p><b>El heightmap devuelve el techo.</b> De bajo de una losa o de un arbol, "el bloque mas
     * alto de la columna" es lo de arriba y el zarcillo brotaba en el aire. Buscar desde la altura
     * del Warden hacia abajo lo deja en el piso que el jugador pisa, y de paso resuelve escalones y
     * desniveles. (o_o)</p>
     */
    private static BlockPos tendrilFloor(ServerLevel level, Vec3 at, int fromY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = fromY + 3; y >= fromY - 8; y--) {
            pos.set(net.minecraft.util.Mth.floor(at.x), y, net.minecraft.util.Mth.floor(at.z));
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below,
                    net.minecraft.core.Direction.UP)) {
                continue;
            }
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                continue;
            }
            BlockPos above = pos.above();
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                continue;
            }
            return pos.immutable();
        }
        return null;
    }

    /** Un brote de la fila: mismo camino que {@link #tendrils}, un solo indice. (o_o) */
    private static void spawnTendril(ServerLevel level, Warden warden, LivingEntity target,
                                     WardenTuning tuning, Vec3 forward, Vec3 side,
                                     int index, int count) {
        double offset = Math.sin(index * 1.35D) * TENDRIL_ZIGZAG;
        Vec3 at = tendrilPath(warden, target, forward, index, count).add(side.scale(offset));
        BlockPos ground = tendrilFloor(level, at, warden.getBlockY());
        if (ground == null) {
            return;
        }
        SculkTendril tendril = ModEntities.SCULK_TENDRIL.get().create(level);
        if (tendril == null) {
            return;
        }
        tendril.setOwner(warden);
        tendril.setDamage(damage(warden, tuning.tendrilDamage()));
        tendril.setPitch(TENDRIL_PITCH_BASE + index * TENDRIL_PITCH_STEP);
        tendril.moveTo(ground.getX() + 0.5D, ground.getY(), ground.getZ() + 0.5D,
                (index * 47.0F) % 360.0F, 0.0F);
        level.addFreshEntity(tendril);
    }

    // --- 5. Pisoton Sismico ------------------------------------------------------------------

    /**
     * El golpe contra el piso: el Warden termina la carga y suelta la ola. (o_o)
     *
     * <p><b>La animacion del golpe tambien es de vanilla.</b> El evento 4 es el mismo que manda el
     * Warden cuando pega con el brazo: corta la pose de rugido y arranca el golpe. Con el rugido de
     * la carga y este remate, el ataque tiene principio y final visibles sin una sola animacion
     * nueva. (o_o)</p>
     */
    private static void stompSlam(ServerLevel level, Warden warden) {
        warden.setPose(Pose.STANDING);
        level.broadcastEntityEvent(warden, (byte) 4);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT,
                SoundSource.HOSTILE, 3.5F, 0.45F);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_STEP,
                SoundSource.HOSTILE, 4.0F, 0.5F);
        Shake.around(level, warden.getX(), warden.getY(), warden.getZ(), ShakeKind.EXPLOSION);
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, warden.getX(), warden.getY() + 0.25D,
                    warden.getZ(), 30, 0.9D, 0.2D, 0.9D, 0.04D);
        }
    }

    /**
     * La ola: un frente circular que crece y dana una sola vez al cuerpo por el que pasa. (o_o)
     *
     * <p><b>El frente es un numero, no una lista de golpeados.</b> Cada tick se calcula el radio
     * que toca (el paso por tick multiplicado por el tick activo) y solo se dana a quien esta
     * entre ese radio y el anterior: la banda que el frente acaba de cruzar. Un cuerpo nunca
     * recibe dos veces porque, cuando el frente avanza, queda atras. Eso deja el ataque sin estado
     * y sin un {@code Set} de victimas que limpiar. (o_o)</p>
     *
     * <p><b>Se salta.</b> La ola corre por el piso: si en el tick que pasa el cuerpo no esta
     * tocando el suelo (ni nadando) no lo alcanza. La carga de segundo y medio avisa con tiempo de
     * sobra, y el temblor y el polvo dicen cuando arranca. (o_o)</p>
     *
     * <p><b>Se bloquea o se para.</b> El dano sale como {@code mobAttack} del Warden, asi que la
     * guardia y el escudo lo comen por el arco frontal y el parry lo devuelve con el mismo camino
     * que cualquier golpe de criatura. La armadura y la resistencia, ademas, reciben la
     * penetracion del 30 % de todas las habilidades. (o_o)</p>
     */
    private static boolean stompWave(ServerLevel level, Warden warden, WardenAttack attack,
                                     WardenTuning tuning, int elapsed) {
        int active = elapsed - attack.telegraphTicks();
        if (active < 0) {
            return false;
        }
        // **La ola corre un 30 % mas rapido.** Con el paso viejo (radio / tramo activo) tardaba los
        // veinte ticks del tramo en llegar al borde; ahora llega en quince y el resto del tramo es
        // cola. El tope de ticks evita la banda repetida del final: sin el, cuando el frente se
        // clava en el radio, el anillo exterior se vuelve a cobrar cada tick. (o_o)
        double step = STOMP_RADIUS * STOMP_SPEED / Math.max(1, attack.activeTicks());
        int reachTicks = (int) Math.ceil(STOMP_RADIUS / step);
        if (active >= reachTicks) {
            return false;
        }
        double front = Math.min(STOMP_RADIUS, step * (active + 1));
        double inner = front - step;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                warden.getBoundingBox().inflate(STOMP_RADIUS + 1.0D))) {
            if (victim == warden || victim.isSpectator() || WardenStore.infested(victim)) {
                continue;
            }
            double dx = victim.getX() - warden.getX();
            double dz = victim.getZ() - warden.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            // La banda del frente: lo que el frente ya paso no se vuelve a tocar. (o_o)
            if (distance > front || (inner > 0.0D && distance <= inner)) {
                continue;
            }
            // Fuera de la altura de la ola, o en el aire: salto esquiva. (o_o)
            if (Math.abs(victim.getY() - warden.getY()) > STOMP_CEILING
                    || (!victim.onGround() && !victim.isInWater())) {
                continue;
            }
            double falloff = 1.0D - distance / STOMP_RADIUS;
            Vec3 away = new Vec3(dx, 0.0D, dz);
            if (away.length() < 0.05D) {
                away = new Vec3(1.0D, 0.0D, 0.0D);
            }
            victim.invulnerableTime = 0;
            if (!victim.hurt(level.damageSources().mobAttack(warden),
                    damage(warden, tuning.stompDamage()) * (float) (0.45D + 0.55D * falloff))) {
                // Bloqueado, parriado o inmune: la ola pasa y no empuja. Un escudo que come el
                // golpe pero igual te tira al piso no es un escudo. (o_o)
                continue;
            }
            victim.knockback(0.85D * falloff + 0.25D, away.x, away.z);
            // **Levanta mas en vertical que antes.** El piso empuja hacia arriba ademas de hacia
            // afuera: con 0,4 * falloff el cuerpo se deslizaba y casi no se notaba el pisotazo. El
            // playtest pidio otro 10 % encima del piso de 0,15, asi que el borde levanta 0,165 y
            // el centro 0,77. (o_o)
            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D,
                    0.165D + 0.605D * falloff, 0.0D));
            victim.hurtMarked = true;
        }
        // **El frente se oye avanzar.** Un paso grave en un punto al azar del anillo cada tres
        // ticks: sin esto la ola llega muda y el unico aviso del piso es la particula, que el que
        // esta de espaldas no ve. (o_o)
        if (active % 3 == 0 && front > 0.5D) {
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0D;
            level.playSound(null, warden.getX() + Math.cos(angle) * front, warden.getY(),
                    warden.getZ() + Math.sin(angle) * front, SoundEvents.WARDEN_STEP,
                    SoundSource.HOSTILE, (float) (1.2D + 1.2D * front / STOMP_RADIUS), 0.45F);
        }
        if (ServerConfig.particles()) {
            stompRing(level, warden, front);
        }
        return false;
    }

    /** El anillo del frente: polvo de sculk en el piso y una chispa sonica cada tres pasos. (o_o) */
    private static void stompRing(ServerLevel level, Warden warden, double radius) {
        // Los puntos se densifican con el radio: a diez bloques, veinticuatro quedan a dos bloques
        // y medio uno de otro y no se leen como un frente. (o_o)
        int points = Math.min(48, Math.max(STOMP_RING_POINTS, (int) Math.round(radius * 4.0D)));
        double y = warden.getY() + 0.12D;
        for (int index = 0; index < points; index++) {
            double angle = Math.PI * 2.0D * index / points;
            double x = warden.getX() + Math.cos(angle) * radius;
            double z = warden.getZ() + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 1, 0.03D, 0.02D, 0.03D, 0.0D);
            if (index % 3 == 0) {
                level.sendParticles(ModParticleTypes.SONIC_BEAM.get(), x, y + 0.25D, z, 1,
                        0.04D, 0.04D, 0.04D, 0.0D);
            }
        }
    }

    /** El anillo de carga: se cierra desde el radio de la ola hasta los pies del Warden. (o_o) */
    private static void stompCharge(ServerLevel level, Warden warden, int remaining) {
        // **La carga se OYE, y no depende de las particulas.** Cada refresco del aviso suelta un
        // sculk cargando que sube de tono y de volumen: grave y lejos al empezar, agudo y encima en
        // el ultimo tramo. Es la mitad que el anillo de polvo no da cuando el jugador esta de
        // espaldas. (o_o)
        int telegraph = Math.max(1, WardenAttack.SEISMIC_STOMP.telegraphTicks());
        float progress = 1.0F - remaining / (float) telegraph;
        level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE,
                SoundSource.HOSTILE, 0.9F + 0.6F * progress, 0.7F + 0.5F * progress);
        if (!ServerConfig.particles()) {
            return;
        }
        double radius = STOMP_RADIUS * remaining / telegraph;
        int points = Math.min(40, Math.max(STOMP_CHARGE_POINTS, (int) Math.round(radius * 3.0D)));
        double y = warden.getY() + 0.08D;
        for (int index = 0; index < points; index++) {
            double angle = Math.PI * 2.0D * index / points;
            double x = warden.getX() + Math.cos(angle) * radius;
            double z = warden.getZ() + Math.sin(angle) * radius;
            level.sendParticles(ParticleTypes.SCULK_SOUL, x, y, z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    // --- 6. Llamado de la Horda --------------------------------------------------------------

    /**
     * La esfera del grito: <b>el borde de los cinco bloques, dibujado antes de que pegue</b>. (o_o)
     *
     * <p><b>Es el unico ataque cuya area no se ve de otra forma.</b> El pisoton tiene su anillo que
     * se cierra y la lanza su linea; el grito pega en una caja de cinco bloques alrededor del jefe y
     * sin esto el jugador no tiene con que medir si esta adentro. La cascara es una esfera aplastada
     * (0,72 en vertical) porque una esfera perfecta se mete en la camara del que esta encima y se lee
     * como un techo. (o_o)</p>
     *
     * <p><b>Se cierra sobre el borde real y nunca lo pasa.</b> Empieza un 30 % mas ancha que el area
     * y baja hasta los cinco bloques con el aviso; el piso de {@code max(1.0, ...)} garantiza que el
     * ultimo refresco (que llega unos ticks antes del grito) no la deje mas angosta que el area real,
     * porque eso ensenaria un borde falso y comible. (o_o)</p>
     */
    private static void hordeSphere(ServerLevel level, Warden warden, int remaining) {
        if (!ServerConfig.particles()) {
            return;
        }
        int telegraph = Math.max(1, WardenAttack.HORDE_CALL.telegraphTicks());
        float progress = 1.0F - remaining / (float) telegraph;
        double radius = HORDE_STUN_RADIUS * Math.max(1.0D, 1.3D - 0.36D * progress);
        double centerY = warden.getY() + 1.0D;
        int points = 40;
        for (int index = 0; index < points; index++) {
            // Espiral de Fibonacci: reparte los puntos parejo en la cascara, sin costuras. (o_o)
            double t = (index + 0.5D) / points;
            double phi = Math.acos(1.0D - 2.0D * t);
            double theta = Math.PI * (1.0D + Math.sqrt(5.0D)) * index;
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    warden.getX() + Math.sin(phi) * Math.cos(theta) * radius,
                    centerY + Math.cos(phi) * radius * 0.72D,
                    warden.getZ() + Math.sin(phi) * Math.sin(theta) * radius,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        // Un anillo en el piso marca el mismo borde donde se camina. (o_o)
        double floorY = warden.getY() + 0.1D;
        for (int index = 0; index < 24; index++) {
            double angle = Math.PI * 2.0D * index / 24.0D;
            level.sendParticles(ParticleTypes.SCULK_SOUL,
                    warden.getX() + Math.cos(angle) * radius, floorY,
                    warden.getZ() + Math.sin(angle) * radius, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        }
    }

    /**
     * El aviso del vomito: <b>el arco que va a seguir el gob y el charco donde va a caer</b>. (o_o)
     *
     * <p><b>Sin esto el ataque era una promesa.</b> El gob tarda dos tercios de segundo en caer y
     * se esquiva con un paso al costado, pero solo si el jugador sabe DONDE cae. La parabola se
     * dibuja con {@link SculkGob#pathPoint}, que es la MISMA cuenta que usa el vuelo, asi que lo
     * que se ve es lo que vuela; el anillo del piso marca el radio del veneno, que es lo que de
     * verdad importa. (o_o)</p>
     *
     * <p>El sonido sube con el aviso, como el del pisoton: sin eso el jugador de espaldas no tiene
     * la carga. (o_o)</p>
     */
    private static void vomitPreview(ServerLevel level, Warden warden, int remaining) {
        int telegraph = Math.max(1, WardenAttack.SCULK_VOMIT.telegraphTicks());
        float progress = 1.0F - remaining / (float) telegraph;
        level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_BLOCK_CHARGE,
                SoundSource.HOSTILE, 0.7F + 0.8F * progress, 0.6F + 0.5F * progress);
        if (!ServerConfig.particles()) {
            return;
        }
        Vec3 aim = lagged(warden.getTarget(), WardenAttack.SCULK_VOMIT, true);
        if (aim == null) {
            return;
        }
        Vec3 from = chest(warden);
        for (int step = 2; step < SculkGob.FLIGHT_TICKS; step += 2) {
            Vec3 at = SculkGob.pathPoint(from, aim, step);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 1,
                    0.02D, 0.02D, 0.02D, 0.0D);
        }
        // **El charco.** El anillo del radio del veneno, a la altura de los pies del objetivo, con
        // el pop de carga de sculk: es la particula que el playtest eligio para leer el area, y la
        // nube de almas del arco no marcaba el borde con la misma claridad. (o_o)
        double radius = SculkGob.poisonRadius();
        double y = aim.y - 1.0D;
        for (int index = 0; index < 28; index++) {
            double angle = Math.PI * 2.0D * index / 28.0D;
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP,
                    aim.x + Math.cos(angle) * radius, y,
                    aim.z + Math.sin(angle) * radius, 1, 0.03D, 0.02D, 0.03D, 0.0D);
        }
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, aim.x, y + 0.3D, aim.z, 6,
                0.4D, 0.2D, 0.4D, 0.0D);
    }

    /**
     * El grito de la horda: <b>aturde a los de al lado, ciega a los de cerca y trae carne</b>. (o_o)
     *
     * <p><b>La ceguera vive aca desde la fase 4.</b> Era del eco, que en la fase 6 se convierte en
     * vomito: la oscuridad y la ceguera son parte del grito, no del proyectil. El que estaba
     * mirando el aviso del grito ya no ve nada mientras la camada sale del piso. (o_o)</p>
     *
     * <p><b>El aturdimiento es lentitud VII y confusion, no solo dano.</b> Un golpe mas en un jefe
     * que ya pega fuerte no cambia la pelea; lo que cambia es no poder salir del radio durante dos
     * segundos, con la pantalla girando. La guardia y el escudo lo comen igual que cualquier golpe
     * de criatura. (o_o)</p>
     *
     * <p><b>Y trae mas infestados que una camada normal</b> ({@link #HORDE_SPAWNS} intentos): el
     * grito es el ataque que convierte la pelea en una pelea de grupo, y el tope de
     * {@link WardenHorde} es lo unico que lo frena. (o_o)</p>
     */
    private static void horde(ServerLevel level, Warden warden, WardenTuning tuning) {
        level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_SHRIEKER_SHRIEK,
                SoundSource.HOSTILE, 3.5F, 0.5F);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_ROAR,
                SoundSource.HOSTILE, 3.0F, 1.3F);
        // **El pisotón del grito.** Un paso grave en el piso: el aturdimiento y la ceguera
        // necesitan un golpe de cuerpo, o el dano aparece sin causa visible. (o_o)
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_STEP,
                SoundSource.HOSTILE, 4.0F, 0.35F);
        Shake.around(level, warden.getX(), warden.getY() + 1.0D, warden.getZ(),
                ShakeKind.EXPLOSION);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                warden.getBoundingBox().inflate(HORDE_STUN_RADIUS))) {
            if (victim == warden || victim.isSpectator() || !victim.isAlive()
                    || victim instanceof Warden || WardenStore.infested(victim)) {
                continue;
            }
            victim.invulnerableTime = 0;
            if (!victim.hurt(level.damageSources().mobAttack(warden), damage(warden, tuning.hordeDamage()))) {
                // Bloqueado o parriado: el grito no aturde a quien lo comio. (o_o)
                continue;
            }
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                    HORDE_STUN_TICKS, HORDE_STUN_SLOWNESS, false, true, true));
            victim.addEffect(new MobEffectInstance(MobEffects.CONFUSION, HORDE_STUN_TICKS, 0,
                    false, true, true));
            if (ServerConfig.particles()) {
                level.sendParticles(ParticleTypes.SCULK_SOUL, victim.getX(),
                        victim.getY() + victim.getBbHeight() * 0.6D, victim.getZ(),
                        10, 0.35D, 0.5D, 0.35D, 0.01D);
            }
        }

        // **La ceguera del grito.** Oscuridad para todos y ceguera de verdad para los que estan
        // dentro; los latidos falsos dicen "esta cerca" sin decir donde. (o_o)
        Warden.applyDarknessAround(level, warden.position(), warden, (int) HORDE_BLIND_RADIUS);
        for (Player player : level.getPlayers(candidate ->
                candidate.distanceToSqr(warden) < HORDE_BLIND_RADIUS * HORDE_BLIND_RADIUS)) {
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, HORDE_BLIND_TICKS, 0,
                    false, false));
            for (int index = 0; index < 2; index++) {
                double offsetX = (level.getRandom().nextDouble() - 0.5D) * 14.0D;
                double offsetZ = (level.getRandom().nextDouble() - 0.5D) * 14.0D;
                level.playSound(null, player.getX() + offsetX, player.getY(),
                        player.getZ() + offsetZ, SoundEvents.WARDEN_HEARTBEAT,
                        SoundSource.HOSTILE, 1.2F, 1.0F);
            }
        }

        for (int attempt = 0; attempt < HORDE_SPAWNS; attempt++) {
            WardenHorde.trySpawn(level, warden, level.getRandom());
        }
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, warden.getX(),
                    warden.getY() + 1.4D, warden.getZ(), 40, 1.6D, 1.2D, 1.6D, 0.0D);
        }
    }

    /**
     * El agotamiento: lo que el grito o la embestida le cuestan al jefe. (o_o)
     *
     * <p><b>Se nota en el cuerpo y en la velocidad.</b> El clip lo dobla hacia adelante y la
     * lentitud VII lo clava donde quedo: es la ventana en la que el jugador todavia puede contestar
     * -- ciego y aturdido por el grito, o con el jefe pasado de largo despues de la carrera. El
     * estado de "expuesto" (sin atacar ni contraatacar) lo pone el motor, porque es fase y no
     * ataque; esto pone lo que se ve. (o_o)</p>
     */
    public static void exhaust(ServerLevel level, Warden warden, int ticks) {
        int duration = Math.max(1, ticks);
        EntityAnimations.play(warden, WardenAnimationIds.EXHAUSTED, duration);
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_LISTENING,
                SoundSource.HOSTILE, 2.0F, 0.55F);
        warden.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration,
                HORDE_STUN_SLOWNESS, false, false, false));
    }

    // --- 7. Embestida ------------------------------------------------------------------------

    /**
     * Arranca la carrera: la direccion inicial sale del punto viejo y despues la corrige el giro.
     * (o_o)
     */
    private static void dash(ServerLevel level, Warden warden, LivingEntity target) {
        if (target == null) {
            return;
        }
        Vec3 aim = lagged(target, WardenAttack.CHARGE, false);
        if (aim == null) {
            return;
        }
        Vec3 delta = aim.subtract(warden.position());
        Vec3 flat = new Vec3(delta.x, 0.0D, delta.z);
        if (flat.length() < 0.05D) {
            return;
        }
        Vec3 forward = flat.normalize().scale(CHARGE_SPEED);
        warden.setDeltaMovement(forward.x, warden.getDeltaMovement().y, forward.z);
        warden.hasImpulse = true;
        warden.hurtMarked = true;
    }

    /**
     * La carrera, tick a tick: <b>gira un tope hacia el jugador, rompe lo que tiene adelante y le
     * pega a todo lo que pasa</b>. (o_o)
     *
     * <p><b>El giro es leve y por eso se puede ganar el costado.</b> Corregir la direccion seis
     * grados por tick alcanza para seguir a alguien que camina en linea y no para uno que corta a
     * noventa: la esquiva sigue siendo moverse, como todo el kit. Sin correccion seria una recta a
     * la posicion vieja; con correccion total, imposible. (o_o)</p>
     *
     * <p><b>No frena por nada.</b> Antes cortaba el ataque con el primer cuerpo que tocaba; ahora
     * los pasa a todos -- infestados incluidos -- y sigue hasta que se termina el tramo activo. Un
     * jefe que se detiene con el primer zombi de su propia horda no es una embestida. (o_o)</p>
     *
     * <p><b>Los golpes no resetean la invulnerabilidad.</b> El cuerpo que ya cobro tiene sus ticks
     * de gracia de vanilla, asi que una pasada cobra una vez: es la unica forma de golpear "a todos
     * los que pasa" sin cobrar veinte veces al mismo. (o_o)</p>
     */
    private static boolean charge(ServerLevel level, Warden warden, LivingEntity target,
                                  WardenTuning tuning) {
        steer(warden, target);
        smashAhead(level, warden);
        // **Las pisadas de la carrera.** Cada cuatro ticks un paso grave en los pies: veintidos
        // ticks de carrera eran veintidos ticks de silencio, y el unico ruido llegaba al chocar
        // con algo. Es lo que dice "esto viene" cuando ya no hay tiempo de leer la silueta. (o_o)
        if (warden.tickCount % 4 == 0) {
            level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_STEP,
                    SoundSource.HOSTILE, 2.0F, 0.55F);
        }
        Vec3 motion = warden.getDeltaMovement();
        Vec3 forward = new Vec3(motion.x, 0.0D, motion.z);
        if (forward.length() > 0.05D) {
            forward = forward.normalize();
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                warden.getBoundingBox().inflate(1.3D))) {
            if (victim == warden || victim.isSpectator() || !victim.isAlive()
                    || victim instanceof Warden) {
                continue;
            }
            if (!victim.hurt(level.damageSources().mobAttack(warden), damage(warden, tuning.chargeDamage()))) {
                continue;
            }
            // **El lanzamiento va en la direccion de la carrera**, no en la del choque: el cuerpo
            // sale despedido hacia adelante como si el ariete lo hubiera levantado. (o_o)
            victim.knockback(1.4D, forward.x, forward.z);
            victim.setDeltaMovement(victim.getDeltaMovement().add(0.0D, 0.55D, 0.0D));
            victim.hurtMarked = true;
            // **El ariete clava.** Lentitud II por tres segundos: el que sobrevive al golpe queda
            // frenado justo cuando el jefe termina de pasar, que es la unica ventana en la que el
            // cuerpo a cuerpo existe. (o_o)
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1,
                    false, true, true));
            level.playSound(null, victim.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT,
                    SoundSource.HOSTILE, 3.0F, 0.9F);
            Shake.around(level, victim.getX(), victim.getY(), victim.getZ(), ShakeKind.CHARGED_HIT);
        }
        return false;
    }

    /** La correccion de rumbo: seis grados por tick hacia el punto viejo. (o_o) */
    private static void steer(Warden warden, LivingEntity target) {
        Vec3 aim = lagged(target, WardenAttack.CHARGE, false);
        if (aim == null) {
            return;
        }
        Vec3 motion = warden.getDeltaMovement();
        Vec3 current = new Vec3(motion.x, 0.0D, motion.z);
        if (current.length() < 0.05D) {
            // Contra una pared el movimiento se anula y el rumbo se pierde: se recupera de la
            // mirada, que es hacia donde el jefe venia empujando. (o_o)
            Vec3 look = warden.getLookAngle();
            current = new Vec3(look.x, 0.0D, look.z);
        }
        if (current.length() < 0.05D) {
            return;
        }
        Vec3 delta = aim.subtract(warden.position());
        WardenAim.Point steered = WardenAim.steer(current.x, current.z, delta.x, delta.z,
                CHARGE_TURN_DEGREES);
        warden.setDeltaMovement(steered.x() * CHARGE_SPEED, warden.getDeltaMovement().y,
                steered.z() * CHARGE_SPEED);
        warden.hasImpulse = true;
        warden.hurtMarked = true;
        warden.setYRot((float) Math.toDegrees(Math.atan2(-steered.x(), steered.z())));
        warden.setYHeadRot(warden.getYRot());
    }

    /**
     * El ariete: rompe los bloques de adelante a la altura del cuerpo. (o_o)
     *
     * <p><b>No rompe todo.</b> La resistencia a la explosion es el filtro que ya existe en el
     * juego: adoquin (10) y hierro (10) caen, obsidiana (1200) y bedrock (millones) quedan. Y
     * respeta la regla {@code mobGriefing}, porque una embestida que se come una casa con la regla
     * apagada es un bug de servidor, no una mecanica. (o_o)</p>
     */
    private static void smashAhead(ServerLevel level, Warden warden) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }
        Vec3 motion = warden.getDeltaMovement();
        Vec3 forward = new Vec3(motion.x, 0.0D, motion.z);
        if (forward.length() < 0.05D) {
            return;
        }
        forward = forward.normalize();
        for (double height : CHARGE_BREAK_HEIGHTS) {
            for (double ahead : CHARGE_BREAK_AHEAD) {
                Vec3 at = warden.position().add(forward.scale(ahead)).add(0.0D, height, 0.0D);
                BlockPos pos = BlockPos.containing(at.x, at.y, at.z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || !state.getFluidState().isEmpty()) {
                    continue;
                }
                if (state.getDestroySpeed(level, pos) < 0.0F
                        || state.getBlock().getExplosionResistance() > CHARGE_BREAK_RESISTANCE) {
                    continue;
                }
                level.destroyBlock(pos, false);
            }
        }
    }

    // --- 8. Vomito de Sculk -------------------------------------------------------------------

    /**
     * El escupitajo: se apunta al punto VIEJO de los ojos y el gob resuelve el arco solo. (o_o)
     *
     * <p><b>La punteria vieja importa mas aca que en cualquier otro ataque.</b> El proyectil
     * tarda dos tercios de segundo en caer: apuntar al presente seria regalarle el impacto a
     * cualquiera que camine. Con seis ticks de retraso el gob cae donde el jugador estaba, y el que
     * se movio ve el charco nacer al lado. (o_o)</p>
     *
     * <p><b>El dano es UNO y propio.</b> Antes el impacto compartia numero con el zarcillo y
     * ademas sembraba siete brotes que cobraban lo mismo: el playtest lo midio como "danos por
     * varios ticks sin cooldown". Ahora el gob cobra una sola vez (<code>wardenVomitDamage</code>,
     * 9,0) y los brotes del charco son el dibujo; el veneno II si queda. (o_o)</p>
     */
    private static void vomit(ServerLevel level, Warden warden, LivingEntity target,
                              WardenTuning tuning) {
        // **La arcada es UNA por rafaga.** El que escupe es el cuerpo, no cada gob: el sonido, el
        // sacudon y el cono de la boca salen una sola vez, y despues la rafaga se oye por si misma
        // al volar. Repetir esto cuatro veces convertiria el ataque en una ametralladora de rugidos.
        // (o_o)
        SoundEvent spit = CombatSounds.event(ModSounds.SCULK_SPIT);
        if (spit != null) {
            level.playSound(null, warden.blockPosition(), spit, SoundSource.HOSTILE, 2.0F, 0.9F);
        }
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_HURT,
                SoundSource.HOSTILE, 1.9F, 0.5F);
        Shake.around(level, warden.getX(), warden.getY() + 1.0D, warden.getZ(),
                ShakeKind.CHARGED_HIT);
        if (ServerConfig.particles()) {
            Vec3 chest = chest(warden);
            level.sendParticles(ParticleTypes.SCULK_SOUL, chest.x, chest.y, chest.z, 26,
                    0.35D, 0.3D, 0.35D, 0.04D);
            // **El cono de la arcada.** Particulas a lo largo de la mirada: el escupitajo deja
            // rastro desde la boca, no aparece en el aire. (o_o)
            Vec3 look = warden.getLookAngle();
            for (int step = 1; step <= 4; step++) {
                Vec3 at = chest.add(look.scale(step * 0.55D));
                level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, at.x, at.y, at.z, 3,
                        0.12D, 0.12D, 0.12D, 0.01D);
            }
        }
    }

    /**
     * Un gob de la rafaga: <b>apunta al punto viejo y sale recto</b>. (o_o)
     *
     * <p><b>Sin teledireccion.</b> Hasta la ronda pasada el gob corregia en vuelo hacia el jugador
     * y el playtest lo marco: se veia "seguir" al cuerpo y no habia forma de esquivarlo corriendo.
     * Ahora se congela el punto de hace 0,08 s y el gob va ahi, punto. Cada gob de la rafaga se
     * dispara 0,1 s despues del anterior, asi que si el jugador camina los cuatro caen en cuatro
     * lugares distintos: la esquiva es moverse, como todo el kit. (o_o)</p>
     */
    private static void vomitOne(ServerLevel level, Warden warden, LivingEntity target,
                                 WardenTuning tuning) {
        Vec3 aim = lagged(target, WardenAttack.SCULK_VOMIT, true);
        if (aim == null) {
            return;
        }
        SculkGob gob = ModEntities.SCULK_GOB.get().create(level);
        if (gob == null) {
            return;
        }
        gob.setOwner(warden);
        gob.setDamage(damage(warden, tuning.vomitDamage()));
        gob.setPitch(0.85F);
        gob.spit(chest(warden), aim);
        level.addFreshEntity(gob);
    }

    /**
     * La rafaga del vomito: <b>de uno a cuatro gobs, uno cada 0,1 s</b>, segun la vida. (o_o)
     *
     * <p><b>El tramo activo existe para esto.</b> El disparo del aviso deja el cuerpo plantado y
     * el ataque dura diez ticks: en 0, 2, 4 y 6 salen los cuatro, cada uno con su propia punteria
     * vieja. El que come el primero y se queda quieto come los otros tres; el que corre deja los
     * charcos detras. La cuenta la decide {@link WardenRules#volleyCount}: uno a la vida con la que
     * la habilidad entra y cuatro con el jefe casi muerto. (o_o)</p>
     */
    private static boolean vomitVolley(ServerLevel level, Warden warden, LivingEntity target,
                                       WardenTuning tuning, WardenAttack attack, int elapsed) {
        int shot = elapsed - attack.telegraphTicks();
        if (shot < 0 || shot % VOMIT_STAGGER != 0) {
            return false;
        }
        int index = shot / VOMIT_STAGGER;
        int shots = WardenRules.volleyCount(health(warden), 1, VOMIT_SHOTS_MAX,
                attack.unlockRatio());
        if (index >= shots) {
            return false;
        }
        vomitOne(level, warden, target, tuning);
        return false;
    }

    // --- el haz, compartido entre los dos pulsos ----------------------------------------------

    /** De donde sale el haz: el pecho. (o_o) */
    private static Vec3 chest(Warden warden) {
        return warden.getEyePosition().subtract(0.0D, 0.35D, 0.0D)
                .add(warden.getLookAngle().scale(0.35D));
    }

    /**
     * El dano de una habilidad <b>con la rabia por vida aplicada</b>. (o_o)
     *
     * <p><b>Un solo lugar para la escalada.</b> Todas las fuentes del jefe (garra, golpe basico,
     * zarcillos, gob, pisoton, grito y embestida) pasan por aca: si la curva viviera repetida en
     * siete llamadas, la primera que alguien agregue sin copiarla seria el ataque que no escala y
     * el jugador farmearia el ultimo tramo con ese. Ver {@link WardenRules#damageScale}.</p>
     */
    private static float damage(Warden warden, float base) {
        return base * WardenRules.damageScale(health(warden));
    }

    /** La fraccion de vida del Warden, de 0 a 1. (o_o) */
    private static float health(Warden warden) {
        float max = warden.getMaxHealth();
        if (!(max > 0.0F)) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, warden.getHealth() / max));
    }

    /** El trazo del haz: de la mirada al primer bloque. La cobertura es la contra. (o_o) */
    private static Beam beam(ServerLevel level, Warden warden) {
        return beamTo(level, warden, chest(warden)
                .add(warden.getLookAngle().scale(WardenAttack.SONIC_LANCE.maxBlocks())));
    }

    /**
     * El trazo hacia un punto concreto, cortado en el primer bloque. (o_o)
     *
     * <p><b>El alcance es el de la TABLA del ataque, no el de la config del guantelete.</b>
     * {@code wardenSonicRange} es del haz prestado del Guardian; la lanza sonica mide su alcance en
     * {@link WardenAttack#SONIC_LANCE} (cuarenta bloques), que es lectura de pelea y no balance del
     * arma del jugador. (o_o)</p>
     */
    private static Beam beamTo(ServerLevel level, Warden warden, Vec3 aim) {
        Vec3 from = chest(warden);
        double range = WardenAttack.SONIC_LANCE.maxBlocks();
        Vec3 delta = aim.subtract(from);
        Vec3 to = delta.length() > range ? from.add(delta.normalize().scale(range)) : aim;
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, warden));
        if (hit.getType() != HitResult.Type.MISS) {
            to = hit.getLocation();
        }
        return new Beam(from, to);
    }

    /**
     * Si el trazo cruza la caja del jugador: el veredicto de la esquiva. (o_o)
     *
     * <p><b>Distancia del segmento a la caja, no {@code AABB.clip}.</b> Las dos cosas dan lo mismo
     * cuando el segmento atraviesa la caja, pero el clip depende de que el rayo ENTREN por una cara:
     * con el extremo dentro del cuerpo (el caso normal, la linea apunta al pecho) hay versiones que
     * devuelven vacio y el haz se perdia sin decir nada. La distancia no tiene ese borde: si el
     * punto mas cercano del segmento esta dentro de la caja, es golpe. (o_o)</p>
     */
    private static boolean beamHits(Beam beam, ServerPlayer player) {
        AABB box = player.getBoundingBox().inflate(BEAM_HIT_MARGIN);
        Vec3 closest = closestOnSegment(beam.from(), beam.to(), box.getCenter());
        return box.distanceToSqr(closest) <= 1.0E-4D;
    }

    /** El punto del segmento mas cercano a un punto dado. (o_o) */
    private static Vec3 closestOnSegment(Vec3 from, Vec3 to, Vec3 point) {
        Vec3 delta = to.subtract(from);
        double lengthSqr = delta.lengthSqr();
        if (lengthSqr < 1.0E-6D) {
            return from;
        }
        double t = Math.max(0.0D, Math.min(1.0D, point.subtract(from).dot(delta) / lengthSqr));
        return from.add(delta.scale(t));
    }

    /**
     * El punto al que apunta un ataque: donde el jugador estaba hace {@code aimLagTicks}. (o_o)
     *
     * <p>La cuenta es la de {@link WardenAim}: posicion actual menos velocidad por ticks. A
     * velocidad constante es exactamente la posicion vieja; un cambio de direccion la corre y el
     * jugador se salva. {@code eyes} elige la cabeza (haces) o los pies (suelo). (o_o)</p>
     */
    private static Vec3 lagged(LivingEntity target, WardenAttack attack, boolean eyes) {
        if (target == null) {
            return null;
        }
        Vec3 base = eyes ? target.getEyePosition() : target.position();
        Vec3 velocity = target.getDeltaMovement();
        WardenAim.Point point = WardenAim.lagged(base.x, base.y, base.z,
                velocity.x, velocity.y, velocity.z, attack.aimLagTicks());
        return new Vec3(point.x(), point.y(), point.z());
    }

    /**
     * La cinta del haz: <b>SONIC_BOOM de vanilla, uno cada dos bloques</b>. (o_o)
     *
     * <p><b>El sello visual es el del Warden, no el del guantelete.</b> La particula propia del mod
     * es un anillo que ya usa el golpe sonico prestado; el haz del jefe tiene que leerse como el
     * ataque de vanilla y con el mismo peso. Dos bloques de separacion: uno por bloque con cuarenta
     * de alcance son cuarenta emisores por tick, y el SONIC_BOOM ya es grande. (o_o)</p>
     */
    private static void draw(ServerLevel level, Beam beam) {
        if (!ServerConfig.particles()) {
            return;
        }
        Vec3 delta = beam.to().subtract(beam.from());
        double length = delta.length();
        if (length < 0.2D) {
            return;
        }
        Vec3 step = delta.scale(1.0D / length);
        for (double travelled = 1.0D; travelled < length; travelled += BEAM_RING_STEP) {
            Vec3 at = beam.from().add(step.scale(travelled));
            level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1,
                    0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** El trazo de este tick. (o_o) */
    private record Beam(Vec3 from, Vec3 to) {
    }
}
