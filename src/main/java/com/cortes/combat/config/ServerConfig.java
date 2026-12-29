package com.cortes.combat.config;

import com.cortes.combat.attack.WarhammerTuning;
import com.cortes.combat.ranged.BowTuning;
import com.cortes.combat.warden.WardenTuning;
import com.cortes.combat.config.ModGameRules;
import com.cortes.combat.survival.SurvivalTuning;

import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The server's balance numbers for food and healing.
 *
 * <p>Server config and not client config, because these decide how much damage a player survives
 * -- a value that could differ between two sides of the same world is a bug, and NeoForge syncs
 * {@link ModConfig.Type#SERVER} to every client that joins. {@code ARCHITECTURE.md} section 12
 * already ruled that {@code ModConfigSpec} keeps the static balance numbers ({@code healInterval},
 * {@code foodRegenInterval}); this is that decision, made.</p>
 *
 * <h2>Why every reader asks {@link ModConfigSpec#isLoaded()} first</h2>
 *
 * <p>Because {@code ModConfigSpec.ConfigValue#get()} does not fall back to the default -- it
 * throws {@code IllegalStateException: Cannot get config value before config is loaded}. A server
 * config is attached to a world, so there is a real window at startup where nothing has loaded it,
 * and the drink-duration reader in particular is reachable from item code rather than from a tick.
 * The check costs one field read and removes a crash that would be reported as a bug in the mod
 * rather than as a config being read too early.</p>
 */
public final class ServerConfig {

    /**
     * Ticks to drink. Vanilla drinks for thirty-two; {@code DESIGN.md} section 5 sets liquids at
     * twenty so a potion or a stew is a decision a player can make mid-fight.
     *
     * <p>Its own constant rather than a fifth field of {@link SurvivalTuning}: it is item timing,
     * not one of the two clocks, and {@code SurvivalRules} never reads it.</p>
     */
    private static final int DEFAULT_DRINK_TICKS = 20;

    /** Duracion de beber pociones: 10 t (0,5 s), la ventaja nueva. (o_o) */
    private static final int DEFAULT_POTION_DRINK_TICKS = 10;

    /** La miel tarda 60 t (3 s) a proposito: espesa y da mucha comida. (o_o) */
    private static final int DEFAULT_HONEY_DRINK_TICKS = 60;

    /** La leche tarda 40 t (2 s): limpiar todos los efectos tiene precio. (o_o) */
    private static final int DEFAULT_MILK_DRINK_TICKS = 40;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec SPEC;

    /** Ticks between one point of natural healing. Vanilla's is eighty. */
    public static final ModConfigSpec.IntValue HEAL_INTERVAL;

    /** Food spent per point healed. This is what makes healing a resource and not a timer. */
    public static final ModConfigSpec.IntValue HEAL_FOOD_COST;

    /** The food floor: below this, healing does not start. Vanilla's is eighteen. */
    public static final ModConfigSpec.IntValue MIN_FOOD_TO_HEAL;

    /**
     * Ticks per turn of the food clock, which both returns a food point and paces starvation.
     *
     * <p>{@code DESIGN.md} calls this the most important number in the project: fast enough and
     * food is decoration, slow enough and fighting is a dead end. It is here so that finding out
     * which one it is costs editing a file, not shipping a build.</p>
     */
    public static final ModConfigSpec.IntValue FOOD_REGEN_INTERVAL;

    /** Ticks per turn of the fast food clock while digesting. (o_o) */
    public static final ModConfigSpec.IntValue DIGESTION_INTERVAL;

    /** Ticks of satiety per nutrition point of a meal. (o_o) */
    public static final ModConfigSpec.IntValue SATIETY_TICKS_PER_NUTRITION;

    /** Ticks to drink any liquid. */
    public static final ModConfigSpec.IntValue DRINK_TICKS;

    /** Ticks to drink a potion (0,5 s): the new advantage. (o_o) */
    public static final ModConfigSpec.IntValue POTION_DRINK_TICKS;

    /** Ticks to drink honey (3 s): slow on purpose. (o_o) */
    public static final ModConfigSpec.IntValue HONEY_DRINK_TICKS;

    /** Ticks to drink milk (2 s): clearing every effect has a price. (o_o) */
    public static final ModConfigSpec.IntValue MILK_DRINK_TICKS;

    /** Master toggle for the survival rework (food, healing, exhaustion). */
    public static final ModConfigSpec.BooleanValue SURVIVAL_REWORK;

    /** Master toggle for the mod's particles (spawned server-side). */
    public static final ModConfigSpec.BooleanValue PARTICLES;

    /** Master toggle for the whole combat rework. Off reverts to vanilla combat. */
    public static final ModConfigSpec.BooleanValue COMBAT_REWORK;

    /**
     * Tope de dano de un golpe del martillo, en puntos de dano.
     *
     * <p><b>Cero es "sin tope", y no "el golpe no hace dano".</b> El default es cero, o sea
     * exactamente el comportamiento de antes de que esto fuera configurable: el martillo de
     * este mod nunca tuvo tope.</p>
     *
     * <p>El tope se aplica al dano crudo del golpe, <b>antes</b> de la armadura: un golpe topado
     * que ademas come armadura queda por debajo del tope, y no al reves. Es el orden que hace el
     * dano real, no una convencion.</p>
     */
    public static final ModConfigSpec.DoubleValue WARHAMMER_DAMAGE_CAP;

    /**
     * Porcentaje de la armadura del rival que el golpe cargado del martillo ignora.
     *
     * <p><b>100 es el default, y es el comportamiento de antes.</b> El golpe cargado del martillo
     * atraviesa la armadura entera; 50 deja que la mitad de los puntos de armadura cuenten, y 0
     * lo convierte en un golpe normal contra la armadura.</p>
     *
     * <p>En porcentaje y no en fraccion porque el archivo se lee con el editor de texto: "50" es
     * medio, y "0.5" es una pregunta. La fraccion vive adentro, en
     * {@link WarhammerTuning}.</p>
     */
    public static final ModConfigSpec.DoubleValue WARHAMMER_ARMOUR_PENETRATION;

    /**
     * El interruptor del arco, y sus cuatro numeros.
     *
     * <p><b>Un interruptor propio y no "combatRework".</b> El arco es de vanilla: quien apago el
     * rework de combate puede querer probar el arco rapido sin encender el resto, y quien lo
     * prendio puede querer su arco de siempre. Los dos casos existen y son una linea de TOML.</p>
     */
    public static final ModConfigSpec.BooleanValue BOW_REWORK;

    /** Ticks hasta la potencia plena. Vanilla 20; el diseno propone 12. */
    public static final ModConfigSpec.IntValue BOW_DRAW_TICKS;

    /** Velocidad de la flecha, porcentaje de la de vanilla (162.5 = x1.625). */
    public static final ModConfigSpec.DoubleValue BOW_ARROW_SPEED;

    /** Dano de la flecha a tension plena, porcentaje del de vanilla (70 = x0.70). */
    public static final ModConfigSpec.DoubleValue BOW_ARROW_DAMAGE;

    /** Freno al tensar, porcentaje de la velocidad del jugador (45 = x0.45; vanilla 20). */
    public static final ModConfigSpec.DoubleValue BOW_MOVE_FACTOR;

    /** El interruptor de la ballesta, y sus cuatro numeros. Ver {@code CrossbowTuning}. (o_o) */
    public static final ModConfigSpec.BooleanValue CROSSBOW_REWORK;

    /** Ticks de carga hasta el disparo. Vanilla 25; el diseno pide 15. */
    public static final ModConfigSpec.IntValue CROSSBOW_CHARGE_TICKS;

    /** Velocidad del perno en bloques por tick. Vanilla 3.15; el diseno pide 2.7. */
    public static final ModConfigSpec.DoubleValue CROSSBOW_BOLT_SPEED;

    /** Dano del perno a quemarropa. Vanilla 6.3; el diseno pide el 140% de la flecha del arco. */
    public static final ModConfigSpec.DoubleValue CROSSBOW_BOLT_DAMAGE;

    /** Freno mientras se carga, porcentaje (100 = sin freno; vanilla 20). */
    public static final ModConfigSpec.DoubleValue CROSSBOW_MOVE_FACTOR;

    /**
     * Dano por pulso del haz sonico de los guanteletes del Guardian.
     *
     * <p><b>El haz pega veinte veces (cada cinco ticks, cinco segundos), asi que este numero es un
     * veinteavo del total.</b> Cinco por pulso son cien de dano por habilidad de punta a punta, y
     * ese es el sentido de "muchisimo dano continuo": con la armadura ignorada, lo que este
     * adelante del pecho se muere. Cero apaga el dano sin apagar la habilidad, para probar la pose
     * sin matar a nadie. (o_o)</p>
     */
    public static final ModConfigSpec.DoubleValue WARDEN_SONIC_DAMAGE;

    /** Alcance del haz sonico en bloques; el diseno pide bastante. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_SONIC_RANGE;

    /** El interruptor del rework del Warden. Apagado deja el Warden de vanilla entero. (o_o) */
    public static final ModConfigSpec.BooleanValue WARDEN_REWORK;
    /** Vida del Warden reworkeado (vanilla 500; el diseno pide ~300). (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_HEALTH;
    /** Radio de escucha: hasta donde le llega el ruido. Subirlo hace que el aggro "se sienta". (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_HEARING;
    /** Aggro por el rumor de una criatura infestada moviendose. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_PER_RUMOR;
    /** Aggro por un golpe (del jugador o de una criatura) cerca. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_PER_HIT;
    /** Aggro por romper un sensor de sculk. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_PER_SENSOR;
    /** Lo que baja el aggro por paso de silencio. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_DECAY;
    /** Distancia del punto de interes con aggro cero (lejos). (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_POI_FAR;
    /** Distancia del punto de interes con aggro maximo (cerca). (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_POI_NEAR;
    /** Fatiga por golpe recibido. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_FATIGUE_PER_HIT;
    /** Umbral de fatiga con la vida llena (alto: cuesta agotarlo). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_FATIGUE_THRESHOLD_FULL;
    /** Umbral de fatiga casi muerto (bajo: se agota facil). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_FATIGUE_THRESHOLD_EMPTY;
    /** Ticks que queda expuesto al agotarse. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_EXPOSED_TICKS;
    /** Ticks minimos entre invocaciones de infestados. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_SUMMON_MIN;
    /** Ticks maximos entre invocaciones de infestados. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_SUMMON_MAX;
    /** Ticks minimos entre siembras de sensores. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_SENSOR_MIN;
    /** Ticks maximos entre siembras de sensores. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_SENSOR_MAX;
    /** Distancia a partir de la cual un ataque "de lejos" es el que conviene. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_FAR_RANGE;
    /** Ticks de descanso entre ataques con la vida llena. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_ATTACK_COOLDOWN_FULL;
    /** Ticks de descanso entre ataques casi muerto: la escalada que se siente. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_ATTACK_COOLDOWN_LOW;
    /** Dano de cada zarcillo de sculk: la pared baja que se salta. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_TENDRIL_DAMAGE;
    /** Dano del garrazo del salto de la garra. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_CLAW_LEAP_DAMAGE;
    /** Dano del pisotón sismico, antes de la caida por distancia. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_STOMP_DAMAGE;
    /** Dano de la embestida. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_CHARGE_DAMAGE;
    /** Dano del haz del control mental: bajo, la hipnosis cobra en segundos. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_LANCE_DAMAGE;
    /** Dano del impacto del gob: UN golpe por explosion, mas alto que el del zarcillo. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_VOMIT_DAMAGE;
    public static final ModConfigSpec.DoubleValue WARDEN_PROJECTILE_RESISTANCE;
    /** Piso global de distancia para cualquier ataque: mas cerca que esto no se tira nada. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_ENGAGE_MIN;
    /** Techo global: mas lejos que esto el Warden se acerca en vez de atacar al aire. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_ENGAGE_MAX;
    /** Si el Warden va corrompiendo el suelo natural por donde camina. (o_o) */
    public static final ModConfigSpec.BooleanValue WARDEN_INFECT_TRAIL;
    /** Si el Warden convierte los mobs hostiles que se le acercan en infestados. (o_o) */
    public static final ModConfigSpec.BooleanValue WARDEN_INFECT_MOBS;
    /** Radio en bloques de la conversion de mobs. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_INFECT_MOBS_RADIUS;
    /** Cada cuantos ticks intenta convertir un mob. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_INFECT_MOBS_INTERVAL;
    /** Rango de sosten del aggro: mientras el tipo detectado este a esta distancia, no se calma. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_AGGRO_RANGE;
    /** Gracia en ticks antes de que el aggro empiece a sangrar (600 = 30 s). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_CALM_TICKS;
    /** Tope duro de evasion continua antes de apagar el aggro de jugador (2400 = 2 min). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_EVADE_TICKS;
    /** Aggro que suma un jugador por moverse cerca, por muestreo. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_AGGRO_PER_NOISE;
    /** Ticks que dura el control mental del haz sonico (100 = 5 s). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_MIND_TICKS;
    /** Amplificador de lentitud del Warden mientras controla (3 = lentitud IV). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_MIND_SLOWNESS;
    /** Ticks sin un jugador vivo en rango antes de que la pelea vuelva a escondite (200 = 10 s). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_BOSS_CLEAR_TICKS;
    /** Enfriamiento de la excavacion (360 = 18 s). (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_DIG_COOLDOWN_TICKS;
    /** Radio de aparicion de la excavacion, en bloques. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_DIG_RADIUS;
    /** Techo duro de la excavacion: mas lejos que esto no se entierra. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_DIG_MAX;
    /** Distancia a la que arranca la excavacion para perseguir al que se aleja. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_CHASE_DIG_MIN;
    /** Enfriamiento de la persecucion, en ticks. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_CHASE_DIG_COOLDOWN;
    /** Radio del escaneo del target compartido, en bloques. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_TARGET_RADIUS;
    /** Distancia maxima a la que un target sigue siendo valido. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_TARGET_RANGE;
    /** Ticks entre escaneos de la tabla de amenaza. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_SCAN_INTERVAL;
    /** Amenaza que se pierde por escaneo cuando la gracia se agoto. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_THREAT_DECAY;
    /** Ticks sin verse antes de podar una entrada sin amenaza. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_THREAT_EXPIRY;
    /** Duracion minima del lock de target, en ticks. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_LOCK_MIN;
    /** Duracion maxima del lock de target, en ticks. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_LOCK_MAX;
    /** Margen que un retador tiene que sacarle al actual, en fraccion. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_SWITCH_MARGIN;
    /** Piso que un retador tiene que sacarle al actual, en puntos. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_SWITCH_FLOOR;
    /** Temblor del puntaje, en puntos. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_JITTER_POINTS;
    /** La barra de jefe aparece a esta distancia. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_BAR_SHOW;
    /** Y se va a esta distancia. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_BAR_HIDE;
    /** Amenaza por punto de dano. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_DAMAGE_THREAT;
    /** Plus de amenaza por golpe de mascota. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_PET_HIT_THREAT;
    /** Fraccion del dano de la mascota que va al dueno. (o_o) */
    public static final ModConfigSpec.DoubleValue BOSS_PET_OWNER_SHARE;
    /** Amenaza por jugador ruidoso y por escaneo. (o_o) */
    public static final ModConfigSpec.IntValue BOSS_NOISE_THREAT;
    /** Porcentaje de la absorcion de armadura y resistencia que ignoran las habilidades. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_ABILITY_PENETRATION;
    /** Porcentaje que ignora el golpe basico de 14. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_MELEE_PENETRATION;
    /** Dano del golpe basico que reemplaza al melee de vanilla. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_MELEE_DAMAGE;
    /** Ticks entre golpes basicos. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_MELEE_COOLDOWN;
    /** Radio en que los mobs no infestados huyen del Warden (0 apaga la huida). (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_FLEE_RADIUS;
    /** Cada cuantos ticks se les vuelve a ordenar huir. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_FLEE_INTERVAL;
    /** Dano del grito de la horda para los que estan muy cerca. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_HORDE_DAMAGE;
    /** Ticks que el Warden queda agotado despues del grito: sin atacar y expuesto. (o_o) */
    public static final ModConfigSpec.IntValue WARDEN_HORDE_EXHAUST_TICKS;

    /** Velocidad del Warden reworkeado: la contra de todo su kit. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_SPEED;

    /** Velocidad con la pelea de jefe abierta (fase 2). (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_BOSS_SPEED;

    /** Radio en que la presencia del jugador sostiene el aggro; fuera, el medidor sangra. (o_o) */
    public static final ModConfigSpec.DoubleValue WARDEN_AGGRO_PRESS;

    /**
     * Las trazas de gameplay (`[guardia]`, `[curar]`, `[pala]`, `[carga]`, `[frenzy]`).
     *
     * <p><b>Apagadas por defecto, y la auditoria de rendimiento es la razon.</b> Eran
     * instrumentacion de playtest encendida siempre: una linea de log por golpe bloqueado, por
     * curacion y por orbe -- trabajo de I/O en el hilo del server en el camino del combate, y un
     * `latest.log` de megabytes por sesion de pelea. Una traza sin interruptor no es diagnostico,
     * es deuda. Se prenden para depurar y se apagan para jugar.</p>
     */
    public static final ModConfigSpec.BooleanValue DEBUG;

    static {
        HEAL_INTERVAL = BUILDER
                .comment("Ticks between one point of natural healing. Vanilla uses 80 (4 seconds);",
                        "this mod uses 10 (0,5 s, 2 hp/s): damage still piles up faster than this,",
                        "but not fast enough to feel like a sentence.")
                .defineInRange("healInterval", 10, 1, 400);

        HEAL_FOOD_COST = BUILDER
                .comment("Food points spent for every point of health healed. This is the price",
                        "that closes the cycle: healing spends food and food returns on its own.",
                        "Cannot be zero, or healing stops costing anything and food becomes decor.")
                .defineInRange("healFoodCost", 1, 1, 20);

        MIN_FOOD_TO_HEAL = BUILDER
                .comment("The food floor. At or above this many food points natural healing runs;",
                        "below it, nothing heals. Vanilla requires 18; this mod proposes 6.")
                .defineInRange("minFoodToHeal", 6, 0, 20);

        FOOD_REGEN_INTERVAL = BUILDER
                .comment("Ticks for the SLOW food clock to return one food point (and the pace of",
                        "starvation). Vanilla has no food regeneration at all and starves every",
                        "80 ticks. This mod uses 40 (2 seconds): twice as fast as v1, after the",
                        "2026-12-18 playtest halved natural food regeneration. The most important",
                        "number to tune in the mod: fast makes food decoration, slow makes fighting",
                        "a dead end.")
                .defineInRange("foodRegenInterval", 40, 1, 1200);

        DIGESTION_INTERVAL = BUILDER
                .comment("Ticks for the FAST food clock while a meal is digesting (satiety > 0).",
                        "Every fast pulse pays 1 point, plus 1 more while saturation remains.",
                        "10 ticks = one point every 0,5 s.")
                .defineInRange("digestionInterval", 10, 1, 400);

        SATIETY_TICKS_PER_NUTRITION = BUILDER
                .comment("Ticks of digestion (satiety) per nutrition point of a meal. 20 is one",
                        "second per point: a 4-point apple digests for 4 s, rabbit stew for 10 s.")
                .defineInRange("satietyTicksPerNutrition", 20, 1, 400);

        DRINK_TICKS = BUILDER
                .comment("Ticks to drink a liquid that is not a potion, honey or milk (ominous",
                        "bottle and modded liquids). Vanilla drinks for 32 ticks; this mod uses 20.")
                .defineInRange("drinkTicks", DEFAULT_DRINK_TICKS, 1, 64);

        POTION_DRINK_TICKS = BUILDER
                .comment("Ticks to drink a potion: 10 (0,5 s). Potions stack to 8 and are never",
                        "interrupted by damage; the 10 ticks and the bottle are the price.")
                .defineInRange("potionDrinkTicks", 10, 1, 64);

        HONEY_DRINK_TICKS = BUILDER
                .comment("Ticks to drink honey: 60 (3 s) on purpose. Thick, gives good food and",
                        "clears poison; the time is what balances it.")
                .defineInRange("honeyDrinkTicks", 60, 1, 200);

        MILK_DRINK_TICKS = BUILDER
                .comment("Ticks to drink milk: 40 (2 s). Clearing every effect has a price.")
                .defineInRange("milkDrinkTicks", 40, 1, 200);

        SURVIVAL_REWORK = BUILDER
                .comment("Master toggle for the survival rework: exhaustion removed, food regenerates,",
                        "healing spends food. Off reverts to vanilla hunger and exhaustion.",
                        "",
                        "NOTE: this key is the ONLY switch (the old gamerule",
                        "      doCortesReworkFood was removed: it was saved in the world and the",
                        "      1.21.1 client never saw it). false = vanilla hunger, 1:1.",
                        "FILE: config/cortescombat-server.toml  (NOT the client one, NOT a 'common' one).",
                        "KEY:  survivalRework = false",
                        "NOTE: edit this file ONLY while the game is CLOSED. NeoForge rewrites the",
                        "      file on exit with the values it has in memory, so an edit made while",
                        "      the game is running is silently lost. Restart the game after changing.",
                        "DEFAULT: true (rework on).")
                .define("survivalRework", true);

        PARTICLES = BUILDER
                .comment("Master toggle for the mod's particles: hit indicators, blood drops, the flies",
                        "around the mob cloud and the slash trails. Sound and the rest of the feedback",
                        "are unaffected.")
                .define("particles", true);

        COMBAT_REWORK = BUILDER
                .comment("Master toggle for the whole combat rework: cone reach, charge, guard,",
                        "specials, hard cooldown. Off reverts to vanilla combat entirely. The FX",
                        "toggles (particles, damage flash, viewmodel, camera shake) stay independent.",
                        "",
                        "NOTE: also controlled per-world by the gamerule 'doCortesReworkCombat'",
                        "      (/gamerule doCortesReworkCombat false). The gamerule wins when a",
                        "      world is loaded; this key is the default and the fallback.")
                .define("combatRework", true);

        WARHAMMER_DAMAGE_CAP = BUILDER
                .comment("Maximum damage of one warhammer hit, in points of damage.",
                        "0 means no cap, which is the default: the warhammer was never capped.",
                        "The cap applies to the raw damage of the hit, before armour, so a capped",
                        "hit is reduced further by whatever armour it does not ignore.")
                .defineInRange("warhammerDamageCap", 0.0D, 0.0D, 1000.0D);

        WARHAMMER_ARMOUR_PENETRATION = BUILDER
                .comment("Percentage of the target's armour that the warhammer's fully charged",
                        "hit ignores. 100 is the default and means the armour does not take part",
                        "at all; 50 means half of the armour still counts; 0 makes the charged",
                        "hit an ordinary hit against the armour.",
                        "Only the fully charged hit is affected: a tap never ignored armour.")
                .defineInRange("warhammerArmourPenetration", 100.0D, 0.0D, 100.0D);

        BOW_REWORK = BUILDER
                .comment("Bow rework: a shorter draw, a faster arrow, less damage and less",
                        "slowdown while drawing, and the draw breaks when a combat hit lands.",
                        "Off leaves the bow exactly as vanilla. Independent from combatRework on",
                        "purpose: the bow is a vanilla item.",
                        "FILE: config/cortescombat-server.toml  (the client reads this same file",
                        "      too; there is no per-weapon sync yet).")
                .define("bowRework", true);

        BOW_DRAW_TICKS = BUILDER
                .comment("Ticks of draw until full power. Vanilla 20; the design shipped 12 and",
                        "the playtest asked for a 30% longer draw: 16.",
                        "It is the window of the power curve, not a cap: holding longer does",
                        "nothing, and the bow's texture fills at the same time.")
                .defineInRange("bowDrawTicks", 16, 3, 40);

        BOW_ARROW_SPEED = BUILDER
                .comment("Arrow speed at full draw, as a percentage of vanilla (162.5 = x1.625).",
                        "Faster means flatter: less drop and less time in the air.")
                .defineInRange("bowArrowSpeed", 162.5D, 50.0D, 250.0D);

        BOW_ARROW_DAMAGE = BUILDER
                .comment("Arrow damage at full draw, as a percentage of vanilla (80 = x0.80).",
                        "This is the FINAL damage: the code divides out the speed factor, so",
                        "80 here is 80 even with the arrow flying at 125%.",
                        "It shipped at 70 and the playtest asked for a little more: 80 keeps",
                        "the bow below a sword's swing and above a tap.")
                .defineInRange("bowArrowDamage", 124.8D, 10.0D, 200.0D);

        BOW_MOVE_FACTOR = BUILDER
                .comment("Movement while drawing, as a percentage of the player's speed",
                        "(45 = x0.45). Vanilla is 20; less slowdown is the bow's mobility.",
                        "The client applies it, exactly like vanilla does.")
                .defineInRange("bowMoveFactor", 45.0D, 5.0D, 100.0D);

        CROSSBOW_REWORK = BUILDER
                .comment("Crossbow rework: a short charge with no movement penalty, a heavy slow",
                        "bolt, no enchantments at all, and one module installed in a smithing",
                        "table. Off leaves the crossbow exactly as vanilla -- and takes the",
                        "modules with it, because they are the other half of the same trade.",
                        "Independent from combatRework on purpose: the crossbow is a vanilla item.")
                .define("crossbowRework", true);

        CROSSBOW_CHARGE_TICKS = BUILDER
                .comment("Ticks of charge until the bolt is loaded. Vanilla 25; the design wants",
                        "15, and the charge is NOT slowed down by moving.")
                .defineInRange("crossbowChargeTicks", 15, 3, 60);

        CROSSBOW_BOLT_SPEED = BUILDER
                .comment("Bolt speed in blocks per tick (vanilla 3.15). This number IS the range:",
                        "the bolt falls and drags exactly like an arrow, so a slower bolt is a",
                        "shorter gun. The design wants a pistol: 2.7.")
                .defineInRange("crossbowBoltSpeed", 1.89D, 0.5D, 6.0D);

        CROSSBOW_BOLT_DAMAGE = BUILDER
                .comment("Bolt damage at point blank (vanilla 6.3, the bow 6.0).",
                        "This is the FINAL damage: the code divides out the speed factor, so",
                        "5.0 here is 5.0 even with the bolt flying at 2.7. The 2026-12-18",
                        "playtest lowered the baseline bolt to 5.0.")
                .defineInRange("crossbowBoltDamage", 5.0D, 1.0D, 30.0D);

        CROSSBOW_MOVE_FACTOR = BUILDER
                .comment("Movement while charging, as a percentage of the player's speed",
                        "(100 = no slowdown at all). Vanilla is 20; the crossbow's whole comfort",
                        "is that charging it costs time and nothing else.")
                .defineInRange("crossbowMoveFactor", 100.0D, 20.0D, 100.0D);

        WARDEN_SONIC_DAMAGE = BUILDER
                .comment("Damage per pulse of the Warden gauntlets' sonic beam. The beam pulses",
                        "every 5 ticks for 5 seconds (20 pulses), so this is one twentieth of",
                        "the total: 5 here is 100 damage per activation, with armour ignored.",
                        "0 disables the damage without disabling the ability.")
                .defineInRange("wardenSonicDamage", 5.0D, 0.0D, 100.0D);

        WARDEN_SONIC_RANGE = BUILDER
                .comment("Range of the sonic beam in blocks. It stops at the first solid block,",
                        "so cover is the counter and this number is the open-field reach.")
                .defineInRange("wardenSonicRange", 20.0D, 2.0D, 64.0D);

        WARDEN_REWORK = BUILDER
                .comment("The Warden rework: two phases (hide-and-seek, then a war of attrition),",
                        "aggro from noise, its sculk critters and listening sensors, and a boss",
                        "that tires and gets exposed. Off leaves the Warden exactly as vanilla,",
                        "with its own loot and AI. Independent from combatRework on purpose:",
                        "this is a mob, not a weapon.")
                .define("wardenRework", true);

        WARDEN_HEALTH = BUILDER
                .comment("The reworked Warden's health. Vanilla is 500 and that is the value:",
                        "the rework changes what it does, not how much it takes.")
                .defineInRange("wardenHealth", 725.0D, 1.0D, 2000.0D);

        WARDEN_HEARING = BUILDER
                .comment("Hearing radius in blocks: how far its aggro reaches. Bigger makes the",
                        "noise threat actually felt; too big and the hide phase never breathes.",
                        "41.6 is +30% over the old 32.", "The sculk listeners scale with the same",
                        "30% in code (8 -> 11, 16 -> 21).")
                .defineInRange("wardenHearing", 41.6D, 4.0D, 128.0D);

        WARDEN_AGGRO_PER_RUMOR = BUILDER
                .comment("Aggro added by an infested critter moving within the hearing radius.",
                        "The rumour is the main source: their noise feeds the Warden, not yours.")
                .defineInRange("wardenAggroPerRumor", 2, 0, 50);

        WARDEN_AGGRO_PER_HIT = BUILDER
                .comment("Aggro added by a hit near the Warden: yours, or a critter attacking.")
                .defineInRange("wardenAggroPerHit", 6, 0, 50);

        WARDEN_AGGRO_PER_SENSOR = BUILDER
                .comment("Aggro added for breaking a sculk sensor. Destroying the listener makes",
                        "noise, so you do not get rid of the threat for free.")
                .defineInRange("wardenAggroPerSensor", 12, 0, 100);

        WARDEN_AGGRO_DECAY = BUILDER
                .comment("Aggro lost per quiet step. Slow on purpose: silence buys time, not a reset.")
                .defineInRange("wardenAggroDecay", 1, 0, 50);

        WARDEN_POI_FAR = BUILDER
                .comment("Distance (blocks) of the point of interest when aggro is zero: the",
                        "Warden patrols far away. This is the honest version of vanilla's smell.")
                .defineInRange("wardenPoiFar", 28.0D, 1.0D, 128.0D);

        WARDEN_POI_NEAR = BUILDER
                .comment("Distance (blocks) of the point of interest at full aggro: it 'intuits'",
                        "closer and closer. Keep it below wardenPoiFar.")
                .defineInRange("wardenPoiNear", 6.0D, 1.0D, 64.0D);

        WARDEN_FATIGUE_PER_HIT = BUILDER
                .comment("Fatigue added per hit the Warden takes. Fatigue is what exposes it.")
                .defineInRange("wardenFatiguePerHit", 10, 0, 100);

        WARDEN_FATIGUE_THRESHOLD_FULL = BUILDER
                .comment("Fatigue needed to tire the Warden at full health. High: hard to expose")
                .defineInRange("wardenFatigueThresholdFull", 90, 1, 1000);

        WARDEN_FATIGUE_THRESHOLD_EMPTY = BUILDER
                .comment("Fatigue needed to tire it near death. Low: its broken body gives out.",
                        "This is the weakness that makes the fight winnable by attrition.")
                .defineInRange("wardenFatigueThresholdEmpty", 40, 1, 1000);

        WARDEN_EXPOSED_TICKS = BUILDER
                .comment("Ticks the Warden stays exposed when it tires (70 = 3.5 seconds).")
                .defineInRange("wardenExposedTicks", 70, 0, 400);

        WARDEN_SUMMON_MIN = BUILDER
                .comment("Minimum ticks between infested critters. The gap is random between min",
                        "and max so nothing spawns on a predictable beat.")
                .defineInRange("wardenSummonMinTicks", 900, 20, 2400);

        WARDEN_SUMMON_MAX = BUILDER
                .comment("Maximum ticks between infested critters.")
                .defineInRange("wardenSummonMaxTicks", 1800, 20, 2400);

        WARDEN_SENSOR_MIN = BUILDER
                .comment("Minimum ticks between sculk sensor seedings around the Warden.")
                .defineInRange("wardenSensorMinTicks", 900, 20, 4800);

        WARDEN_SENSOR_MAX = BUILDER
                .comment("Maximum ticks between sculk sensor seedings around the Warden.")
                .defineInRange("wardenSensorMaxTicks", 1500, 20, 4800);

        WARDEN_FAR_RANGE = BUILDER
                .comment("Distance (blocks) from which an attack is chosen with its 'far' weight",
                        "(the lance, the charge, the echo). Closer uses the 'near' weights",
                        "(claw, stomp, tendrils). This is the unpredictability knob.")
                .defineInRange("wardenFarRange", 8.0D, 1.0D, 32.0D);

        WARDEN_ATTACK_COOLDOWN_FULL = BUILDER
                .comment("Ticks the Warden rests between attacks at full health (70 = 3.5 s).",
                        "The rest drops linearly to wardenAttackCooldownLow as its health falls,",
                        "which is the escalation the player feels in the second half.")
                .defineInRange("wardenAttackCooldownFull", 70, 0, 600);

        WARDEN_ATTACK_COOLDOWN_LOW = BUILDER
                .comment("Ticks of rest between attacks when the Warden is nearly dead",
                        "(35 = 1.75 s). Never above wardenAttackCooldownFull.")
                .defineInRange("wardenAttackCooldownLow", 35, 0, 600);

        WARDEN_TENDRIL_DAMAGE = BUILDER
                .comment("Damage of each sculk tendril. It is a normal mob attack: armour,",
                        "enchantments and the guard all apply. The tendril is low, so it can be",
                        "jumped over -- the damage is per tendril and the line is long.")
                .defineInRange("wardenTendrilDamage", 7.8D, 0.0D, 100.0D);

        WARDEN_CLAW_LEAP_DAMAGE = BUILDER
                .comment("Damage of the landing slash of the claw leap. Higher than the sweep",
                        "because the leap has to land near you to connect.")
                .defineInRange("wardenClawLeapDamage", 15.6D, 0.0D, 100.0D);

        WARDEN_STOMP_DAMAGE = BUILDER
                .comment("Damage of the seismic stomp at the centre of the ring; it falls off with",
                        "distance, and the knockback is what the attack is really about.")
                .defineInRange("wardenStompDamage", 8.58D, 0.0D, 100.0D);

        WARDEN_CHARGE_DAMAGE = BUILDER
                .comment("Damage of the charge when it lands. It is low on purpose: the charge is",
                        "a battering ram that plows through everything, and what it costs the",
                        "Warden is the exhaustion afterwards, not the number.")
                .defineInRange("wardenChargeDamage", 11.7D, 0.0D, 100.0D);

        WARDEN_LANCE_DAMAGE = BUILDER
                .comment("Damage the sonic lance deals on the tick it takes hold of the player.",
                        "It is a control attack, so this is deliberately small: the cost of the",
                        "hypnosis is the seconds you spend walking, and this only stops it from",
                        "being a free walk. Weakness I comes with it and is not configurable.")
                .defineInRange("wardenLanceDamage", 3.9D, 0.0D, 100.0D);

        WARDEN_VOMIT_DAMAGE = BUILDER
                .comment("Damage of a sculk gob on impact. ONE hit per explosion: the seven",
                        "tendrils it sprouts are decoration and the vanilla damage grace stops",
                        "the rest of the volley from stacking on the same body.")
                .defineInRange("wardenVomitDamage", 11.7D, 0.0D, 100.0D);

        WARDEN_PROJECTILE_RESISTANCE = BUILDER
                .comment("Fraction of a projectile's damage the Warden ignores (0.5 = half).",
                        "Covers arrows, bolts, tridents, thrown potions and every other",
                        "projectile. The arcabuz deals melee-type damage, so it is not a",
                        "projectile and is unaffected: the gun is the one ranged answer that",
                        "is not taxed.")
                .defineInRange("wardenProjectileResistance", 0.5D, 0.0D, 1.0D);

        WARDEN_ENGAGE_MIN = BUILDER
                .comment("Global floor for every attack's distance window: closer than this the",
                        "Warden starts nothing (0 = each attack's own minimum rules). It only",
                        "tightens the design ranges, never stretches them.")
                .defineInRange("wardenEngageMin", 0.0D, 0.0D, 64.0D);

        WARDEN_ENGAGE_MAX = BUILDER
                .comment("Global ceiling: past this many blocks the Warden closes in instead of",
                        "attacking the air (24 = inside the sonic lance's reach). Same rule: it",
                        "tightens the per-attack maximums, never stretches them.")
                .defineInRange("wardenEngageMax", 32.0D, 1.0D, 64.0D);

        WARDEN_INFECT_TRAIL = BUILDER
                .comment("The Warden corrupts the natural ground it walks over (dirt, stone,",
                        "deepslate, sand, gravel, moss) into sculk. Player blocks are not immune:",
                        "the whitelist is about what looks natural, not about who placed it.",
                        "Off leaves the ground untouched.")
                .define("wardenInfectTrail", true);

        WARDEN_INFECT_MOBS = BUILDER
                .comment("The Warden converts nearby hostile mobs (zombies, skeletons, creepers,",
                        "pillagers, endermen, bats) into infested ones instead of only summoning new",
                        "ones. A converted Sculk Creeper explodes without breaking blocks and seeds",
                        "sculk. Off leaves other mobs alone.")
                .define("wardenInfectMobs", true);

        WARDEN_INFECT_MOBS_RADIUS = BUILDER
                .comment("How many blocks around the Warden are scanned for hostile mobs to convert.")
                .defineInRange("wardenInfectMobsRadius", 16.0D, 1.0D, 64.0D);

        WARDEN_INFECT_MOBS_INTERVAL = BUILDER
                .comment("Ticks between conversion attempts. One mob per attempt: lower is a faster",
                        "corruption, higher is a slower one (20 = one per second at most).")
                .defineInRange("wardenInfectMobsInterval", 100, 1, 600);

        WARDEN_AGGRO_RANGE = BUILDER
                .comment("Sustain range: while the aggroed entity type stays within this many",
                        "blocks, the Warden does not calm down. Only the type matters (players for",
                        "player aggro, non-sculk mobs for mob aggro), not a single target.")
                .defineInRange("wardenAggroRange", 50.0D, 1.0D, 128.0D);

        WARDEN_AGGRO_CALM_TICKS = BUILDER
                .comment("Grace in ticks before an aggro starts to bleed out once its type is gone",
                        "(60 = 3 s). Coming close or making noise resets it: this is the",
                        "anti-cheese so the player cannot shed aggro by hopping in and out.")
                .defineInRange("wardenAggroCalmTicks", 60, 0, 12000);

        WARDEN_AGGRO_EVADE_TICKS = BUILDER
                .comment("Hard cap in ticks of continuous evasion before player aggro drops outright",
                        "(2400 = 2 min). A backstop for a player grazing the edge of the range.")
                .defineInRange("wardenAggroEvadeTicks", 2400, 0, 24000);

        WARDEN_AGGRO_PER_NOISE = BUILDER
                .comment("Aggro a moving player feeds the Warden per second. Standing still feeds",
                        "nothing: only movement, actions and getting hit raise player aggro.")
                .defineInRange("wardenAggroPerNoise", 3, 0, 50);

        WARDEN_MIND_TICKS = BUILDER
                .comment("Ticks the sonic beam's mind control lasts (100 = 5 s). While it lasts the",
                        "player is pulled toward the Warden and the camera turns to him; taking",
                        "damage or parrying breaks it early. 0 turns the control off.")
                .defineInRange("wardenMindTicks", 100, 0, 600);

        WARDEN_MIND_SLOWNESS = BUILDER
                .comment("Slowness amplifier the Warden suffers while its mind control is running",
                        "(3 = Slowness IV). The cost of trapping someone: it barely walks.")
                .defineInRange("wardenMindSlowness", 3, 0, 6);

        WARDEN_BOSS_CLEAR_TICKS = BUILDER
                .comment("Ticks with no living, attackable player in aggro range before the boss",
                        "fight resets to hiding (200 = 10 s). 0 keeps the fight open forever.")
                .defineInRange("wardenBossClearTicks", 200, 0, 1200);

        WARDEN_DIG_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown in ticks between digs to an unreachable target (360 = 18 s).")
                .defineInRange("wardenDigCooldownTicks", 360, 0, 2400);

        WARDEN_DIG_RADIUS = BUILDER
                .comment("How many blocks from the frozen target position the Warden may emerge.")
                .defineInRange("wardenDigRadius", 4.0D, 1.0D, 8.0D);

        WARDEN_DIG_MAX = BUILDER
                .comment("Hard ceiling, in blocks, for ANY dig. Past it the Warden lets the player",
                        "go: it is how a fight zone is abandoned (40).")
                .defineInRange("wardenDigMaxBlocks", 40.0D, 1.0D, 128.0D);

        WARDEN_CHASE_DIG_MIN = BUILDER
                .comment("Distance, in blocks, at which a fleeing player starts the chase dig (24).",
                        "The player must be separating from the Warden, not just far.")
                .defineInRange("wardenChaseDigMinBlocks", 24.0D, 1.0D, 64.0D);

        WARDEN_CHASE_DIG_COOLDOWN = BUILDER
                .comment("Cooldown in ticks of the chase dig (1200 = 60 s). Long on purpose: the",
                        "player needs room between pursuits.")
                .defineInRange("wardenChaseDigCooldownTicks", 1200, 0, 7200);

        BOSS_TARGET_RADIUS = BUILDER
                .comment("Radius in blocks of the shared threat scan: players, their pets and",
                        "hostile mobs. One scan per second, not per tick.")
                .defineInRange("bossTargetRadius", 48.0D, 1.0D, 128.0D);

        BOSS_TARGET_RANGE = BUILDER
                .comment("A target farther than this stops being valid (64).")
                .defineInRange("bossTargetRange", 64.0D, 1.0D, 128.0D);

        BOSS_SCAN_INTERVAL = BUILDER
                .comment("Ticks between threat scans (20 = one per second).")
                .defineInRange("bossScanInterval", 20, 1, 200);

        BOSS_THREAT_DECAY = BUILDER
                .comment("Threat lost per scan once the grace is over (2 = two per second).")
                .defineInRange("bossThreatDecay", 2, 0, 100);

        BOSS_THREAT_EXPIRY = BUILDER
                .comment("Ticks without being seen before an entry with no threat is pruned (300).")
                .defineInRange("bossThreatExpiry", 300, 0, 2400);

        BOSS_LOCK_MIN = BUILDER
                .comment("Minimum target lock in ticks (20 = 1 s).")
                .defineInRange("bossLockMinTicks", 20, 1, 1200);

        BOSS_LOCK_MAX = BUILDER
                .comment("Maximum target lock in ticks (60 = 3 s). The lock is rolled between min and max.")
                .defineInRange("bossLockMaxTicks", 60, 1, 2400);

        BOSS_SWITCH_MARGIN = BUILDER
                .comment("Fraction a challenger must beat the current target by to switch (0.20).")
                .defineInRange("bossSwitchMargin", 0.20D, 0.0D, 2.0D);

        BOSS_SWITCH_FLOOR = BUILDER
                .comment("Extra points a challenger must beat the current target by (5).")
                .defineInRange("bossSwitchFloor", 5.0D, 0.0D, 100.0D);

        BOSS_JITTER_POINTS = BUILDER
                .comment("Score noise in points per second, so the switch is not a metronome (4).")
                .defineInRange("bossJitterPoints", 4.0D, 0.0D, 50.0D);

        BOSS_BAR_SHOW = BUILDER
                .comment("Players within this distance see the boss bar (48).")
                .defineInRange("bossBarShowRange", 48.0D, 1.0D, 256.0D);

        BOSS_BAR_HIDE = BUILDER
                .comment("The bar is removed past this distance (64).")
                .defineInRange("bossBarHideRange", 64.0D, 1.0D, 256.0D);

        BOSS_DAMAGE_THREAT = BUILDER
                .comment("Threat per point of damage dealt to the boss (3).")
                .defineInRange("bossDamageThreat", 3, 0, 100);

        BOSS_PET_HIT_THREAT = BUILDER
                .comment("Flat threat per pet hit, on top of damage: a pet that bites repeatedly",
                        "can steal the target even if each bite is small (4).")
                .defineInRange("bossPetHitThreat", 4, 0, 100);

        BOSS_PET_OWNER_SHARE = BUILDER
                .comment("Fraction of a pet's damage threat that also goes to its owner (0.5).")
                .defineInRange("bossPetOwnerShare", 0.5D, 0.0D, 1.0D);

        BOSS_NOISE_THREAT = BUILDER
                .comment("Threat per noisy player per scan (3).")
                .defineInRange("bossNoiseThreat", 3, 0, 100);

        WARDEN_ABILITY_PENETRATION = BUILDER
                .comment("Percent of the armour and resistance cut that a Warden ABILITY ignores",
                        "(30 = armour keeps 70% of its reduction). The sonic does no damage.")
                .defineInRange("wardenAbilityArmorPenetration", 30.0D, 0.0D, 100.0D);

        WARDEN_MELEE_PENETRATION = BUILDER
                .comment("Percent that the basic 14-damage maul ignores. It is higher than the",
                        "abilities on purpose: it is the replacement for vanilla's 30-damage melee.")
                .defineInRange("wardenMeleeArmorPenetration", 80.0D, 0.0D, 100.0D);

        WARDEN_MELEE_DAMAGE = BUILDER
                .comment("Damage of the basic maul (vanilla's melee was 30 and ignored nothing).")
                .defineInRange("wardenMeleeDamage", 28.44D, 0.0D, 100.0D);

        WARDEN_MELEE_COOLDOWN = BUILDER
                .comment("Ticks between basic mauls (20 = one per second).")
                .defineInRange("wardenMeleeCooldownTicks", 20, 1, 200);

        WARDEN_FLEE_RADIUS = BUILDER
                .comment("Mobs that are not infested run from the Warden inside this radius",
                        "(0 turns the flight off).")
                .defineInRange("wardenFleeRadius", 16.0D, 0.0D, 64.0D);

        WARDEN_FLEE_INTERVAL = BUILDER
                .comment("Ticks between flee orders, so a mob is not re-pathed every tick.")
                .defineInRange("wardenFleeInterval", 20, 1, 200);

        WARDEN_SPEED = BUILDER
                .comment("Movement speed of the reforged Warden while it is still hiding (phase 1).",
                        "Vanilla is 0.30; 0.2496 is +30% over the old 0.192, still below a walking",
                        "player so distance is created by walking.")
                .defineInRange("wardenSpeed", 0.2496D, 0.05D, 0.40D);

        WARDEN_BOSS_SPEED = BUILDER
                .comment("Movement speed once the boss fight is open (phase 2): 0.2704, +30% over",
                        "the old 0.208, still just under a walking player.")
                .defineInRange("wardenBossSpeed", 0.2704D, 0.05D, 0.40D);

        WARDEN_AGGRO_PRESS = BUILDER
                .comment("Radius (blocks) in which simply being there keeps the aggro grace",
                        "refreshed. Outside it only noise and damage hold the meter, so a player",
                        "who walks away lets the aggro bleed out instead of pinning it forever.")
                .defineInRange("wardenAggroPress", 12.0D, 0.0D, 64.0D);
        WARDEN_HORDE_DAMAGE = BUILDER
                .comment("Damage of the horde shout to bodies standing very close. It is a normal",
                        "mob attack, and it also stuns: the point of the shout is the horde.")
                .defineInRange("wardenHordeDamage", 10.4D, 0.0D, 100.0D);

        WARDEN_HORDE_EXHAUST_TICKS = BUILDER
                .comment("Ticks the Warden stays exhausted after the horde shout (100 = 5 s).",
                        "Exhausted means exposed: it does not attack or counterattack, and it",
                        "barely walks. This is the window the shout pays for.")
                .defineInRange("wardenHordeExhaustTicks", 100, 0, 600);

        DEBUG = BUILDER
                .comment("Gameplay trace lines: [guardia] per blocked hit, [curar] per heal,",
                        "[pala] per orb, [carga] per cancelled charge, [frenzy] per stack milestone,",
                        "and the [arcabuz]/[lunge]/[sonico] diagnostics. Off by default: these were",
                        "playtest instrumentation that logged on the combat path every time it ran",
                        "(a public server got [arcabuz] held= on every press). Turn on to diagnose,",
                        "off to play.")
                .define("debug", false);

        SPEC = BUILDER.build();
    }

    /**
     * The four survival numbers, read from config and ready to hand to
     * {@link com.cortes.combat.survival.SurvivalRules}.
     *
     * <p>A fresh record every call, which is one small allocation per player per tick. That is
     * deliberate and it is cheap: {@code CombatTicker} already writes several state records every
     * tick, and caching this one would need a config-reload hook to stay correct, which is a second
     * moving part bought to avoid sixteen bytes.</p>
     *
     * <p>Before a world exists this returns {@link SurvivalTuning#DEFAULTS} instead of throwing.</p>
     */
    public static SurvivalTuning tuning() {
        if (!SPEC.isLoaded()) {
            return SurvivalTuning.DEFAULTS;
        }
        return new SurvivalTuning(HEAL_INTERVAL.get(), HEAL_FOOD_COST.get(),
                MIN_FOOD_TO_HEAL.get(), FOOD_REGEN_INTERVAL.get(),
                DIGESTION_INTERVAL.get(), SATIETY_TICKS_PER_NUTRITION.get());
    }

    /** Ticks to drink, or the default when no world has loaded the config yet. */
    public static int drinkTicks() {
        return SPEC.isLoaded() ? DRINK_TICKS.get() : DEFAULT_DRINK_TICKS;
    }

    /** Ticks to drink a potion: 10 (0,5 s) by default. (o_o) */
    public static int potionDrinkTicks() {
        return SPEC.isLoaded() ? POTION_DRINK_TICKS.get() : DEFAULT_POTION_DRINK_TICKS;
    }

    /** Ticks to drink honey: 60 (3 s) by default. (o_o) */
    public static int honeyDrinkTicks() {
        return SPEC.isLoaded() ? HONEY_DRINK_TICKS.get() : DEFAULT_HONEY_DRINK_TICKS;
    }

    /** Ticks to drink milk: 40 (2 s) by default. (o_o) */
    public static int milkDrinkTicks() {
        return SPEC.isLoaded() ? MILK_DRINK_TICKS.get() : DEFAULT_MILK_DRINK_TICKS;
    }

    /** Whether the survival rework is on. Defaults to true before a world loads. */
    public static boolean survivalRework() {
        return !SPEC.isLoaded() || SURVIVAL_REWORK.get();
    }

    /** Whether the mod's particles are on. Defaults to true before a world loads. */
    public static boolean particles() {
        return !SPEC.isLoaded() || PARTICLES.get();
    }

    /** Whether the combat rework is on. Defaults to true before a world loads. */
    public static boolean combatRework() {
        return !SPEC.isLoaded() || COMBAT_REWORK.get();
    }

    /**
     * Los dos numeros del martillo, en un valor solo.
     *
     * <p><b>El default antes de que la config cargue</b>, y no un cero: un martillo sin tope y con
     * la armadura ignorada es lo que el juego hacia, y un default distinto dejaria una partida
     * empezada con una version y continuando con otra.</p>
     *
     * <p>El porcentaje se convierte a fraccion aca, y no en el archivo: el archivo habla el
     * idioma de la gente ("50" es medio) y el codigo habla el suyo (0.5).</p>
     */
    public static WarhammerTuning warhammerTuning() {
        if (!SPEC.isLoaded()) {
            return WarhammerTuning.DEFAULT;
        }
        return new WarhammerTuning(WARHAMMER_DAMAGE_CAP.get().floatValue(),
                (float) (WARHAMMER_ARMOUR_PENETRATION.get() / 100.0D));
    }

    /**
     * El arco, en un valor solo.
     *
     * <p><b>Apagado tambien quiere decir vanilla en los numeros</b>, no solo "el mixin no corre":
     * las reglas puras usan la ventana de 20 sin preguntar por el interruptor, y las escalas
     * valen uno. Un apagado a medias es el bug que la configuracion ya pago con el martillo.</p>
     *
     * <p>Y depende de {@code combatRework}: con el combate apagado, "se vuelve a vanilla entero"
     * es la promesa de esa llave. El interruptor propio sirve para el caso inverso -- combate
     * encendido, arco de siempre. (o_o)</p>
     */

    public static BowTuning bowTuning() {
        if (!SPEC.isLoaded()) {
            return BowTuning.DESIGN;
        }
        boolean enabled = COMBAT_REWORK.get() && BOW_REWORK.get();
        return new BowTuning(enabled, BOW_DRAW_TICKS.get(),
                (float) (BOW_ARROW_SPEED.get() / 100.0D),
                (float) (BOW_ARROW_DAMAGE.get() / 100.0D),
                (float) (BOW_MOVE_FACTOR.get() / 100.0D));
    }

    /** Los cuatro numeros de la ballesta. Mismas reglas que {@link #bowTuning()}. (o_o) */
    public static com.cortes.combat.ranged.CrossbowTuning crossbowTuning() {
        if (!SPEC.isLoaded()) {
            return com.cortes.combat.ranged.CrossbowTuning.DESIGN;
        }
        boolean enabled = COMBAT_REWORK.get() && CROSSBOW_REWORK.get();
        return new com.cortes.combat.ranged.CrossbowTuning(enabled, CROSSBOW_CHARGE_TICKS.get(),
                CROSSBOW_BOLT_SPEED.get().floatValue(),
                CROSSBOW_BOLT_DAMAGE.get().floatValue(),
                (float) (CROSSBOW_MOVE_FACTOR.get() / 100.0D));
    }

    /**
     * El Warden reworkeado, en un valor solo.
     *
     * <p><b>Apagado tambien quiere decir vanilla en los numeros</b>, no solo "el handler no corre":
     * el default antes de que la config cargue es {@link WardenTuning#DESIGN}, y con el interruptor
     * abajo el handler no engancha nada y queda el Warden de siempre. (o_o)</p>
     */
    public static WardenTuning wardenTuning() {
        if (!SPEC.isLoaded()) {
            return WardenTuning.DESIGN;
        }
        return new WardenTuning(
                WARDEN_REWORK.get(),
                WARDEN_HEALTH.get().floatValue(),
                WARDEN_HEARING.get(),
                WARDEN_AGGRO_PER_RUMOR.get(),
                WARDEN_AGGRO_PER_HIT.get(),
                WARDEN_AGGRO_PER_SENSOR.get(),
                WARDEN_AGGRO_DECAY.get(),
                WARDEN_POI_FAR.get(),
                WARDEN_POI_NEAR.get(),
                WARDEN_FATIGUE_PER_HIT.get(),
                WARDEN_FATIGUE_THRESHOLD_FULL.get(),
                WARDEN_FATIGUE_THRESHOLD_EMPTY.get(),
                WARDEN_EXPOSED_TICKS.get(),
                WARDEN_SUMMON_MIN.get(),
                WARDEN_SUMMON_MAX.get(),
                WARDEN_SENSOR_MIN.get(),
                WARDEN_SENSOR_MAX.get(),
                WARDEN_FAR_RANGE.get(),
                WARDEN_ATTACK_COOLDOWN_FULL.get(),
                WARDEN_ATTACK_COOLDOWN_LOW.get(),
                WARDEN_TENDRIL_DAMAGE.get().floatValue(),
                WARDEN_CLAW_LEAP_DAMAGE.get().floatValue(),
                WARDEN_STOMP_DAMAGE.get().floatValue(),
                WARDEN_CHARGE_DAMAGE.get().floatValue(),
                WARDEN_LANCE_DAMAGE.get().floatValue(),
                WARDEN_VOMIT_DAMAGE.get().floatValue(),
                WARDEN_ENGAGE_MIN.get(),
                WARDEN_ENGAGE_MAX.get(),
                WARDEN_INFECT_TRAIL.get(),
                WARDEN_INFECT_MOBS.get(),
                WARDEN_INFECT_MOBS_RADIUS.get(),
                WARDEN_INFECT_MOBS_INTERVAL.get(),
                WARDEN_AGGRO_RANGE.get(),
                WARDEN_AGGRO_CALM_TICKS.get(),
                WARDEN_AGGRO_EVADE_TICKS.get(),
                WARDEN_AGGRO_PER_NOISE.get(),
                WARDEN_MIND_TICKS.get(),
                WARDEN_MIND_SLOWNESS.get(),
                WARDEN_BOSS_CLEAR_TICKS.get(),
                WARDEN_DIG_COOLDOWN_TICKS.get(),
                WARDEN_DIG_RADIUS.get(),
                (float) (WARDEN_ABILITY_PENETRATION.get() / 100.0D),
                (float) (WARDEN_MELEE_PENETRATION.get() / 100.0D),
                WARDEN_MELEE_DAMAGE.get().floatValue(),
                WARDEN_MELEE_COOLDOWN.get(),
                WARDEN_FLEE_RADIUS.get(),
                WARDEN_FLEE_INTERVAL.get(),
                WARDEN_HORDE_DAMAGE.get().floatValue(),
                WARDEN_HORDE_EXHAUST_TICKS.get(),
                WARDEN_SPEED.get(),
                WARDEN_AGGRO_PRESS.get(),
                WARDEN_BOSS_SPEED.get(),
                WARDEN_DIG_MAX.get(),
                WARDEN_CHASE_DIG_MIN.get(),
                WARDEN_CHASE_DIG_COOLDOWN.get());
    }

    /**
     * El target compartido: <b>una sola lectura para todos los jefes</b>. (o_o)
     *
     * <p>Los jefes futuros no vuelven a definir "a quien le pego": reciben este record y llaman a
     * {@code BossTargeting}. La ventana del temblor queda fija en el escaneo (20 t): no es una
     * palanca de balance, es la unidad de la reevaluacion. (o_o)</p>
     */
    public static com.cortes.combat.boss.BossTuning bossTuning() {
        return new com.cortes.combat.boss.BossTuning(
                BOSS_TARGET_RADIUS.get(),
                BOSS_TARGET_RANGE.get(),
                BOSS_SCAN_INTERVAL.get(),
                BOSS_THREAT_DECAY.get(),
                BOSS_THREAT_EXPIRY.get(),
                BOSS_LOCK_MIN.get(),
                BOSS_LOCK_MAX.get(),
                BOSS_SWITCH_MARGIN.get(),
                BOSS_SWITCH_FLOOR.get(),
                BOSS_JITTER_POINTS.get(),
                20,
                BOSS_BAR_SHOW.get(),
                BOSS_BAR_HIDE.get(),
                BOSS_DAMAGE_THREAT.get(),
                BOSS_PET_HIT_THREAT.get(),
                BOSS_PET_OWNER_SHARE.get(),
                BOSS_NOISE_THREAT.get());
    }

    /**
     * Los valores que el cliente necesita, en un valor solo.
     *
     * <p><b>Esto es lo que viaja al cliente</b> cuando entra a un mundo, y es la unica forma de
     * que el cliente y el server sean la misma config: en 1.20.1 el cliente tiene su propia copia
     * de este archivo, y sin este mensaje los dos lados cuentan cosas distintas.</p>
     */
    public static com.cortes.combat.net.ServerSettings settings() {
        return settings(null);
    }

    /**
     * The values the client needs, optionally resolved against a level's gamerules.
     */
    public static com.cortes.combat.net.ServerSettings settings(Level level) {
        return new com.cortes.combat.net.ServerSettings(ModGameRules.combatRework(level), particles(),
                warhammerTuning());
    }

    /**
     * Whether the gameplay traces are on. <b>Off before the config loads</b>, which is the safe
     * answer: a trace that prints during the loading window is a trace nobody asked for.
     */
    /** Dano por pulso del haz sonico. El default antes de que la config cargue. */
    public static float wardenSonicDamage() {
        return SPEC.isLoaded() ? WARDEN_SONIC_DAMAGE.get().floatValue() : 5.0F;
    }

    /** Alcance del haz sonico, en bloques. El default antes de que la config cargue. */
    public static double wardenSonicRange() {
        return SPEC.isLoaded() ? WARDEN_SONIC_RANGE.get() : 20.0D;
    }

    public static boolean debug() {
        return SPEC.isLoaded() && DEBUG.get();
    }

    private ServerConfig() {
    }
}
