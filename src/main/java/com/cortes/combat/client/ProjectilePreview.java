package com.cortes.combat.client;

import com.cortes.combat.attack.WeaponStats;
import com.cortes.combat.config.ClientConfig;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.enchant.CombatEnchantments;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.BowRework;
import com.cortes.combat.ranged.CrossbowRework;
import com.cortes.combat.ranged.BowRules;
import com.cortes.combat.ranged.BowTuning;
import com.cortes.combat.ranged.TrajectoryRules;
import com.cortes.combat.special.ArcabuzMuzzle;
import com.cortes.combat.special.ArcabuzShot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * La visualizacion de las armas a distancia, <b>una por arma</b>.
 *
 * <h2>Tres armas y tres respuestas, porque los tiros no se parecen</h2>
 *
 * <p><b>El arco</b> es una parabola que depende de la carga: linea completa, anillo de
 * incertidumbre en el impacto, y el color dice si hay un cuerpo en el camino. <b>La ballesta</b> no
 * tiene carga -- cuando esta cargada, el perno sale siempre igual -- asi que su linea es la del
 * tiro perfecto, y ademas solo se muestra cuando hay combate (el pedido: "que no se muestre cuando
 * no se esta en combate", la misma idea que la mira reactiva). <b>El arcabuz</b> no dibuja linea
 * porque no dispara un proyectil: barre un cono de hasta diez cuerpos, asi que lo que dibuja son
 * <b>cuadrados sobre los cuerpos que alcanza</b>, del tamano de cada cuerpo (ver
 * {@link TargetSquare}) y latiendo en color, y solo si hay alguno. Con
 * <b>Mungus</b> el disparo si es un proyectil (un Firestone enorme, con otra gravedad) y ahi vuelve
 * la linea, con la parabola de ese proyectil. (o_O)</p>
 *
 * <h2>La linea se rehace POR FRAME</h2>
 *
 * <p><b>La version cada dos ticks se veia a saltos</b> -- el dueno la describio como "va a 20 fps".
 * Ahora el tick solo resuelve el estado (fuente, colores, si hay blanco), y {@link #rebuild}
 * reconstruye la geometria con la direccion INTERPOLADA del frame, en buffers fijos. (o_O)</p>
 *
 * <h2>El fade, y por que el de salida congela</h2>
 *
 * <p>Entra en tres ticks y sale en cuatro. <b>El de salida no reconstruye</b>: la linea de un tiro
 * que ya salio no sigue a la camara, se apaga donde estaba. (⌒‿⌒)</p>
 */
public final class ProjectilePreview {

    /** Cada cuantos ticks se refresca el estado y se escanean las flechas ajenas. */
    public static final int UPDATE_TICKS = 2;

    /** Lo que mide la linea de OTRO jugador: solo direccion, no trayectoria. */
    private static final double OTHERS_LINE_BLOCKS = 6.0D;

    /** Cuanto vive el anillo fantasma de un tiro ajeno, en ticks. */
    private static final int GHOST_TICKS = 20;

    /** Hasta donde se buscan flechas ajenas, en bloques. */
    private static final double ARROW_SCAN_REACH = 64.0D;

    /** Radio del anillo fantasma de un tiro ajeno, en bloques. */
    public static final double GHOST_RADIUS = 0.35D;

    /**
     * Margen de la caja al preguntar si el perno DA en un cuerpo, en bloques.
     *
     * <p><b>Era 1,5 y mentia.</b> El color anaranjado -- "esto va a dar" -- se encendia con un perno
     * que pasaba a bloque y medio del cuerpo, y el playtest lo reporto con las palabras exactas:
     * "indica que puede darle a un objetivo aunque no le puedas dar realmente". Un bloque y medio
     * es mas ancho que un jugador; el visualizador estaba dibujando el radio de un ataque de area
     * que el perno no tiene.</p>
     *
     * <p>Ahora es el mismo margen que el arco ({@link #CROSSES_MARGIN}) con un poco de aire para la
     * posicion interpolada de un cuerpo que se mueve en el cliente: <b>si la linea pasa afuera de la
     * caja, el color dice que no</b>. La version vieja queda en el historial y no en el codigo.
     * (o_o)</p>
     */
    private static final double CROSSBOW_PATH_MARGIN = 0.15D;

    /** Margen de la caja al preguntar si la parabola CRUZA un cuerpo, en bloques. */
    private static final double CROSSES_MARGIN = 0.1D;

    /** Verde fluorescente: no hay blanco. Es el default; el dueno puede cambiarlo por config. */
    public static final int GREEN = 0x7DFF7D;

    /** Anaranjado intenso: hay un cuerpo vivo en el camino, o es un blanco del arcabuz. */
    public static final int ORANGE = 0xFF8A1E;

    /** Gris frio: el preview de otro jugador, y el fantasma de su tiro. */
    public static final int GREY = 0xC9CBD6;

    /** Los de {@code MungusShell}: velocidad de salida, arrastre de flecha y su gravedad propia. */
    private static final double MUNGUS_SPEED = 1.4365D;
    private static final double MUNGUS_DRAG = 0.99D;
    private static final double MUNGUS_GRAVITY = 0.004D;
    private static final double MUNGUS_TERMINAL = MUNGUS_GRAVITY / (1.0D - MUNGUS_DRAG);

    /** Paso del raycast de Mungus: vuela lento, asi que dos ticks por muestra no cambian nada. */
    private static final int MUNGUS_STEP = 2;

    /**
     * Una linea propia: <b>la de la main y la de la offhand son dos objetos</b>.
     *
     * <p>Antes habia UN juego de campos, asi que con una ballesta en cada mano el preview dibujaba
     * una y la otra no existia. El pedido fue ver las dos, y la forma honesta de tenerlas es que
     * cada mano sea su propia linea: su camino, su anillo, su color y su fade. La de la main entra
     * y sale sin arrastrar a la de la offhand, que es justo lo que hace un duelo de pistolas.
     * (o_o)</p>
     */
    private static final class Line {

        /** La geometria, aplanada como {@code x, y, z} por vertice y reutilizada por frame. */
        private final double[] path = new double[TrajectoryRules.MAX_POINTS * 3];

        /** El punto final del tiro: el impacto, o el ultimo punto simulado si no encontro nada. */
        private final double[] marker = new double[3];

        private int count;

        private double radius;

        private int color = GREEN;

        /** Cuanto de la linea se dibuja ahora (0..1): el fade de entrada y el de salida. */
        private float fade;

        /** Si sale de la offhand: el renderer la ancla del lado izquierdo. */
        private final boolean offhand;

        /** Si el perno pasaria cerca de un cuerpo: la segunda excepcion de la ballesta. */
        private boolean nearBody;

        /** El tick del ultimo escaneo de cuerpos de ESTA linea. */
        private long lastTargetTick = Long.MIN_VALUE;

        Line(boolean offhand) {
            this.offhand = offhand;
        }
    }

    /** La linea de la mano principal. */
    private static final Line MAIN = new Line(false);

    /** La linea de la otra mano: existe solo si ahi hay una ballesta cargada. (o_o) */
    private static final Line OFF = new Line(true);

    /** La simulacion cruda del frame, reutilizada: {@code MAX_TICKS + 1} filas de x, y, z. */
    private static final double[][] STEPS = new double[TrajectoryRules.MAX_TICKS + 1][3];

    /**
     * Los cuerpos que el arcabuz alcanza, como {@code x, y, z} del centro de su caja y el tamano
     * del marco.
     *
     * <p><b>El cuarto numero es la media diagonal del cuadrado</b>, y sale del ancho de la caja:
     * ver {@link TargetSquare}. Un marco fijo tapaba a un slime grande y no le sobraba a una arana,
     * que es el mismo error contado dos veces. (o_o)</p>
     */
    private static final List<double[]> TARGETS = new ArrayList<>();

    /** El color de la fuente que NO tiene linea propia: los marcos del arcabuz. */
    private static int ownColor = GREEN;

    private static float alphaBase;

    /** El fade de la fuente que <b>no</b> tiene linea propia; las lineas llevan el suyo. (o_o) */
    private static float ownFade;

    /** Ticks que dura el fade de entrada (150 ms) y el de salida (200 ms). */
    private static final float FADE_IN_TICKS = 3.0F;
    private static final float FADE_OUT_TICKS = 4.0F;

    /** El reloj del frame anterior, en ticks con su fraccion, para medir el delta del fade. */
    private static float lastFrameTime;

    private static boolean hasFrameTime;

    private static boolean ownVisible;

    /** Que arma a distancia esta dibujando ahora. Lo resuelve el tick. */
    private enum Source {
        NONE,
        BOW,
        CROSSBOW,
        MUNGUS,
        ARCABUZ
    }

    private static Source source = Source.NONE;


    /** Los numeros de un tiro, para que las tres fuentes pasen por la misma integracion. */
    private record Shot(double speed, float inaccuracy, double drag, double gravity,
                        double terminal, int step, double forward, double down) {
    }

    private static boolean aiming;

    /** El tick del ultimo refresco de los pernos, para no barrer el mundo por frame. (o_o) */
    private static long lastScanTick = Long.MIN_VALUE;

    /** Si hay un enemigo vivo a la redonda, leido una vez por refresco. */
    private static boolean nearEnemy;

    private static long lastTargetTick = Long.MIN_VALUE;

    private static int idleColor = GREEN;

    private static int targetColor = ORANGE;

    private static int othersColor = GREY;

    private static float othersAlpha;

    /** La linea de cada otro jugador: un tramo de seis dobles. */
    private static final List<double[]> OTHERS = new ArrayList<>();

    /** Los anillos fantasma que siguen vivos: {@code x, y, z, dieTick}. */
    private static final List<double[]> GHOSTS = new ArrayList<>();

    /** Ultima posicion vista de cada flecha, para distinguir "vuela" de "se clavo". */
    private static final Map<UUID, Vec3> ARROW_LAST = new HashMap<>();

    /** Flechas que alguna vez vimos volar: una clavada de hace una hora no es un tiro de ahora. */
    private static final Set<UUID> MOVING = new HashSet<>();

    /** Flechas que ya soltaron su fantasma, para no repetirlo cada escaneo. */
    private static final Set<UUID> GHOSTED = new HashSet<>();

    private static int cooldown;

    private ProjectilePreview() {
    }

    /** La puerta: una vez por tick de cliente, desde {@code ClientTasks}. */
    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            reset();
            return;
        }
        if (--cooldown > 0) {
            return;
        }
        cooldown = UPDATE_TICKS;

        OTHERS.clear();
        expireGhosts(level);
        if (!ClientConfig.projectilePreview()) {
            source = Source.NONE;
            aiming = false;
            ownVisible = false;
            return;
        }
        // **Los colores, una vez por refresco.** `HudColors#parse` es puro y barato, pero no hace
        // falta por frame: el texto de la config no cambia entre ticks. (o_o)
        idleColor = HudColors.parse(ClientConfig.PROJECTILE_PREVIEW_COLOR.get(), GREEN);
        targetColor = HudColors.parse(ClientConfig.PROJECTILE_PREVIEW_TARGET_COLOR.get(), ORANGE);
        othersColor = HudColors.parse(ClientConfig.PROJECTILE_PREVIEW_OTHERS_COLOR.get(), GREY);
        alphaBase = ClientConfig.projectilePreviewAlpha();
        othersAlpha = ClientConfig.projectilePreviewOthersAlpha();
        source = chooseSource(player);
        aiming = source != Source.NONE;
        // **Las dos excepciones del pedido, medidas una vez por refresco.** La ballesta se apaga
        // con el reloj de la mira; se vuelve a encender si hay UN vivo a la redonda o si el perno
        // pasaria cerca de uno. El barrido es un AABB de `crossbowNearBlocks`, y solo corre con la
        // ballesta cargada en la mano. (o_o)
        if (source == Source.CROSSBOW) {
            nearEnemy = ClientConfig.crossbowNearBlocks() > 0
                    && enemyWithin(player, ClientConfig.crossbowNearBlocks());
        } else {
            nearEnemy = false;
            // **Una fuente que no es la ballesta no deja el "pasa cerca" encendido.** Las dos
            // lineas guardan el suyo, asi que se apagan las dos. (o_o)
            MAIN.nearBody = false;
            OFF.nearBody = false;
        }
        if (ClientConfig.projectilePreviewOthers()) {
            others(player, level);
        }
        scanArrows(player, level);
    }

    /**
     * Que arma esta dibujando, y con que regla.
     *
     * <p><b>La ballesta exige combate; el arcabuz exige blancos.</b> Son dos respuestas al mismo
     * problema -- "no ensuciar la camara" -- y por eso son dos condiciones distintas: la ballesta se
     * apaga sola cuando el reloj de la mira se apaga (no hay blanco ni golpe reciente), y el
     * arcabuz no dibuja nada cuando no hay a quien pegarle. (o_O)</p>
     */
    private static Source chooseSource(LocalPlayer player) {
        if (isDrawing(player) && bowCanAim(player)) {
            return Source.BOW;
        }
        // **Las dos manos son fuente, y las dos a la vez.** La version anterior elegia UNA y
        // devolvia una bandera para saber de que lado venia; con una ballesta en cada mano el
        // pedido es ver las dos lineas, asi que la fuente es "la ballesta" y cada mano se resuelve
        // en {@link #rebuild}, que es donde se construye una linea por mano. (o_o)
        if (ClientConfig.crossbowPreview()
                && (chargedCrossbow(player.getMainHandItem())
                || chargedCrossbow(player.getOffhandItem()))) {
            return Source.CROSSBOW;
        }
        ItemStack main = player.getMainHandItem();
        if (ClientConfig.arcabuzPreview() && WeaponData.arcabuzState(main) != null
                && ArcabuzFuseState.chamberVisible()) {
            return mungusLevel(player, main) > 0 ? Source.MUNGUS : Source.ARCABUZ;
        }
        return Source.NONE;
    }

    /** Si el stack es una ballesta cargada: la misma pregunta para las dos manos. (o_o) */
    private static boolean chargedCrossbow(ItemStack stack) {
        return stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack);
    }

    /** El nivel de Mungus del arma, leido del registro del cliente. */
    private static int mungusLevel(LocalPlayer player, ItemStack stack) {
        return CombatEnchantments.level(player.level().registryAccess(), stack,
                CombatEnchantments.MUNGUS);
    }

    /** Si el jugador esta tensando un arco que puede disparar ahora. */
    private static boolean bowCanAim(LocalPlayer player) {
        if (!isDrawing(player)) {
            return false;
        }
        float power = BowRules.power(player.getTicksUsingItem(), BowRework.tuning());
        if (!TrajectoryRules.canFire(power)) {
            return false;
        }
        ItemStack bow = player.getUseItem();
        return player.getAbilities().instabuild || !player.getProjectile(bow).isEmpty();
    }

    /** Si el jugador esta tensando un arco AHORA. */
    private static boolean isDrawing(Player player) {
        return player.isUsingItem() && player.getUseItem().getItem() instanceof BowItem;
    }

    /**
     * Reconstruye lo que se dibuja con la direccion de ESTE frame. La llama el renderer.
     *
     * <p><b>Los dos relojes son distintos a proposito.</b> El tick resuelve que arma, de que color y
     * si hay blanco; esto, que corre por frame, resuelve la GEOMETRIA y el FADE. El fade no puede
     * vivir en el tick: veinte pasos por segundo se ven como escalones. (o_O)</p>
     *
     * @param partialTick la interpolacion del frame, para que la linea siga a la camara sin saltos
     */
    public static void rebuild(Minecraft minecraft, float partialTick) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null) {
            ownVisible = false;
            return;
        }

        float now = (float) level.getGameTime() + partialTick;
        float delta = hasFrameTime ? now - lastFrameTime : 0.0F;
        hasFrameTime = true;
        lastFrameTime = now;
        if (!(delta > 0.0F)) {
            delta = 0.0F;
        } else if (delta > 1.0F) {
            // Un frame que dura mas de un tick (pausa, cambio de mundo) no puede quemar el fade
            // entero: la linea desapareceria de golpe al volver. (o_o)
            delta = 1.0F;
        }

        MAIN.count = 0;
        OFF.count = 0;
        if (source != Source.ARCABUZ) {
            TARGETS.clear();
        }
        boolean mainLive = false;
        boolean offLive = false;
        boolean ownLive = false;
        switch (source) {
            case BOW -> {
                BowTuning tuning = BowRework.tuning();
                float power = BowRules.power(player.getTicksUsingItem(), tuning);
                if (TrajectoryRules.canFire(power)) {
                    buildShot(player, level, partialTick, new Shot(
                            TrajectoryRules.arrowSpeed(power, BowRules.speedScale(tuning)),
                            BowRules.inaccuracy(power, tuning),
                            TrajectoryRules.DRAG, TrajectoryRules.GRAVITY,
                            TrajectoryRules.TERMINAL_SPEED, 1, 0.0D, 0.1D), MAIN);
                }
                mainLive = MAIN.count >= 2;
            }
            case CROSSBOW -> {
                // **Los numeros son los del server, no los de vanilla.** La velocidad ES el
                // alcance, asi que dibujar la de vanilla con un perno que sale a 2.7 seria una
                // linea que miente sobre donde cae; y el modulo la mueve otra vez (Mira +30%,
                // Perno Pesado -20%). Por eso el preview pregunta la misma tabla. (o_o)
                com.cortes.combat.ranged.CrossbowTuning bolt = CrossbowRework.tuning();
                // **La misma puerta que la mira, mas las tres excepciones.** Sostener una ballesta
                // cargada ya no enciende el reloj de la mira (ver `CombatAim#combatAiming`), asi
                // que la linea se apaga sola fuera de combate. Se enciende igual con un vivo a la
                // redonda, con un perno que pasaria cerca de uno, o **agachado**: agacharse es
                // apuntar, y el pedido fue "agacharse deberia mostrar el visualizador". (o_o)
                boolean base = CrosshairPresence.shown() || nearEnemy || player.isShiftKeyDown();
                // **Con la puerta cerrada se simula una vez por tick, no por frame.** El barrido
                // de bloques es lo caro, y con una ballesta cargada en la mano el jugador camina
                // mucho rato sin combatir: solo se reconstruye para contestar "pasa cerca de
                // alguien". Cuando hay algo que dibujar vuelve a ser por frame, como el arco. (o_o)
                boolean scan = base || MAIN.nearBody || OFF.nearBody
                        || level.getGameTime() != lastScanTick;
                if (scan) {
                    lastScanTick = level.getGameTime();
                    // **Una linea por mano.** La de la main va primero, y la de la offhand existe
                    // solo si esa mano tiene una ballesta cargada. **Su modulo es el suyo**: la
                    // velocidad del perno la cobra el server por esa mano, y dibujar la de la main
                    // para las dos seria una linea que miente en la otra mitad de la pantalla.
                    // (^_^)
                    ItemStack main = player.getMainHandItem();
                    ItemStack off = player.getOffhandItem();
                    if (chargedCrossbow(main)) {
                        buildShot(player, level, partialTick, boltShot(main, bolt), MAIN);
                    }
                    if (chargedCrossbow(off)) {
                        buildShot(player, level, partialTick, boltShot(off, bolt), OFF);
                    }
                }
                boolean wanted = base || MAIN.nearBody || OFF.nearBody;
                if (!wanted) {
                    MAIN.count = 0;
                    OFF.count = 0;
                }
                mainLive = MAIN.count >= 2;
                offLive = OFF.count >= 2;
            }
            case MUNGUS -> {
                buildShot(player, level, partialTick, new Shot(
                        MUNGUS_SPEED, 0.0F, MUNGUS_DRAG, MUNGUS_GRAVITY,
                        MUNGUS_TERMINAL, MUNGUS_STEP, ArcabuzMuzzle.FORWARD, 0.3D), MAIN);
                mainLive = MAIN.count >= 2;
            }
            case ARCABUZ -> {
                if (level.getGameTime() != lastTargetTick) {
                    lastTargetTick = level.getGameTime();
                    scanArcabuzTargets(player);
                }
                ownLive = !TARGETS.isEmpty();
            }
            default -> {
            }
        }

        MAIN.fade = advance(MAIN.fade, mainLive, delta);
        OFF.fade = advance(OFF.fade, offLive, delta);
        ownFade = advance(ownFade, ownLive, delta);
        // **Cada linea se dibuja por su cuenta.** Con una ballesta en cada mano son dos, y una
        // puede estar entrando mientras la otra se apaga: el fade es de la linea, no del widget.
        // El arcabuz no tiene linea y sigue preguntando por el suyo. (o_o)
        ownVisible = (MAIN.count >= 2 && MAIN.fade > 0.0F)
                || (OFF.count >= 2 && OFF.fade > 0.0F)
                || (!TARGETS.isEmpty() && ownFade > 0.0F);
    }

    /**
     * Un paso del fade, con el reloj del frame.
     *
     * <p>El fade no puede vivir en el tick: veinte pasos por segundo se ven como escalones. Y es
     * por linea, porque dos ballestas no entran y salen a la vez. (o_o)</p>
     */
    private static float advance(float current, boolean live, float delta) {
        if (live) {
            return Math.min(1.0F, current + delta / FADE_IN_TICKS);
        }
        return current > 0.0F ? Math.max(0.0F, current - delta / FADE_OUT_TICKS) : 0.0F;
    }

    /**
     * Los numeros de un perno, <b>sacados del arma de esa mano</b>.
     *
     * <p>El kit de la offhand puede no ser el de la main (Mira +30% de velocidad, Perno Pesado
     * -20%), asi que la linea de cada lado se simula con su propio modulo. Usar uno para las dos
     * seria dibujar una de las dos trayectorias mal. (o_o)</p>
     */
    private static Shot boltShot(ItemStack weapon,
                                 com.cortes.combat.ranged.CrossbowTuning bolt) {
        com.cortes.combat.ranged.CrossbowModule kit = WeaponData.crossbowModule(weapon);
        return new Shot(
                com.cortes.combat.ranged.CrossbowRules.boltSpeed(bolt, kit),
                com.cortes.combat.ranged.CrossbowRules.inaccuracy(bolt, kit),
                TrajectoryRules.DRAG, TrajectoryRules.GRAVITY,
                TrajectoryRules.TERMINAL_SPEED, 1, 0.0D, 0.1D);
    }

    /**
     * La parabola, el primer bloque que la corta, el final y el color. Comun a las tres lineas.
     */
    private static void buildShot(LocalPlayer player, ClientLevel level, float partialTick,
                                  Shot shot, Line line) {
        Vec3 direction = player.getViewVector(partialTick);
        // **La deriva del tirador, como `Projectile#shootFromRotation`.** Si corre, el proyectil
        // sale con su velocidad sumada; la vertical solo cuenta si no esta en el piso. (o_o)
        Vec3 move = player.getDeltaMovement();
        double driftY = player.onGround() ? 0.0D : move.y;
        Vec3 start = player.getEyePosition(partialTick)
                .add(direction.scale(shot.forward()))
                .add(0.0D, -shot.down(), 0.0D);

        int maxBlocks = ClientConfig.projectilePreviewMaxBlocks();
        int ticks = TrajectoryRules.ticksFor(shot.speed(), maxBlocks, shot.terminal());
        double[][] path = TrajectoryRules.path(start.x, start.y, start.z,
                direction.x * shot.speed() + move.x,
                direction.y * shot.speed() + driftY,
                direction.z * shot.speed() + move.z,
                ticks, shot.drag(), shot.gravity(), STEPS);

        int step = Math.max(1, shot.step());
        int upto = 0;
        Vec3 impact = null;
        for (int t = step; t <= ticks; t += step) {
            Vec3 from = at(path, t - step);
            Vec3 to = at(path, t);
            if (from.distanceTo(start) >= maxBlocks) {
                upto = t - step;
                break;
            }
            HitResult hit = level.clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            upto = t;
            if (hit.getType() != HitResult.Type.MISS) {
                impact = hit.getLocation();
                break;
            }
        }

        Vec3 end = impact != null ? impact : at(path, upto);
        line.count = TrajectoryRules.resample(path, upto,
                ClientConfig.projectilePreviewDotSpacing(),
                end.x, end.y, end.z, line.path, TrajectoryRules.MAX_POINTS);
        line.marker[0] = end.x;
        line.marker[1] = end.y;
        line.marker[2] = end.z;
        line.radius = TrajectoryRules.spreadRadius(start.distanceTo(end), shot.inaccuracy());

        // El color del blanco se pregunta una vez por tick de juego, no por frame: el escaneo de
        // cuerpos sobre la trayectoria es lo unico caro de todo esto. (o_O)
        // **El escaneo es POR LINEA.** Dos pernos pueden pasar uno cerca de un cuerpo y el otro
        // no, y con un solo contador el segundo tick del frame se ahorraba el escaneo y heredaba
        // la respuesta del primero: el color de una mano decidiendo el de la otra. (o_o)
        long now = level.getGameTime();
        if (now != line.lastTargetTick) {
            line.lastTargetTick = now;
            // **Un margen por arma.** El arco pregunta "cruza un cuerpo"; la ballesta tambien
            // pregunta "pasa cerca", que es la segunda excepcion del pedido. El mismo resultado
            // decide el color: un tiro que roza cuenta. (o_o)
            double margin = source == Source.CROSSBOW ? CROSSBOW_PATH_MARGIN : CROSSES_MARGIN;
            boolean hits = crossesLiving(level, player, path, upto, margin);
            line.nearBody = source == Source.CROSSBOW && hits;
            line.color = hits ? targetColor : idleColor;
        }
    }

    /**
     * Los blancos del arcabuz: <b>los cuerpos del cono del disparo</b>, hasta diez.
     *
     * <p>Se llama una vez por tick de juego y no por frame: mover y ordenar la lista de cuerpos
     * cuesta, y un aro que se corre un tick no se nota. El tope es el del disparo, no el del
     * dibujo: dibujar un aro sobre un cuerpo que el disparo no va a tocar seria el preview
     * mintiendo, que es la unica cosa que este widget no puede hacer. (o_O)</p>
     */
    private static void scanArcabuzTargets(LocalPlayer player) {
        TARGETS.clear();
        ownColor = targetColor;
        // **El cono del DISPARO, no el del golpe.** `reach()` es el alcance de mele (tres bloques);
        // la escopeta barre 6,5 bloques con 32 grados (`WeaponTables.SHOT_REACH`). Con el cono
        // equivocado el preview pintaba menos blancos de los que el disparo alcanzaba, que es lo
        // que el playtest leyo como "no tiene el rango correcto". (o_o)
        ReachProfile reach = WeaponStats.of(player.getMainHandItem()).shotReach();
        if (reach == null) {
            return;
        }
        // **Sin linea de vista, porque el disparo tampoco la pide.** Ver `ConeTargeting#allInCone`:
        // con rayo, un cuerpo tapado por una pared se golpeaba y no se pintaba. (o_o)
        List<LivingEntity> found = ConeTargeting.allInCone(player, reach, false);
        found.sort(Comparator.comparingDouble(body -> body.distanceToSqr(player)));
        int cap = Math.min(found.size(), ArcabuzShot.MAX_TARGETS);
        for (int i = 0; i < cap; i++) {
            AABB box = found.get(i).getBoundingBox();
            Vec3 centre = box.getCenter();
            // **El marco sale del cuerpo, no de una constante.** El ancho de la caja es lo que el
            // jugador ve de frente: cuatro bloques de slime piden cuatro bloques de marco. (o_o)
            TARGETS.add(new double[]{centre.x, centre.y, centre.z,
                    TargetSquare.halfFor(box.getXsize())});
        }
    }

    /**
     * La linea de OTRO jugador: solo direccion.
     *
     * <p>Su potencia no se puede saber (la carga es privada), asi que calcular una trayectoria
     * seria inventar el numero mas importante del tiro. Un tramo gris desde su ojo dice lo unico
     * honesto: hacia donde apunta. (o_O)</p>
     */
    private static void others(LocalPlayer self, ClientLevel level) {
        for (Player other : level.players()) {
            if (other == self || other.isSpectator() || !isDrawing(other)) {
                continue;
            }
            Vec3 eye = other.getEyePosition();
            Vec3 end = eye.add(other.getViewVector(1.0F).scale(OTHERS_LINE_BLOCKS));
            OTHERS.add(new double[]{eye.x, eye.y, eye.z, end.x, end.y, end.z});
        }
    }

    /**
     * El fantasma de un tiro ajeno: cuando una flecha de otro jugador se clava, un anillo gris en
     * el punto real.
     *
     * <p>La senal es <b>el movimiento medido</b>, no {@code getDeltaMovement()}: en el cliente la
     * velocidad de una entidad que llega por red puede quedar colgada de un paquete viejo, y ese
     * es exactamente el bug que {@code ArrowWhizz} ya pago. Una flecha clavada no se mueve. (o_o)</p>
     */
    private static void scanArrows(LocalPlayer self, ClientLevel level) {
        AABB box = self.getBoundingBox().inflate(ARROW_SCAN_REACH);
        List<AbstractArrow> arrows = level.getEntitiesOfClass(AbstractArrow.class, box);
        Set<UUID> seen = new HashSet<>();
        for (AbstractArrow arrow : arrows) {
            seen.add(arrow.getUUID());
        }
        ARROW_LAST.keySet().retainAll(seen);
        MOVING.retainAll(seen);
        GHOSTED.retainAll(seen);

        long now = level.getGameTime();
        for (AbstractArrow arrow : arrows) {
            UUID id = arrow.getUUID();
            Vec3 position = arrow.position();
            Vec3 before = ARROW_LAST.put(id, position);
            if (before == null) {
                continue;
            }
            // **Primero tuvo que volar.** Sin esto, una flecha clavada desde hace una hora -- que
            // el cliente ve quieta desde el primer escaneo -- soltaria un fantasma cada vez que
            // alguien se le acerca. (o_o)
            if (position.distanceToSqr(before) > 0.01D) {
                MOVING.add(id);
                continue;
            }
            if (!MOVING.contains(id) || !GHOSTED.add(id)) {
                continue;
            }
            Entity owner = arrow.getOwner();
            if (!(owner instanceof Player) || owner == self) {
                continue;
            }
            GHOSTS.add(new double[]{position.x, position.y, position.z, now + GHOST_TICKS});
        }
    }

    private static void expireGhosts(ClientLevel level) {
        long now = level.getGameTime();
        GHOSTS.removeIf(ghost -> ghost[3] <= now);
    }

    /**
     * Si la trayectoria pasa por la caja de algun cuerpo vivo.
     *
     * <p>La pregunta es del <b>camino</b> y no de la mira: un proyectil que cae detras de un mob
     * igual lo roza, y el color tiene que decirlo. Se corta en {@code upto}, que es donde el mundo
     * corta el tiro: un cuerpo detras de la pared no cuenta. (⌒‿⌒)</p>
     */
    private static boolean crossesLiving(ClientLevel level, Player self, double[][] path, int upto,
                                         double margin) {
        if (upto < 1) {
            return false;
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i <= upto; i++) {
            minX = Math.min(minX, path[i][0]);
            minY = Math.min(minY, path[i][1]);
            minZ = Math.min(minZ, path[i][2]);
            maxX = Math.max(maxX, path[i][0]);
            maxY = Math.max(maxY, path[i][1]);
            maxZ = Math.max(maxZ, path[i][2]);
        }
        AABB span = new AABB(minX - 1.0D, minY - 1.0D, minZ - 1.0D,
                maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D);
        for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, span)) {
            if (body == self || body.isSpectator() || !body.isAlive()) {
                continue;
            }
            AABB hitBox = body.getBoundingBox().inflate(margin);
            for (int t = 1; t <= upto; t++) {
                if (hitBox.clip(at(path, t - 1), at(path, t)).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Un cuerpo vivo a la redonda: la primera excepcion del preview de la ballesta.
     *
     * <p><b>Alcanza con que haya uno.</b> No importa el angulo ni la linea de vista: la regla del
     * dueno es de cercania ("si el jugador esta a 5 bloques de un enemigo"), no de punteria. La
     * linea sigue diciendo hacia donde va el tiro; esto solo decide si se dibuja. (o_o)</p>
     */
    private static boolean enemyWithin(LocalPlayer player, int blocks) {
        for (LivingEntity body : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(blocks))) {
            if (body == player || body.isSpectator() || !body.isAlive() || body.isRemoved()) {
                continue;
            }
            return true;
        }
        return false;
    }

    private static Vec3 at(double[][] path, int index) {
        return new Vec3(path[index][0], path[index][1], path[index][2]);
    }

    // ---- lo que lee el renderer ------------------------------------------------

    /**
     * Una linea propia, ya resuelta para el frame que se esta dibujando.
     *
     * <p><b>Es una vista, no una copia.</b> El camino es el buffer reutilizado de la linea: el
     * renderer lo lee en el mismo frame y nunca lo guarda, que es lo mismo que hacia con
     * {@code ownPath()} cuando habia una sola. (o_o)</p>
     *
     * @param offhand si sale de la otra mano, para que el renderer la ancle del lado izquierdo
     */
    public record Own(double[] path, int count, int color, float fade, float alpha,
                      double radius, double[] marker, boolean offhand) {
    }

    /** Las lineas del frame: una o dos, y se reusa la lista. */
    private static final List<Own> LINES = new ArrayList<>();

    /**
     * Las lineas propias de este frame: <b>una por mano con ballesta cargada</b>.
     *
     * <p>Con una en cada mano son dos, y eso es el pedido: dos pistolas, dos lineas. La de la main
     * va primero; el orden solo decide quien se dibuja antes, porque las dos son la misma
     * geometria con su color y su fade. (^_^)</p>
     */
    public static List<Own> own() {
        LINES.clear();
        if (MAIN.count >= 2 && MAIN.fade > 0.0F) {
            LINES.add(view(MAIN));
        }
        if (OFF.count >= 2 && OFF.fade > 0.0F) {
            LINES.add(view(OFF));
        }
        return LINES;
    }

    private static Own view(Line line) {
        return new Own(line.path, line.count, line.color, line.fade,
                alphaBase * line.fade, line.radius, line.marker, line.offhand);
    }

    public static boolean ownVisible() {
        return ownVisible;
    }

    /** El color de la fuente sin linea propia: los marcos del arcabuz. */
    public static int ownColor() {
        return ownColor;
    }

    /** Solo el fade, para que los marcos del arcabuz tengan su propio alpha base. */
    public static float ownFade() {
        return ownFade;
    }

    /** Los centros de los cuerpos que el arcabuz alcanza, con el tamano de su marco. Vacio en las otras fuentes. */
    public static List<double[]> targets() {
        return TARGETS;
    }

    public static int othersColor() {
        return othersColor;
    }

    public static float othersAlpha() {
        return othersAlpha;
    }

    public static List<double[]> others() {
        return OTHERS;
    }

    public static List<double[]> ghosts() {
        return GHOSTS;
    }

    /** Deja una linea como recien creada, sin tocar su lado. (o_o) */
    private static void clear(Line line) {
        line.count = 0;
        line.fade = 0.0F;
        line.nearBody = false;
        line.lastTargetTick = Long.MIN_VALUE;
        line.color = GREEN;
        line.radius = 0.0D;
    }

    /** Cambio de mundo o de jugador: ni el contador ni las flechas se arrastran. */
    public static void reset() {
        cooldown = 0;
        source = Source.NONE;
        aiming = false;
        ownVisible = false;
        ownColor = GREEN;
        ownFade = 0.0F;
        // **Las dos lineas se vacian**, no solo la de la main: un mundo nuevo no arrastra el
        // perno de la offhand del anterior. (o_o)
        clear(MAIN);
        clear(OFF);
        hasFrameTime = false;
        nearEnemy = false;
        lastTargetTick = Long.MIN_VALUE;
        lastScanTick = Long.MIN_VALUE;
        TARGETS.clear();
        OTHERS.clear();
        GHOSTS.clear();
        ARROW_LAST.clear();
        MOVING.clear();
        GHOSTED.clear();
    }
}
