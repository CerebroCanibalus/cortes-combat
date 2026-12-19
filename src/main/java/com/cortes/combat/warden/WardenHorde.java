package com.cortes.combat.warden;

import com.cortes.combat.config.ServerConfig;
import com.cortes.combat.net.WardenEmergePayload;
import com.cortes.combat.net.WardenInfestPayload;
import com.cortes.combat.platform.CombatPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SculkShriekerBlock;
import net.minecraft.world.level.block.SculkSpreader;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * Las criaturas infestadas del Warden: quien sale, con que cuerpo, y los sensores que siembra. (o_o)
 *
 * <p><b>Todo vanilla, cero entidades nuevas.</b> Las cinco criaturas son {@code EntityType} de
 * siempre; lo unico que cambia es la marca de infestado ({@link WardenStore}) y tres atributos:
 * menos vida, mas velocidad, y el objetivo al jugador mas cercano. El "mas agresivo" es el
 * {@code target} puesto al salir, no una IA nueva. (^_^)</p>
 *
 * <p><b>Siempre hay un Warden; el terreno tiene DOS puertas.</b> El motor solo llama a esto desde el
 * tick de un Warden, asi que el invocador nunca falta. La puerta era el sculk -- la camada brotaba
 * sobre un bloque de sculk con aire arriba -- y en una arena sin hongos no habia camada: doce
 * intentos de grito morian en silencio. Ahora <b>sobre sculk brota lejos</b> (radio
 * {@link #SCULK_RADIUS}) y <b>sin sculk brota pegado al jefe</b> (radio {@link #FALLBACK_RADIUS}):
 * la guarida manda, y donde no hay guarida el enjambre sale de los pies del dueno. (o_o)</p>
 */
public final class WardenHorde {

    /** Tope de infestados vivos cerca de un Warden. Mas que esto satura y deja de dar miedo. (o_o) */
    private static final int MAX_INFESTED = 8;

    /** Cuanto dura el efecto de velocidad de un infestado: mas que cualquier pelea. (o_o) */
    private static final int SPEED_TICKS = 20 * 60 * 10;

    /**
     * Cuanto dura el blindaje contra el sol. (o_o)
     *
     * <p><b>El sculk no se quema de dia.</b> Un esqueleto o un zombi convertido en la superficie
     * arderia a los pocos segundos de salir el sol y la conversion no se veria: el jugador solo
     * encontraria un cadaver humeante. Una hora de resistencia al fuego cubre un ciclo entero de
     * dia y sobra para cualquier pelea; no se refresca porque el infestado no vive tanto. (o_o)</p>
     */
    private static final int FIREPROOF_TICKS = 20 * 60 * 60;

    /** La vida de un infestado: menos que la de su primo, para que se mate rapido. (o_o) */
    private static final float INFESTED_HEALTH = 8.0F;

    /** Ticks que tarda un infestado en salir de la tierra. (o_o) */
    private static final int RISE_TICKS = 20;

    /**
     * Cuantos sensores puede tener la red del Warden a la vez. (o_o)
     *
     * <p><b>El tope es la diferencia entre una red y una plaga.</b> Sin el, cada siembra sumaba uno
     * para siempre: a los dos minutos de pelea el piso era un campo de sensores y el jugador ya no
     * podia distinguir el aviso de un bloque mas. Cuatro alcanzan para rodear al jefe y para que el
     * ruido tenga ojos. (o_o)</p>
     */
    private static final int SENSOR_CAP = 4;

    /** El radio en que se cuentan los sensores de la red, en bloques. (o_o) */
    private static final int SENSOR_CAP_RADIUS = 12;

    /** El radio de siembra alrededor del Warden, en bloques. (o_o) */
    private static final int SEED_RADIUS = 7;

    /** La distancia minima al cuerpo del Warden: la red lo RODEA, no lo pisa. (o_o) */
    private static final int SEED_MIN = 2;

    /**
     * El radio en que se busca sculk: <b>la guarida manda</b>. (o_o)
     *
     * <p>Donde hay sculk hay camara, paredes y terreno del jefe, asi que el enjambre puede salir
     * lejos sin quedar en el aire. Diez bloques es casi todo lo que el jugador ve alrededor del
     * cuerpo, y el hongo es la prueba de que el Warden ya reclamo ese lugar. (o_o)</p>
     */
    private static final int SCULK_RADIUS = 10;

    /**
     * El radio <b>sin</b> sculk, y es mucho mas chico: el enjambre sale pegado al jefe. (o_o)
     *
     * <p><b>Tres bloques, no diez.</b> Sin sculk no hay guarida: la criatura <em>no</em> brota de un
     * terreno que no es suyo. Sale a los pies del Warden, donde el jugador la ve nacer y entiende de
     * donde viene; a diez bloques aparecia a la espalda sin explicacion y se leia como un spawn de
     * vanilla. El precio es que la camada se ve venir; la compensacion es que en ese terreno no hay
     * sensores ni red que la escondan.</p>
     *
     * <p>Y es la puerta que faltaba: sin ella, en una arena de piedra lisa el {@code trySpawn} moria
     * en silencio y la firma del jefe no existia. Ver {@link #findFloorSpawn}. (o_o)</p>
     */
    private static final int FALLBACK_RADIUS = 3;

    /**
     * Las criaturas que se caen ante el sculk, <b>por fase</b>. (o_o)
     *
     * <p><b>El escondite y la pelea no piden el mismo enjambre.</b> En la fase 1 el jugador no sabe
     * donde esta el jefe: lo que lo caza es el <b>cerdo de sculk</b>, que ronca y va cantando la
     * posicion, y el murcielago, que lo encuentra. El enderman no aparece hasta la fase 2, cuando el
     * jefe ya te vio y de lo que se trata es de <em>alcanzarte</em>: ahi el acarreador tiene sentido.
     * (o_o)</p>
     */
    private static final List<EntityType<? extends Mob>> TYPES_HIDING =
            List.<EntityType<? extends Mob>>of(EntityType.PIG, EntityType.BAT, EntityType.ZOMBIE,
                    EntityType.SKELETON, EntityType.CREEPER, EntityType.PILLAGER);

    private static final List<EntityType<? extends Mob>> TYPES_BOSS =
            List.<EntityType<? extends Mob>>of(EntityType.BAT, EntityType.ZOMBIE,
                    EntityType.SKELETON, EntityType.CREEPER, EntityType.PILLAGER,
                    EntityType.ENDERMAN);

    /**
     * Illagers que <b>solo se pueden INFECTAR</b>: nunca salen de la horda. (o_o)
     *
     * <p><b>El Evoker no esta y nunca va a estar: es inmune.</b> El pillager ya estaba en las
     * listas de la horda; estos cuatro se suman solo a la conversion de un cuerpo que ya existe.
     * La lista de spawn ({@link #TYPES_HIDING}/{@link #TYPES_BOSS}) no se toca: no aparecen
     * infestados de la nada. (o_o)</p>
     */
    private static final List<EntityType<? extends Mob>> INFECTABLE_ILLAGERS =
            List.<EntityType<? extends Mob>>of(EntityType.VINDICATOR, EntityType.ILLUSIONER,
                    EntityType.WITCH, EntityType.RAVAGER);

    /**
     * Radio en que un mob volador SI cuenta como objetivo: <b>8 bloques</b>. (o_o)
     *
     * <p><b>No se persigue ni se excava por un volador.</b> Un phantom o un ghast a veinte bloques
     * hacia que el Warden se hundiera tras el: no se llega y el cuerpo se pasa la vida cavando.
     * Si el volador esta encima o cerca, se lo considera objetivo (entra al medidor y se le puede
     * tirar una habilidad a distancia o un golpe); si se va mas lejos, se lo suelta. (o_o)</p>
     */
    public static final double FLYING_PREY_RADIUS = 8.0D;

    private static final Logger LOG = LoggerFactory.getLogger("cortescombat");

    private WardenHorde() {
    }

    /** Cuantos infestados vivos hay en el radio del Warden. (o_o) */
    public static int countInfested(ServerLevel level, Warden warden, double radius) {
        return level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(radius),
                WardenStore::infested).size();
    }

    /**
     * El mob no-sculk mas cercano que el Warden puede cazar. (o_o)
     *
     * <p><b>La clase, no un individuo.</b> El aggro de mob no fija un cuerpo: cada vez que el
     * objetivo actual muere o deja de ser presa, se vuelve a preguntar por el mas cercano, asi que
     * el Warden barre el grupo en vez de quedarse pegado al primero. Excluye a los infestados (son
     * suyos) y a otro Warden (no se comen entre jefes). (o_o)</p>
     */
    public static Mob nearestPrey(ServerLevel level, Warden warden, double radius) {
        Mob best = null;
        double bestDistance = Double.MAX_VALUE;
        double flyingLimit = FLYING_PREY_RADIUS * FLYING_PREY_RADIUS;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(radius),
                WardenHorde::isPrey)) {
            double distance = mob.distanceToSqr(warden);
            // **Un volador solo es objetivo si esta cerca**: no se lo persigue por el mapa. (o_o)
            if (isFlying(mob) && distance > flyingLimit) {
                continue;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = mob;
            }
        }
        return best;
    }

    /**
     * Cuantos mobs no-sculk hay en el radio: la clase que dispara el aggro de mob. (o_o)
     *
     * <p>Los voladores solo cuentan dentro de {@link #FLYING_PREY_RADIUS}: un phantom a treinta
     * bloques no alimenta el medidor ni sostiene la gracia. (o_o)</p>
     */
    public static int countPrey(ServerLevel level, Warden warden, double radius) {
        double flyingLimit = FLYING_PREY_RADIUS * FLYING_PREY_RADIUS;
        return level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(radius),
                mob -> isPrey(mob)
                        && (!isFlying(mob) || mob.distanceToSqr(warden) <= flyingLimit)).size();
    }

    /**
     * Si el mob vuela y por lo tanto no se persigue ni se excava por el. (o_o)
     *
     * <p><b>Varias formas de volar en vanilla y mods.</b> {@code FlyingMob} cubre ghast y phantom;
     * {@code FlyingAnimal} cubre abejas y loros; {@code Vex} vuela con su propio control; y
     * {@code FlyingPathNavigation}/{@code FlyingMoveControl} cubren a cualquier mod que use el
     * volador del juego. (o_o)</p>
     */
    public static boolean isFlying(Mob mob) {
        return mob instanceof FlyingMob
                || mob instanceof FlyingAnimal
                || mob instanceof Vex
                || mob.getNavigation() instanceof FlyingPathNavigation
                || mob.getMoveControl() instanceof FlyingMoveControl;
    }

    /**
     * Un mob <b>hostil</b> no-sculk, vivo y que no sea otro Warden ni un infestado. (o_o)
     *
     * <p><b>Los animales no son presa.</b> Antes alcanzaba con que fuera un {@code Mob}: una vaca
     * o una gallina a veinte bloques contaba como presa, refrescaba la gracia del aggro de mobs y
     * lo sumaba cada segundo, asi que el medidor no bajaba nunca aunque el Warden no tuviera a
     * quien cazar. Solo {@code Enemy} alimenta la caza y el medidor; la huida generica y la
     * conversion de mobs ya filtraban por hostiles, y esto las alinea. (o_o)</p>
     */
    private static boolean isPrey(Mob mob) {
        return mob.isAlive() && mob instanceof Enemy && !WardenStore.infested(mob)
                && !(mob instanceof Warden);
    }

    /**
     * Un intento de invocar una criatura. Devuelve sin hacer nada si ya hay demasiadas o si no hay
     * sculk cerca: el intervalo del reloj ya lo pone el motor. (o_o)
     */
    public static void trySpawn(ServerLevel level, Warden warden, RandomSource random) {
        trySpawn(level, warden, random, false);
    }

    /**
     * Lo mismo, con la fase: <b>el escondite y la pelea eligen distinto</b>. (o_o)
     *
     * <p><b>No es azar puro: es azar con situacion.</b> Si el jefe no te ve, el primero de la lista
     * es el que te encuentra (cerdo o murcielago); si estas lejos, el ballestero; si estas cerca, la
     * infanteria. Los topes de rol (un detector, un acarreador, dos a distancia) hacen que el
     * enjambre se <em>componga</em> en vez de salir cinco murcielagos seguidos. (o_o)</p>
     *
     * <p><b>Y el terreno ya no puede dejarlo mudo.</b> Primero busca sculk ({@link #SCULK_RADIUS});
     * si no hay, busca un piso cualquiera ({@link #FALLBACK_RADIUS}) y la criatura sale a los pies
     * del jefe. Cada salida temprana deja una linea en DEBUG con su motivo, porque el grito gasta
     * seis intentos y un grito mudo sin explicacion es indistinguible de un ataque roto. (o_o)</p>
     */
    public static void trySpawn(ServerLevel level, Warden warden, RandomSource random,
                                boolean hiding) {
        if (countInfested(level, warden, 48.0D) >= MAX_INFESTED) {
            // **La unica razon de fallo que es culpa de la pelea y no del terreno.** Se dice en
            // DEBUG porque el grito tiene seis intentos y un grito mudo se lee como un bug del
            // ataque: sin esta linea el log no distingue "no habia lugar" de "no se intento". (o_o)
            LOG.debug("[warden] camada llena: {} infestados vivos", MAX_INFESTED);
            return;
        }
        // **Dos puertas de terreno, y el sculk manda.** Sobre sculk la camada brota lejos, como
        // siempre; sin sculk sale pegada al jefe. La segunda no es un premio: es que la habilidad
        // exista fuera de una cueva de sculk. (o_o)
        BlockPos spawn = findSculkSpawn(level, warden.blockPosition(), SCULK_RADIUS, random);
        boolean onSculk = spawn != null;
        if (spawn == null) {
            spawn = findFloorSpawn(level, warden.blockPosition(), FALLBACK_RADIUS, random);
        }
        if (spawn == null) {
            LOG.debug("[warden] sin piso para la camada: ni sculk en {} ni suelo en {} bloques",
                    SCULK_RADIUS, FALLBACK_RADIUS);
            return;
        }
        Player nearest = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(), 48.0D,
                WardenEngine::attackable);
        EntityType<? extends Mob> type = pickType(level, warden, nearest, hiding, random);
        if (type == null) {
            LOG.debug("[warden] camada sin cupo de rol: los topes de la fase estan llenos");
            return;
        }
        Mob mob = type.create(level);
        if (mob == null) {
            return;
        }
        mob.moveTo(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D,
                random.nextFloat() * 360.0F, 0.0F);
        mob.setPersistenceRequired();
        tune(mob);
        WardenStore.markInfested(mob);
        WardenStore.setHomeWarden(mob, warden.getId());
        if (nearest != null) {
            mob.setTarget(nearest);
        }
        level.addFreshEntity(mob);
        // **El cliente tiene que saber cual es.** La marca vive en NBT de servidor y no viaja; el
        // tinte del render se pregunta por id, asi que se manda al agregar. (o_o)
        CombatPackets.sendToPlayersTrackingEntity(mob, new WardenInfestPayload(mob.getId()));
        rise(level, mob);
        if (!onSculk) {
            LOG.debug("[warden] camada sin sculk: {} sale a {} bloques del jefe",
                    mob.getType(), FALLBACK_RADIUS);
        }
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP,
                spawn.getX() + 0.5D, spawn.getY() + 0.4D, spawn.getZ() + 0.5D,
                18, 0.35D, 0.5D, 0.35D, 0.0D);
        level.playSound(null, spawn, SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /**
     * El tipo que toca, por situacion y con los topes de rol. {@code null} = no hay cupo. (o_o)
     *
     * <p>El orden es la decision: se recorre la preferencia y gana el primero que todavia no
     * agoto su cupo. La cola de la lista es el roster de la fase, asi que un enjambre nunca se
     * queda sin poder invocar. (o_o)</p>
     */
    @Nullable
    private static EntityType<? extends Mob> pickType(ServerLevel level, Warden warden,
                                                      Player player, boolean hiding,
                                                      RandomSource random) {
        for (EntityType<? extends Mob> type : preference(warden, player, hiding, random)) {
            if (fitsCaps(level, warden, type)) {
                return type;
            }
        }
        return null;
    }

    /** El orden de preferencia: lo que la situacion pide, y despues el roster de la fase. (o_o) */
    private static List<EntityType<? extends Mob>> preference(Warden warden, Player player,
                                                              boolean hiding, RandomSource random) {
        boolean seen = player != null && warden.hasLineOfSight(player);
        double distance = player == null ? 0.0D : warden.distanceTo(player);
        List<EntityType<? extends Mob>> order = new java.util.ArrayList<>();
        // **No te ve: el que te encuentra.** En la fase 1 el cerdo (ruido) y el murcielago (vista);
        // en la 2, el murcielago y el acarreador. (o_o)
        if (!seen) {
            if (hiding) {
                order.add(EntityType.PIG);
                order.add(EntityType.BAT);
            } else {
                order.add(EntityType.BAT);
                order.add(EntityType.ENDERMAN);
            }
        }
        // **Estas lejos: el ballestero.** Es el unico que castiga el aire abierto. (o_o)
        if (distance > 12.0D) {
            order.add(EntityType.PILLAGER);
            order.add(EntityType.SKELETON);
        }
        // **Estas cerca: la infanteria.** El orden entre zombi y creeper se sortea para que dos
        // invocaciones seguidas no se lean como una receta. (o_o)
        if (random.nextBoolean()) {
            order.add(EntityType.ZOMBIE);
            order.add(EntityType.CREEPER);
        } else {
            order.add(EntityType.CREEPER);
            order.add(EntityType.ZOMBIE);
        }
        for (EntityType<? extends Mob> type : hiding ? TYPES_HIDING : TYPES_BOSS) {
            if (!order.contains(type)) {
                order.add(type);
            }
        }
        return order;
    }

    /** Los topes de rol: un detector, un acarreador, dos a distancia. (o_o) */
    private static boolean fitsCaps(ServerLevel level, Warden warden, EntityType<?> type) {
        if (type == EntityType.BAT) {
            return countOf(level, warden, EntityType.BAT) < 1;
        }
        if (type == EntityType.ENDERMAN) {
            return countOf(level, warden, EntityType.ENDERMAN) < 1;
        }
        if (type == EntityType.PIG) {
            return countOf(level, warden, EntityType.PIG) < 2;
        }
        if (type == EntityType.PILLAGER || type == EntityType.SKELETON) {
            return countRanged(level, warden) < 2;
        }
        return true;
    }

    private static int countOf(ServerLevel level, Warden warden, EntityType<?> type) {
        return level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(48.0D),
                mob -> WardenStore.infested(mob) && mob.getType() == type).size();
    }

    private static int countRanged(ServerLevel level, Warden warden) {
        return level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(48.0D),
                mob -> WardenStore.infested(mob)
                        && (mob.getType() == EntityType.PILLAGER
                        || mob.getType() == EntityType.SKELETON)).size();
    }

    /**
     * Menos vida, mas rapido, ya marcado. <b>Cada cuerpo con SU numero.</b> (o_o)
     *
     * <p><b>La vida y la velocidad ya no son las mismas para todos.</b> Un murcielago con ocho de
     * vida era un tanque volador; un creeper con ocho moria antes de anclar. Y el ballestero
     * necesita <em>no</em> ser rapido: su contra es alcanzarlo mientras recarga. El "mas agresivo" lo
     * pone el target del llamador. (o_o)</p>
     */
    private static void tune(Mob mob) {
        float health = healthFor(mob.getType());
        var attribute = mob.getAttribute(Attributes.MAX_HEALTH);
        if (attribute != null) {
            attribute.setBaseValue(health);
            mob.setHealth(health);
        }
        int speed = speedFor(mob.getType());
        if (speed >= 0) {
            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPEED_TICKS, speed,
                    false, false));
        }
        // El sculk no se quema: ver FIREPROOF_TICKS. (o_o)
        mob.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, FIREPROOF_TICKS, 0, false,
                false));
        // **El ballestero sale ARMADO.** Sin ballesta un pillager no tiene ninguna meta de ataque
        // (vanilla solo le da la de ballesta, y exige tenerla en la mano); convertido o invocado,
        // salia a mirar. (o_o)
        if (mob instanceof net.minecraft.world.entity.monster.Pillager pillager) {
            pillager.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CROSSBOW));
        }
    }

    /** La vida de cada infestado: el detector y el acarreador son de papel. (o_o) */
    private static float healthFor(EntityType<?> type) {
        if (type == EntityType.BAT) {
            return 4.0F;
        }
        if (type == EntityType.ENDERMAN) {
            return 6.0F;
        }
        if (type == EntityType.PILLAGER || type == EntityType.ZOMBIE) {
            return 10.0F;
        }
        return INFESTED_HEALTH;
    }

    /** El amplificador de velocidad, o -1 para no darsela: el ballestero no corre. (o_o) */
    private static int speedFor(EntityType<?> type) {
        if (type == EntityType.BAT || type == EntityType.PIG || type == EntityType.PILLAGER) {
            return -1;
        }
        return 1;
    }

    /**
     * Marca la salida de la tierra: el cliente dibuja el ascenso y el servidor congela al mob. (o_o)
     *
     * <p><b>El aviso va a los jugadores cercanos, no a los que ya lo trackean.</b> Un invocado
     * acaba de entrar al mundo y puede no estar en la lista de tracking de este tick; el radio
     * cubre a cualquiera que pueda verlo salir. (o_o)</p>
     */
    private static void rise(ServerLevel level, Mob mob) {
        WardenStore.setRiseUntil(mob, level.getGameTime() + RISE_TICKS);
        CombatPackets.sendToPlayersNear(level, null, mob.getX(), mob.getY(), mob.getZ(), 48.0D,
                new WardenEmergePayload(mob.getId(), RISE_TICKS));
    }

    /**
     * Convierte un mob vivo que ya estaba ahi, en vez de invocar uno nuevo. (o_o)
     *
     * <p><b>El rework no solo fabrica criaturas: se come las que encuentra.</b> Un Warden que camina
     * por una cueva llena de zombis tiene que <em>reclutarlos</em>, no ignorarlos y escupir otros al
     * lado. La conversion es la misma que la de {@link #trySpawn} -- marca, vida corta, velocidad y
     * objetivo -- pero sin crear una entidad: el cuerpo que el jugador ya conocia cambia de bando.
     * Eso es mas barato que invocar (ni entidad ni chunk nuevo) y muchisimo mas inquietante. (o_o)</p>
     *
     * <p><b>Uno por llamada y con el mismo tope que la horda.</b> El motor la llama cada
     * {@code wardenInfectMobsInterval} ticks: convertir diez de golpe en un tick se lee como un bug
     * de render, y el tope de infestados existe para que la escena no se vuelva una masa. Los
     * infestados cuentan igual que los invocados, asi que un nido convertido frena la invocacion
     * automaticamente. (o_o)</p>
     *
     * <p><b>Solo {@code Enemy} y nunca otro jefe.</b> Aldeanos, animales y golems no se tocan (ya
     * hay demasiada carne enfadada con el jugador), y excluir a {@code Warden} evita que dos jefes se
     * declaren infestados entre si. (o_o)</p>
     */
    public static void infectMobs(ServerLevel level, Warden warden, RandomSource random,
                                  double radius, boolean hiding) {
        if (countInfested(level, warden, radius) >= MAX_INFESTED) {
            return;
        }
        List<EntityType<? extends Mob>> roster = hiding ? TYPES_HIDING : TYPES_BOSS;
        // **El grupo sano de illagers no se infecta.** Si los illagers van tres o mas y con vida,
        // le plantan cara al Warden; convertirlos por la espalda romperia esa pelea. (o_o)
        boolean illagersFight = WardenIllagers.groupFights(level, warden, radius);
        // **Una sola foto de los evokers del area**: preguntar el aura por candidato en el filtro
        // era un barrido de entidades por cada mob de la cueva. El area cubre a todo illager del
        // radio mas su aura alrededor. (o_o)
        List<Evoker> evokers = WardenIllagers.evokersAround(level, warden,
                radius + WardenIllagers.EVOKER_AURA_RADIUS);
        List<Mob> prey = level.getEntitiesOfClass(Mob.class, warden.getBoundingBox().inflate(radius),
                mob -> mob instanceof Enemy && !(mob instanceof Warden) && !WardenStore.infested(mob)
                        && (roster.contains(mob.getType())
                                || INFECTABLE_ILLAGERS.contains(mob.getType()))
                        // **El evoker es inmune siempre**: ni solo, ni sin aura, ni en grupo debil.
                        && !(mob instanceof Evoker)
                        && !(mob instanceof Raider
                                && (illagersFight
                                        || WardenIllagers.protectedByEvoker(evokers, mob))));
        if (prey.isEmpty()) {
            return;
        }
        Mob mob = prey.get(random.nextInt(prey.size()));
        // **El cupo se pregunta UNA vez, al elegido.** Preguntarlo por candidato en el filtro son
        // tres barridos por mob en una cueva llena de zombis, y el resultado es el mismo. (o_o)
        if (!fitsCaps(level, warden, mob.getType())) {
            return;
        }
        mob.setPersistenceRequired();
        tune(mob);
        WardenStore.markInfested(mob);
        WardenStore.setHomeWarden(mob, warden.getId());
        // El cuerpo ya esta en el mundo: los que lo trackean reciben el id para el tinte. (o_o)
        CombatPackets.sendToPlayersTrackingEntity(mob, new WardenInfestPayload(mob.getId()));
        rise(level, mob);
        // **El antiguo objetivo se borra ANTES de buscar al jugador.** Un illager que estaba
        // peleando al Warden conservaba ese target y lo seguia atacando aunque ya fuera infestado;
        // si no hay jugador cerca, tiene que quedar sin objetivo, no volver al jefe. (o_o)
        mob.setTarget(null);
        Player nearest = level.getNearestPlayer(warden.getX(), warden.getY(), warden.getZ(), 48.0D,
                WardenEngine::attackable);
        if (nearest != null) {
            mob.setTarget(nearest);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL,
                mob.getX(), mob.getY() + mob.getBbHeight() * 0.6D, mob.getZ(),
                20, 0.4D, 0.5D, 0.4D, 0.01D);
        level.playSound(null, mob.blockPosition(), SoundEvents.SCULK_CATALYST_BLOOM,
                SoundSource.HOSTILE, 1.2F, 0.8F);
        LOG.debug("[warden] infestado: {}", mob.getType());
    }

    /** Busca un bloque de sculk con dos de aire encima, dentro del radio. (o_o) */
    private static BlockPos findSculkSpawn(ServerLevel level, BlockPos center, int radius,
                                           RandomSource random) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dy = random.nextInt(5) - 2;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            BlockPos below = center.offset(dx, dy, dz);
            if (!isSculk(level.getBlockState(below))) {
                continue;
            }
            BlockPos spawn = below.above();
            if (!level.isEmptyBlock(spawn) || !level.isEmptyBlock(spawn.above())) {
                continue;
            }
            return spawn;
        }
        return null;
    }

    /**
     * Un piso solido con dos bloques de aire encima, <b>pegado al Warden</b>. (o_o)
     *
     * <p><b>Es el plan B y no compite con el sculk.</b> Se llama solo cuando
     * {@link #findSculkSpawn} no encontro nada, y busca en {@link #FALLBACK_RADIUS} bloques: el
     * cuerpo sale a los pies del jefe y no de la nada.</p>
     *
     * <p><b>La prueba del piso es la de vanilla</b> ({@code isFaceSturdy(..., UP)}), no
     * {@code canOcclude}: una losa, una escalera o un camino de tierra no ocluyen pero si sostienen a
     * un mob, y spawnear dentro de una losa es el unico error que se ve como un cuerpo atascado.</p>
     *
     * <p><b>El bloque que pisa el Warden no cuenta.</b> Ahi el suelo esta bajo sus pies y el aire lo
     * ocupa el: la criatura saldria dentro de su caja, empujada hacia afuera en el primer tick. Se
     * descarta la columna central y queda un anillo de 3 bloques. (o_o)</p>
     */
    private static BlockPos findFloorSpawn(ServerLevel level, BlockPos center, int radius,
                                           RandomSource random) {
        for (int attempt = 0; attempt < 24; attempt++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dy = random.nextInt(5) - 2;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            if (dx == 0 && dz == 0) {
                continue;
            }
            BlockPos below = center.offset(dx, dy, dz);
            if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                continue;
            }
            BlockPos spawn = below.above();
            if (!level.isEmptyBlock(spawn) || !level.isEmptyBlock(spawn.above())) {
                continue;
            }
            return spawn;
        }
        return null;
    }

    private static boolean isSculk(BlockState state) {
        return state.is(Blocks.SCULK) || state.is(Blocks.SCULK_VEIN) || state.is(Blocks.SCULK_CATALYST)
                || state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.SCULK_SHRIEKER);
    }

    /**
     * Siembra un sensor de sculk <b>cerca del Warden</b>, para que su ruido tenga ojos. (o_o)
     *
     * <p><b>Son sensores de VERDAD, y eso es la gracia:</b> el sensor de vanilla ya emite vibracion
     * cuando algo se mueve, asi que el Warden lo escucha por su propio sistema. No hay que cablear
     * nada: plantar el bloque es plantar la amenaza. (o_o)</p>
     *
     * <p><b>Cerca de EL y no del jugador, con tope.</b> La version anterior sembraba alrededor del
     * jugador cada quince o veinte segundos y el terreno terminaba cubierto: una red que el jugador
     * encontraba en todas partes deja de ser suya. Ahora es la red del jefe -- dos a siete bloques
     * de su cuerpo, donde el no llega a ver -- y se planta solo si hay menos de
     * {@link #SENSOR_CAP} en {@link #SENSOR_CAP_RADIUS} bloques. (o_o)</p>
     */
    public static void seedSensor(ServerLevel level, Warden warden, RandomSource random) {
        plantSensor(level, warden.blockPosition(), SEED_RADIUS, random);
    }

    /**
     * Planta UN sensor de sculk cerca de un punto, si la red todavia tiene cupo. (o_o)
     *
     * <p><b>La red es una sola y el tope tambien.</b> Lo llaman la siembra del jefe y la crisalida
     * del creeper: si el creeper planta sin mirar el tope, dos crisalidas convierten el piso en un
     * campo de sensores y el aviso deja de leerse. Devuelve si lo puso. (o_o)</p>
     */
    public static boolean plantSensor(ServerLevel level, BlockPos around, int radius,
                                      RandomSource random) {
        if (sensorsAround(level, around) >= SENSOR_CAP) {
            return false;
        }
        for (int attempt = 0; attempt < 20; attempt++) {
            int dx = random.nextInt(radius * 2 + 1) - radius;
            int dz = random.nextInt(radius * 2 + 1) - radius;
            // Ni encima del punto ni en el borde exacto: la red tiene que rodearlo.
            if (Math.abs(dx) < SEED_MIN && Math.abs(dz) < SEED_MIN) {
                continue;
            }
            BlockPos base = around.offset(dx, 0, dz);
            for (int dy = -3; dy <= 3; dy++) {
                BlockPos candidate = base.offset(0, dy, 0);
                if (!level.isEmptyBlock(candidate)) {
                    continue;
                }
                BlockPos floor = candidate.below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) {
                    continue;
                }
                level.setBlockAndUpdate(candidate, Blocks.SCULK_SENSOR.defaultBlockState());
                level.sendParticles(ParticleTypes.SCULK_SOUL,
                        candidate.getX() + 0.5D, candidate.getY() + 0.6D, candidate.getZ() + 0.5D,
                        8, 0.3D, 0.3D, 0.3D, 0.01D);
                level.playSound(null, candidate, SoundEvents.SCULK_SENSOR_PLACE,
                        SoundSource.BLOCKS, 1.0F, 1.0F);
                return true;
            }
        }
        return false;
    }

    /** Cuantos sensores de sculk hay ya en el radio de la red. (o_o) */
    private static int sensorsAround(ServerLevel level, BlockPos center) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int count = 0;
        for (int dx = -SENSOR_CAP_RADIUS; dx <= SENSOR_CAP_RADIUS; dx++) {
            for (int dy = -SENSOR_CAP_RADIUS; dy <= SENSOR_CAP_RADIUS; dy++) {
                for (int dz = -SENSOR_CAP_RADIUS; dz <= SENSOR_CAP_RADIUS; dz++) {
                    cursor.setWithOffset(center, dx, dy, dz);
                    if (level.getBlockState(cursor).is(Blocks.SCULK_SENSOR)) {
                        count++;
                        if (count >= SENSOR_CAP) {
                            return count;
                        }
                    }
                }
            }
        }
        return count;
    }

    /**
     * Corrompe el suelo por donde camina el Warden. (o_o)
     *
     * <p><b>El rastro es la prueba de que estuvo.</b> La fase 1 se juega en el sculk y el jefe
     * camina por lo que era pasto: si el suelo se queda limpio, el jugador no tiene ninguna marca
     * del paso del bicho y la amenaza empieza y termina en la pelea. Convertir el piso deja la
     * huella a la vista -- y ademas da sculk donde despues emergen los infestados. (o_o)</p>
     *
     * <p><b>Solo bloques naturales, uno por llamada.</b> La lista es corta a proposito (tierra,
     * piedra, deepslate, arena, grava, musgo, netherrack, alma): lo que se corrompe se puede
     * volver a poner, pero una lista abierta convertiria cualquier construccion en sculk y eso no
     * es terror, es vandalismo. Un bloque cada diez ticks deja una linea, no una pared. (o_o)</p>
     */
    public static void infectTrail(ServerLevel level, Warden warden, RandomSource random) {
        BlockPos feet = warden.blockPosition();
        for (int attempt = 0; attempt < 3; attempt++) {
            BlockPos inside = feet.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            BlockPos below = inside.below();
            if (canInfect(level.getBlockState(below))
                    && level.setBlockAndUpdate(below, Blocks.SCULK.defaultBlockState())) {
                dust(level, below);
                return;
            }
            if (canInfect(level.getBlockState(inside))
                    && level.setBlockAndUpdate(inside, Blocks.SCULK.defaultBlockState())) {
                dust(level, inside);
                return;
            }
        }
    }

    /** La lista corta de lo que el sculk puede comerse. (o_o) */
    private static boolean canInfect(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE)
                || state.is(Blocks.TUFF) || state.is(Blocks.GRAVEL) || state.is(Blocks.SAND)
                || state.is(Blocks.RED_SAND) || state.is(Blocks.CLAY)
                || state.is(Blocks.MOSS_BLOCK) || state.is(Blocks.NETHERRACK)
                || state.is(Blocks.SOUL_SAND) || state.is(Blocks.SOUL_SOIL);
    }

    /** El polvo del bloque que se acaba de corromper. (o_o) */
    private static void dust(ServerLevel level, BlockPos pos) {
        if (!ServerConfig.particles()) {
            return;
        }
        level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, pos.getX() + 0.5D, pos.getY() + 1.0D,
                pos.getZ() + 0.5D, 6, 0.3D, 0.2D, 0.3D, 0.0D);
    }

    /** Probabilidad de que un shrieker sembrado por el Warden pueda invocar: <b>30 %</b>. (o_o) */
    public static final double SHRIEKER_SUMMON_CHANCE = 0.30D;

    /**
     * Radio del barrido tras sembrar sculk, para encontrar los shriekers nuevos. (o_o)
     *
     * <p><b>Seis bloques y no doce.</b> El sembrador de nivel arranca con veinte de carga y cada
     * brote cuesta diez, asi que a lo sumo avanza unos pocos bloques; el cubo de 12 (25^3 = 15.625
     * lecturas, dos veces por cada infestado muerto y nueve veces en el requiem del jefe) era un
     * pico de trabajo por nada. Seis en horizontal y cuatro en vertical alcanza de sobra. (o_o)</p>
     */
    private static final int SPREAD_SCAN_RADIUS = 6;

    /** Cuanto sube y baja el barrido de shriekers: el sculk no salta ocho bloques. (o_o) */
    private static final int SPREAD_SCAN_VERTICAL = 4;

    /**
     * La muerte de un infestado siembra sculk alrededor (el {@code SculkSpreader} del catalizador).
     *
     * <p><b>Matar tiene un costo diferido:</b> el cadaver deja crecer sculk, que despues puede
     * volverse sensor. El jugador no se libra de la amenaza matando; la riega. (o_o)</p>
     *
     * <p><b>Los shriekers que deja el Warden pueden invocar de verdad, pero solo el 30 %.</b> El
     * sembrador de nivel los crea con {@code can_summon = false} (son los de adorno del mundo);
     * aca se toma una foto de los que ya existian, se siembra, y a los NUEVOS se les pone
     * {@code can_summon = true} con probabilidad {@link #SHRIEKER_SUMMON_CHANCE}. Los viejos no se
     * tocan. (o_o)</p>
     */
    public static void spreadSculk(ServerLevel level, BlockPos pos, RandomSource random) {
        Set<BlockPos> before = shriekersAround(level, pos, SPREAD_SCAN_RADIUS, SPREAD_SCAN_VERTICAL);
        SculkSpreader spreader = SculkSpreader.createLevelSpreader();
        spreader.addCursors(pos, 20);
        for (int step = 0; step < 8; step++) {
            spreader.updateCursors(level, pos, random, true);
        }
        for (BlockPos shrieker : shriekersAround(level, pos, SPREAD_SCAN_RADIUS,
                SPREAD_SCAN_VERTICAL)) {
            if (before.contains(shrieker)) {
                continue;
            }
            BlockState state = level.getBlockState(shrieker);
            if (!state.is(Blocks.SCULK_SHRIEKER)
                    || !state.hasProperty(SculkShriekerBlock.CAN_SUMMON)) {
                continue;
            }
            boolean summon = random.nextDouble() < SHRIEKER_SUMMON_CHANCE;
            if (state.getValue(SculkShriekerBlock.CAN_SUMMON) != summon) {
                level.setBlockAndUpdate(shrieker,
                        state.setValue(SculkShriekerBlock.CAN_SUMMON, summon));
            }
        }
    }

    /** Los shriekers de sculk en el cubo alrededor del punto, para no tocar los del mundo. (o_o) */
    private static Set<BlockPos> shriekersAround(ServerLevel level, BlockPos center, int radius,
                                                 int vertical) {
        Set<BlockPos> found = new HashSet<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -vertical; dy <= vertical; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    cursor.setWithOffset(center, dx, dy, dz);
                    if (level.getBlockState(cursor).is(Blocks.SCULK_SHRIEKER)) {
                        found.add(cursor.immutable());
                    }
                }
            }
        }
        return found;
    }
}
