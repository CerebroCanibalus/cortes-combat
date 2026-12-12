package com.cortes.combat.warden;

import com.cortes.combat.anim.EntityAnimations;
import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.fx.Shake;
import com.cortes.combat.fx.ShakeKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * El requiem del Warden: <b>lo que pasa entre que muere y que desaparece</b>. (o_o)
 *
 * <h2>Por que existe</h2>
 *
 * <p><b>Porque el Warden no muere: se apaga.</b> El juego base lo tira al piso en un segundo y lo
 * borra a los veinte ticks, y un jefe que costo una pelea de cuatro minutos merece que el mundo lo
 * note. El requiem estira la muerte a {@link #DRAMA_TICKS} (4,8 s), la cuenta con clips propios y
 * la llena de tres cosas: <b>almas que salen disparadas</b>, <b>sculk donde caen</b> y un
 * <b>estallido final de fuego azul</b>. (o_o)</p>
 *
 * <h2>Todo sale del reloj, nada de listas</h2>
 *
 * <p><b>No hay estado mutable estatico ni entidades nuevas.</b> El show se recompone cada tick a
 * partir de dos numeros guardados en el NBT del cadaver ({@link WardenStore#deathStart} y
 * {@link WardenStore#deathUntil}) y del UUID del jefe, que decide el angulo y la distancia de cada
 * alma. Eso lo vuelve <b>reanudable</b>: si el chunk se descarga en el medio y vuelve, el reloj
 * sigue diciendo donde estaba el show y el requiem se cierra solo en vez de dejar un cadaver
 * congelado. Es la misma regla que el enfriamiento de las habilidades. (o_o)</p>
 *
 * <h2>El temblor es lento a proposito</h2>
 *
 * <p><b>No es un golpe: es un estado.</b> Se manda un pulso largo de {@link ShakeKind#WARDEN_DEATH}
 * cada {@link #TREMOR_INTERVAL} ticks, y como cada uno dura mas que el intervalo, los pulsos se
 * pisan y el resultado es un zumbido que sube y baja -- lo unico largo de la tabla, porque
 * {@code everyShakeIsShort} mide un IMPULSO y este sigue siendo corto. El remate final si es un
 * reventon comun, para que el ultimo tick pese mas que los otros. (o_o)</p>
 */
public final class WardenDeath {

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    /**
     * Lo que dura el requiem, en ticks (96 = 4,8 s). (o_o)
     *
     * <p><b>Es LECTURA y no balance.</b> La muerte tiene que alcanzar para que las nueve almas
     * salgan, vuelen y caigan; con dos segundos el show se pisa a si mismo y con ocho el jugador se
     * aburre mirando un cadaver. Es el mismo criterio que los relojes de {@code WardenAttack}. (o_o)</p>
     */
    public static final int DRAMA_TICKS = 96;

    /** Cuantas almas salen disparadas antes del estallido. (o_o) */
    private static final int SOULS = 9;

    /** Cada cuantos ticks sale un alma: la fila tarda 72 de los 96. (o_o) */
    private static final int SOUL_INTERVAL = 8;

    /** Cuanto vuela un alma hasta caer: la parabola es fija, el destino lo decide el UUID. (o_o) */
    private static final int FLIGHT_TICKS = 18;

    /** La gravedad del vuelo, la misma de {@code SculkGob} para que se lean como el mismo material. (o_o) */
    private static final double GRAVITY = 0.04D;

    /** Hasta donde caen las almas: 3 a 9 bloques alrededor del cadaver. (o_o) */
    private static final double SOUL_MIN_BLOCKS = 3.0D;
    private static final double SOUL_MAX_BLOCKS = 9.0D;

    /** El techo y el piso del desnivel: un barranco no puede mandar un alma veinte bloques abajo. (o_o) */
    private static final double SOUL_RISE = 6.0D;
    private static final double SOUL_DROP = 8.0D;

    /** Cada cuantos ticks late el temblor: mas corto que su duracion, asi los pulsos se pisan. (o_o) */
    private static final int TREMOR_INTERVAL = 12;

    /**
     * La experiencia extra que suelta el jefe, <b>en orbes</b>. (o_o)
     *
     * <p><b>Vanilla da cinco y esto es un jefe de verdad.</b> Se reparte en {@link #ORB_WAVES}
     * tandas para que caiga una lluvia de orbes y no tres numeros grandes: {@code award} parte un
     * monto en los valores de siempre (149, 73, 17...), asi que la forma de tener muchos es pedir
     * muchos chicos. (^_^)</p>
     */
    public static final int REQUIEM_XP = 320;

    /** En cuantas tandas se reparte el premio: veinte puntos por tanda. (o_o) */
    private static final int ORB_WAVES = 16;

    /** El teal del Warden, el mismo polvo del gob: un solo color para todo lo suyo. (o_o) */
    private static final DustParticleOptions DUST =
            new DustParticleOptions(new Vector3f(0.13F, 0.72F, 0.70F), 1.35F);

    private WardenDeath() {
    }

    /**
     * Empieza el requiem: congela el cadaver, le pone su clip y arranca el reloj. (o_o)
     *
     * <p><b>La IA se apaga.</b> Un cuerpo muerto sigue tickeando el brain si nadie lo frena, y el
     * Warden caminaria mientras se muere. {@code setNoAi} es la unica puerta que apaga sentidos,
     * objetivo y controles de una. (o_o)</p>
     */
    public static void start(ServerLevel level, Warden warden) {
        long now = level.getGameTime();
        WardenStore.setDeathStart(warden, now);
        WardenStore.setDeathUntil(warden, now + DRAMA_TICKS);
        warden.setNoAi(true);
        warden.getNavigation().stop();
        warden.setDeltaMovement(Vec3.ZERO);
        // **El clip es del mod y dura lo mismo que el show.** El de vanilla se cae en veinte ticks;
        // este se arrodilla, se arquea y se hunde, que es lo que el jugador va a mirar. (o_o)
        EntityAnimations.play(warden, WardenAnimationIds.DEATH, DRAMA_TICKS);
        // **El sonido de muerte ya lo pone el juego.** Repetirlo aca sonaria dos veces; lo que se
        // suma es el sculk floreciendo, que es el aviso de que el cuerpo va a sembrar. (o_o)
        level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM,
                SoundSource.HOSTILE, 4.0F, 0.55F);
        LOG.info("[warden] el jefe cae: empieza el requiem de {} ticks", DRAMA_TICKS);
    }

    /**
     * Tickea el requiem. <b>Devuelve si el cadaver ya no pelea</b>, o sea siempre que este archivo
     * tenga algo que decir. (o_o)
     *
     * <p>El motor de combate pregunta esto antes que nada: un Warden muerto no elige ataques, no
     * camina, no excava. Su unico comportamiento es este show. (o_o)</p>
     */
    public static boolean tick(ServerLevel level, Warden warden) {
        long until = WardenStore.deathUntil(warden);
        if (until == 0L) {
            return warden.isDeadOrDying();
        }
        long now = level.getGameTime();
        long start = WardenStore.deathStart(warden);
        int elapsed = (int) (now - start);
        // **Si revivio, el show se cancela.** Un totem, un comando o un mod de resurreccion pueden
        // devolverle la vida al cadaver a mitad del requiem; seguir hasta el final lo retiraria vivo
        // a los cuatro segundos. (o_o)
        if (!warden.isDeadOrDying()) {
            WardenStore.setDeathUntil(warden, 0L);
            WardenStore.setDeathStart(warden, 0L);
            EntityAnimations.stop(warden);
            warden.setNoAi(false);
            return false;
        }
        // **Un cadaver que encontro el chunk descargado se retira sin show.** Volver a un mundo con
        // un jefe muerto a medio requiem no puede dejar el cuerpo ahi: si el reloj se paso de largo
        // (dos veces la duracion), no hay nada que mostrar. (o_o)
        if (elapsed > DRAMA_TICKS * 2) {
            LOG.info("[warden] el requiem quedo viejo ({} ticks): se retira el cadaver", elapsed);
            finish(warden);
            return true;
        }
        if (now >= until) {
            burst(level, warden);
            finish(warden);
            return true;
        }
        if (elapsed % TREMOR_INTERVAL == 0) {
            Shake.around(level, warden.getX(), warden.getY(), warden.getZ(), ShakeKind.WARDEN_DEATH);
            level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_HEARTBEAT,
                    SoundSource.HOSTILE, 2.6F, 0.5F);
        }
        for (int index = 0; index < SOULS; index++) {
            int age = elapsed - index * SOUL_INTERVAL;
            if (age < 0 || age > FLIGHT_TICKS) {
                continue;
            }
            Vec3 from = chest(warden);
            Vec3 to = landing(level, warden, index);
            if (age == 0) {
                launch(level, from, index);
            } else if (age == FLIGHT_TICKS) {
                land(level, to, index);
            } else {
                trail(level, pathPoint(from, to, age));
            }
        }
        return true;
    }

    /**
     * El estallido final: <b>fuego azul, almas, sculk y el premio</b>. (o_o)
     *
     * <p>Es el unico momento del show que suena a explosion, y a proposito: nueve almas saliendo
     * una tras otra son un presagio, y esto es el remate. No rompe bloques -- lo que deja es
     * sculk, que es la herencia del jefe y no un crater. (o_o)</p>
     */
    private static void burst(ServerLevel level, Warden warden) {
        Vec3 at = warden.position().add(0.0D, warden.getBbHeight() * 0.45D, 0.0D);
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z,
                    90, 1.7D, 2.1D, 1.7D, 0.16D);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z,
                    60, 1.5D, 1.9D, 1.5D, 0.12D);
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z,
                    45, 1.3D, 1.7D, 1.3D, 0.10D);
            level.sendParticles(DUST, at.x, at.y, at.z, 55, 1.7D, 2.1D, 1.7D, 0.22D);
        }
        level.playSound(null, warden.blockPosition(), SoundEvents.WARDEN_HURT,
                SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, warden.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM,
                SoundSource.HOSTILE, 4.0F, 0.45F);
        Shake.around(level, at.x, at.y, at.z, ShakeKind.EXPLOSION);
        // **El cuerpo siembra sculk al irse**, como los infestados: matar al jefe no lo saca del
        // mundo, lo deja creciendo. (o_o)
        WardenHorde.spreadSculk(level, warden.blockPosition(), level.getRandom());
        reward(level, at);
        LOG.info("[warden] el requiem termina: explota, suelta {} de experiencia y siembra sculk",
                REQUIEM_XP);
    }

    /** El premio: {@link #REQUIEM_XP} repartidos en tandas chicas para que sea una lluvia. (o_o) */
    private static void reward(ServerLevel level, Vec3 at) {
        RandomSource random = level.getRandom();
        int perWave = Math.max(1, REQUIEM_XP / ORB_WAVES);
        for (int wave = 0; wave < ORB_WAVES; wave++) {
            Vec3 spot = at.add((random.nextDouble() - 0.5D) * 1.6D,
                    random.nextDouble() * 1.2D,
                    (random.nextDouble() - 0.5D) * 1.6D);
            ExperienceOrb.award(level, spot, perWave);
        }
    }

    /** El pecho, de donde salen las almas y donde se dibuja el primer chispazo. (o_o) */
    private static Vec3 chest(Warden warden) {
        return warden.position().add(0.0D, warden.getBbHeight() * 0.55D, 0.0D);
    }

    /**
     * Donde cae el alma numero {@code index}: <b>angulo y distancia salen del UUID del jefe</b>.
     * (o_o)
     *
     * <p><b>Sin dados por tick.</b> Si el destino se sorteara en cada tick, el alma temblaria y el
     * punto donde infecta no seria el que se vio volar. Sembrado del UUID e {@code index}, el mismo
     * par da siempre el mismo punto, y por eso el dibujo y el aterrizaje coinciden sin guardar
     * nada. (o_o)</p>
     */
    private static Vec3 landing(ServerLevel level, Warden warden, int index) {
        long seed = warden.getUUID().getMostSignificantBits() * 31L + index * 0x9E3779B97F4A7C15L;
        RandomSource random = RandomSource.create(seed);
        double angle = random.nextDouble() * Math.PI * 2.0D;
        double distance = SOUL_MIN_BLOCKS
                + random.nextDouble() * (SOUL_MAX_BLOCKS - SOUL_MIN_BLOCKS);
        double x = warden.getX() + Math.cos(angle) * distance;
        double z = warden.getZ() + Math.sin(angle) * distance;
        double floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(x), Mth.floor(z));
        double y = Mth.clamp(floor, warden.getY() - SOUL_DROP, warden.getY() + SOUL_RISE);
        return new Vec3(x, y + 0.2D, z);
    }

    /** El chispazo de salida: almas y polvo del pecho, y el clic del sculk cobrando. (o_o) */
    private static void launch(ServerLevel level, Vec3 from, int index) {
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z,
                    10, 0.35D, 0.45D, 0.35D, 0.06D);
            level.sendParticles(DUST, from.x, from.y, from.z, 6, 0.3D, 0.4D, 0.3D, 0.05D);
        }
        level.playSound(null, BlockPos.containing(from), SoundEvents.SCULK_BLOCK_CHARGE,
                SoundSource.HOSTILE, 1.3F, 0.6F + index * 0.05F);
    }

    /**
     * La parabola del alma, <b>la misma forma que {@code SculkGob#pathPoint}</b>. (o_o)
     *
     * <p>La velocidad sale del destino: la distancia dividida por los ticks de vuelo, mas media
     * gravedad por tick en vertical. Con eso el punto del tick {@link #FLIGHT_TICKS} cae exacto en
     * el destino, y el dibujo del vuelo y el sculk que se siembra son el mismo punto. (o_o)</p>
     */
    private static Vec3 pathPoint(Vec3 from, Vec3 to, int tick) {
        double t = tick;
        Vec3 velocity = to.subtract(from).scale(1.0D / FLIGHT_TICKS)
                .add(0.0D, 0.5D * GRAVITY * FLIGHT_TICKS, 0.0D);
        return from.add(velocity.scale(t)).add(0.0D, -GRAVITY * t * (t - 1.0D) * 0.5D, 0.0D);
    }

    /** El rastro: un alma y un grano de polvo en el punto exacto de la parabola. (o_o) */
    private static void trail(ServerLevel level, Vec3 at) {        if (!ServerConfig.particles()) {
            return;
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
        level.sendParticles(DUST, at.x, at.y, at.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
    }

    /**
     * El aterrizaje de un alma: <b>ahi nace el sculk</b>. (o_o)
     *
     * <p>Se siembra con el sembrador del catalizador ({@link WardenHorde#spreadSculk}), el mismo
     * que dejan los infestados al morir: el jugador ve la mancha crecer y entiende que el jefe
     * murio sembrando, no solo desaparecio. (o_o)</p>
     */
    private static void land(ServerLevel level, Vec3 at, int index) {
        WardenHorde.spreadSculk(level, BlockPos.containing(at), level.getRandom());
        if (ServerConfig.particles()) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + 0.1D, at.z,
                    12, 0.4D, 0.2D, 0.4D, 0.03D);
            level.sendParticles(DUST, at.x, at.y + 0.1D, at.z, 8, 0.45D, 0.2D, 0.45D, 0.04D);
        }
        level.playSound(null, BlockPos.containing(at), SoundEvents.SCULK_BLOCK_PLACE,
                SoundSource.HOSTILE, 1.6F, 0.7F + index * 0.04F);
    }

    /** Cierra el show: limpia el reloj y retira el cadaver que quedo congelado. (o_o) */
    private static void finish(Warden warden) {
        WardenStore.setDeathUntil(warden, 0L);
        WardenStore.setDeathStart(warden, 0L);
        if (warden.getRemovalReason() == null) {
            warden.remove(Entity.RemovalReason.KILLED);
        }
    }
}
