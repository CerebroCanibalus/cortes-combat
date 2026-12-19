package com.cortes.combat.client;

import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.ranged.ArrowTrailRules;
import com.cortes.combat.ranged.TrailLength;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * El rastro de los proyectiles: <b>la estela de posiciones que deja cada uno</b>.
 *
 * <h2>Una cinta, no particulas</h2>
 *
 * <p>La version anterior emitia marcas cuadradas. Aunque se tocaran, seguian siendo quads sueltos:
 * no hay forma de que un quad se disuelva en un damero ni de que fluctue como una estela. Lo que se
 * guarda ahora es <b>la linea de posiciones</b> y la dibuja {@link ProjectileTrailRenderer} como
 * una cinta con shader propio. (o_o)</p>
 *
 * <h2>Que proyectiles</h2>
 *
 * <p><b>Casi todos.</b> Flechas, tridentes, bolas de nieve, huevos, perlas, pociones y botellas de
 * experiencia; tambien llama-spit y balas de shulker. <b>Y el fuego</b>, desde la ultima ronda: el
 * proyectil de Mungus es un fireball y las cargas de viento no dejaban rastro, asi que
 * {@link AbstractHurtingProjectile} dejo de estar excluido -- su cinta es naranja de llama, o
 * celeste palido si es una carga de viento. El unico que queda afuera es el anzuelo
 * ({@link FishingHook}), porque su linea es la cuerda. (o_o)</p>
 *
 * <h2>El largo sale de la velocidad</h2>
 *
 * <p><b>Un tiro rapido deja una estela larga y uno lento una corta</b>, que es lo que el dueno
 * pidio: la nieve se lee corta y la flecha larga. El reloj es un numero de ticks que se fija al
 * nacer -- {@code BASE * velocidad / flecha} -- y se recorta entre {@link #MIN_TRAIL_TICKS} y
 * {@link #MAX_TRAIL_TICKS}. Una flecha a plena carga da diez ticks; una bola de nieve, cuatro. (^_^)</p>
 *
 * <h2>La historia tiene edad</h2>
 *
 * <p>Cada muestra guarda el tick en que se tomo. El renderer calcula la edad de cada tramo contra
 * el reloj del mundo, asi que un proyectil que se clava <b>se apaga solo</b> mientras la cinta se
 * queda donde estaba: la estela es humo, no una parte del proyectil. Un proyectil quieto desde
 * antes de entrar al mundo no tiene historia que mostrar -- el primer escaneo solo anota.
 * (⌒‿⌒)</p>
 */
public final class ProjectileTrail {

    /** Hasta donde se dibujan rastros, en bloques. Mas lejos no se lee ninguna cinta. */
    private static final double REACH = 64.0D;

    /** Tope de proyectiles con rastro simultaneo. */
    private static final int MAX_PROJECTILES = 24;

    /** Los dos topes y la referencia viven en {@link TrailLength}, que es puro y tiene test. */
    public static final int MIN_TRAIL_TICKS = TrailLength.MIN_TICKS;

    /** Ver {@link TrailLength#MAX_TICKS}. */
    public static final int MAX_TRAIL_TICKS = TrailLength.MAX_TICKS;

    /** Muestras por proyectil: la vida maxima, mas las dos de la cabeza. */
    public static final int MAX_SAMPLES = MAX_TRAIL_TICKS + 2;

    /** Debajo de esto el proyectil cuenta como clavado (0,06 bloques de desplazamiento). */
    private static final double MIN_MOVE_SQR = 0.004D;

    /** Cada cuantas flechas se deja una chispa de encantamiento. Ver {@link #sparkle}. */
    private static final int SPARKLE_EVERY = 3;

    private static final Map<UUID, Trail> TRAILS = new HashMap<>();

    private static int sparkleCounter;

    private ProjectileTrail() {
    }

    /**
     * Un proyectil y su estela, en un anillo de posiciones.
     *
     * <p>Un anillo y no una lista: esto corre veinte veces por segundo por proyectil, y una lista
     * que crece y se poda es basura. El indice 0 es la muestra <b>mas nueva</b>; el renderer la lee
     * asi. (o_o)</p>
     */
    public static final class Trail {

        private final double[] xs = new double[MAX_SAMPLES];
        private final double[] ys = new double[MAX_SAMPLES];
        private final double[] zs = new double[MAX_SAMPLES];
        private final long[] ticks = new long[MAX_SAMPLES];

        private int count;
        private int next;
        private int rgb = ArrowTrailRules.NORMAL;
        private boolean enchanted;
        private int lifetime = TrailLength.BASE_TICKS;
        private long lastMoveTick;
        private long lastSeenTick;
        private Vec3 lastPos;
        private boolean moving;

        private Trail() {
        }

        private void append(Vec3 position, long tick, int colour, boolean sparkles) {
            xs[next] = position.x;
            ys[next] = position.y;
            zs[next] = position.z;
            ticks[next] = tick;
            next = (next + 1) % MAX_SAMPLES;
            if (count < MAX_SAMPLES) {
                count++;
            }
            rgb = colour;
            enchanted = sparkles;
        }

        /** El indice del anillo para una edad: 0 es la muestra mas nueva. */
        private int index(int age) {
            return ((next - 1 - age) % MAX_SAMPLES + MAX_SAMPLES) % MAX_SAMPLES;
        }

        /** Cuantas muestras hay guardadas. */
        public int size() {
            return count;
        }

        public double x(int age) {
            return xs[index(age)];
        }

        public double y(int age) {
            return ys[index(age)];
        }

        public double z(int age) {
            return zs[index(age)];
        }

        public long tick(int age) {
            return ticks[index(age)];
        }

        /** Cuantos ticks vive esta estela. Sale de la velocidad al nacer. */
        public int lifetime() {
            return lifetime;
        }

        public int rgb() {
            return rgb;
        }

        public boolean enchanted() {
            return enchanted;
        }
    }

    /** Una vez por tick de cliente, desde {@code ClientTasks}. */
    public static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            reset();
            return;
        }
        if (!ClientConfig.arrowTrail()) {
            // Con el rastro apagado tampoco se dibuja el de vanilla: el mixin lo cancela siempre.
            // "Desactivable" significa sin rastro, no con el anterior. (o_o)
            TRAILS.clear();
            return;
        }

        long now = level.getGameTime();
        for (Trail trail : TRAILS.values()) {
            trail.lastSeenTick = Long.MIN_VALUE;
        }
        int drawn = 0;
        for (Projectile projectile : level.getEntitiesOfClass(Projectile.class,
                player.getBoundingBox().inflate(REACH))) {
            if (drawn >= MAX_PROJECTILES) {
                break;
            }
            if (!wantsTrail(projectile)) {
                continue;
            }
            UUID id = projectile.getUUID();
            Vec3 position = projectile.position();
            Trail trail = TRAILS.get(id);
            if (trail == null) {
                // **El primer avistamiento solo anota.** Crear la estela aca pintaria una cinta en
                // todo proyectil clavado que ya estuviera en el mundo al entrar. (o_o)
                trail = new Trail();
                trail.lastPos = position;
                // La marca de vida arranca con el avistamiento: sin esto la poda de abajo se
                // lleva la estela recien creada en el mismo tick. (o_o)
                trail.lastMoveTick = now;
                TRAILS.put(id, trail);
                drawn++;
                continue;
            }
            trail.lastSeenTick = now;
            Vec3 previous = trail.lastPos;
            boolean moved = position.distanceToSqr(previous) > MIN_MOVE_SQR;
            trail.lastPos = position;
            if (moved) {
                int colour = colorOf(projectile);
                boolean sparkles = projectile instanceof AbstractArrow arrow
                        && com.cortes.combat.platform.ArrowTrailView.fromEnchantedWeapon(arrow);
                if (!trail.moving) {
                    // **La semilla: el punto de antes y el de ahora, y el largo de la estela.** La
                    // velocidad de este primer tramo es la que decide cuantos ticks vive: un tiro
                    // rapido deja cola larga, uno lento cola corta. (o_o)
                    trail.lifetime = TrailLength.ticksFor(previous.distanceTo(position));
                    trail.append(previous, now - 1L, colour, sparkles);
                }
                trail.moving = true;
                trail.lastMoveTick = now;
                trail.append(position, now, colour, sparkles);
                if (projectile instanceof AbstractArrow arrow) {
                    sparkle(level, arrow, position);
                }
                drawn++;
            } else if (trail.moving) {
                // Clavado: la historia se queda y el renderer la apaga por edad. Se conserva hasta
                // que la ultima muestra muere, que es lo que hace que la estela se deshaga sola.
                if (now - trail.lastMoveTick > trail.lifetime + 1L) {
                    TRAILS.remove(id);
                } else {
                    drawn++;
                }
            } else {
                // Nunca se movio: un proyectil que ya estaba clavado al entrar.
                TRAILS.remove(id);
            }
        }
        // Los proyectiles que se fueron de alcance no dejan cintas colgadas para siempre.
        TRAILS.values().removeIf(trail -> trail.lastSeenTick == Long.MIN_VALUE
                && now - trail.lastMoveTick > trail.lifetime + 1L);
    }

    /** Las estelas vivas, para el renderer. Se recorre en el mismo hilo del tick de cliente. */
    public static Collection<Trail> trails() {
        return TRAILS.values();
    }

    /**
     * Si este proyectil merece cinta.
     *
     * <p><b>Casi todos, y el playtest amplio la lista dos veces.</b> Primero entraban solo las
     * flechas; despues los lanzables (bolas de nieve, huevos, perlas, pociones); y el ultimo pedido
     * fue el fuego: <b>el proyectil de Mungus es un fireball y no dejaba rastro</b>, y lo mismo las
     * cargas de viento. Asi que ahora entra todo {@code Projectile} menos el anzuelo, que ya tiene
     * la cuerda. (o_o)</p>
     *
     * <p><b>Una bola de fuego lleva rastro de fuego, no blanco.</b> Ver {@link #colorOf}: un
     * {@link AbstractHurtingProjectile} pinta naranja de llama, y la carga de viento un celeste
     * palido, porque su humo es de aire y no de combustion. (^_^)</p>
     */
    private static boolean wantsTrail(Projectile projectile) {
        if (projectile instanceof FishingHook) {
            return false;
        }
        // **El Sigilo no deja estela: es la mitad de lo que no delata el tiro.** (o_o)
        return !(projectile instanceof AbstractArrow arrow
                && com.cortes.combat.ranged.WeaponCrossbow.isSilent(arrow));
    }

    /** Los hechos del color, leidos del proyectil; la tabla vive en {@code ArrowTrailRules}. */
    private static int colorOf(Projectile projectile) {
        // **El fuego primero, y por tipo de proyectil y no por dueno.** Una bola de fuego es
        // inconfundible: pintarla de carmesi por ser de un ghast la haria invisible sobre su propia
        // llama. (o_o)
        if (projectile instanceof AbstractHurtingProjectile) {
            return ArrowTrailRules.fire(isWindCharge(projectile));
        }
        boolean fromPlayer = projectile.getOwner() instanceof Player;
        boolean spectral = projectile instanceof SpectralArrow;
        int potion = ArrowTrailRules.NO_POTION;
        if (projectile instanceof AbstractArrow arrow) {
            potion = com.cortes.combat.platform.ArrowTrailView.potionColor(arrow);
        } else if (projectile instanceof ThrownPotion thrown) {
            potion = com.cortes.combat.platform.ArrowTrailView.potionColor(thrown);
        }
        return ArrowTrailRules.color(fromPlayer, spectral, potion);
    }

    /**
     * Si el proyectil es una carga de viento, <b>por nombre de registro</b>.
     *
     * <p>No se puede nombrar la clase: {@code WindCharge} no existe en 1.20.1 y esta clase se
     * compila en las dos patas. El nombre de registro si esta en las dos, y es el dato que importa:
     * el humo de una carga de viento es aire y no combustion. (o_o)</p>
     */
    private static boolean isWindCharge(Projectile projectile) {
        var key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(projectile.getType());
        return key != null && key.getPath().equals("wind_charge");
    }

    /**
     * Las chispas de la enchanting table, <b>solo si el arma que la tiro esta encantada</b>.
     *
     * <p>Una cada tres flechas vistas, y no una por tick: el pedido fue "sutiles", y una chispa por
     * tick sobre una flecha que vuela cuatro segundos serian ochenta chispas, que es una columna de
     * luz y no un detalle. (o_o)</p>
     */
    private static void sparkle(ClientLevel level, AbstractArrow arrow, Vec3 at) {
        if (!ClientConfig.arrowTrailEnchanted()) {
            return;
        }
        if (!com.cortes.combat.platform.ArrowTrailView.fromEnchantedWeapon(arrow)) {
            return;
        }
        if (sparkleCounter++ % SPARKLE_EVERY != 0) {
            return;
        }
        level.addParticle(ParticleTypes.ENCHANT,
                at.x + (level.random.nextDouble() - 0.5D) * 0.3D,
                at.y + (level.random.nextDouble() - 0.5D) * 0.3D,
                at.z + (level.random.nextDouble() - 0.5D) * 0.3D,
                0.0D, 0.0D, 0.0D);
    }

    /** Cambio de mundo: nada de otro mundo se arrastra. */
    public static void reset() {
        TRAILS.clear();
        sparkleCounter = 0;
    }
}
