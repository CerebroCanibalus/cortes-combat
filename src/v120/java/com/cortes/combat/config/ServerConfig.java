package com.cortes.combat.config;

import com.cortes.combat.attack.WarhammerTuning;
import com.cortes.combat.ranged.BowTuning;
import com.cortes.combat.warden.WardenTuning;
import com.cortes.combat.config.ModGameRules;
import com.cortes.combat.survival.SurvivalTuning;

import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * The 1.20.1 body of the server config. Same keys, defaults, comments and readers as the shared
 * twin; only the spec type changes ({@code ForgeConfigSpec}, the 1.20.1 name for the same
 * builder). The registration call in {@code CortesCombat} compiles on both legs untouched,
 * because each leg's twin hands it the type its loader expects. (⌒‿⌒)
 */
public final class ServerConfig {

    private static final int DEFAULT_DRINK_TICKS = 20;

    /** Duracion de beber pociones: 10 t (0,5 s), la ventaja nueva. (o_o) */
    private static final int DEFAULT_POTION_DRINK_TICKS = 10;

    /** La miel tarda 60 t (3 s) a proposito: espesa y da mucha comida. (o_o) */
    private static final int DEFAULT_HONEY_DRINK_TICKS = 60;

    /** La leche tarda 40 t (2 s): limpiar todos los efectos tiene precio. (o_o) */
    private static final int DEFAULT_MILK_DRINK_TICKS = 40;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec SPEC;

    /** Ticks between one point of natural healing. Vanilla's is eighty. */
    public static final ForgeConfigSpec.IntValue HEAL_INTERVAL;

    /** Food spent per point healed. This is what makes healing a resource and not a timer. */
    public static final ForgeConfigSpec.IntValue HEAL_FOOD_COST;

    /** The food floor: below this, healing does not start. Vanilla's is eighteen. */
    public static final ForgeConfigSpec.IntValue MIN_FOOD_TO_HEAL;

    /**
     * Ticks per turn of the food clock, which both returns a food point and paces starvation.
     *
     * <p>{@code DESIGN.md} calls this the most important number in the project: fast enough and
     * food is decoration, slow enough and fighting is a dead end. It is here so that finding out
     * which one it is costs editing a file, not shipping a build.</p>
     */
    public static final ForgeConfigSpec.IntValue FOOD_REGEN_INTERVAL;

    /** Ticks per turn of the fast food clock while digesting. (o_o) */
    public static final ForgeConfigSpec.IntValue DIGESTION_INTERVAL;

    /** Ticks of satiety per nutrition point of a meal. (o_o) */
    public static final ForgeConfigSpec.IntValue SATIETY_TICKS_PER_NUTRITION;

    /** Ticks to drink any liquid. */
    public static final ForgeConfigSpec.IntValue DRINK_TICKS;

    /** Ticks to drink a potion (0,5 s): the new advantage. (o_o) */
    public static final ForgeConfigSpec.IntValue POTION_DRINK_TICKS;

    /** Ticks to drink honey (3 s): slow on purpose. (o_o) */
    public static final ForgeConfigSpec.IntValue HONEY_DRINK_TICKS;

    /** Ticks to drink milk (2 s): clearing every effect has a price. (o_o) */
    public static final ForgeConfigSpec.IntValue MILK_DRINK_TICKS;

    /** Master toggle for the survival rework (food, healing, exhaustion). */
    public static final ForgeConfigSpec.BooleanValue SURVIVAL_REWORK;

    /** Master toggle for the mod's particles (spawned server-side). */
    public static final ForgeConfigSpec.BooleanValue PARTICLES;

    /** Master toggle for the whole combat rework. Off reverts to vanilla combat. */
    public static final ForgeConfigSpec.BooleanValue COMBAT_REWORK;

    /** Tope de dano de un golpe del martillo. Cero es "sin tope". Ver el gemelo compartido. */
    public static final ForgeConfigSpec.DoubleValue WARHAMMER_DAMAGE_CAP;

    /** Porcentaje de la armadura que el golpe cargado del martillo ignora. Ver el gemelo. */
    public static final ForgeConfigSpec.DoubleValue WARHAMMER_ARMOUR_PENETRATION;

    /**
     * El interruptor del arco, y sus cuatro numeros.
     *
     * <p><b>Un interruptor propio y no "combatRework".</b> El arco es de vanilla: quien apago el
     * rework de combate puede querer probar el arco rapido sin encender el resto, y quien lo
     * prendio puede querer su arco de siempre. Los dos casos existen y son una linea de TOML.</p>
     */
    public static final ForgeConfigSpec.BooleanValue BOW_REWORK;

    /** Ticks hasta la potencia plena. Vanilla 20; el diseno propone 12. */
    public static final ForgeConfigSpec.IntValue BOW_DRAW_TICKS;

    /** Velocidad de la flecha, porcentaje de la de vanilla (162.5 = x1.625). */
    public static final ForgeConfigSpec.DoubleValue BOW_ARROW_SPEED;

    /** Dano de la flecha a tension plena, porcentaje del de vanilla (70 = x0.70). */
    public static final ForgeConfigSpec.DoubleValue BOW_ARROW_DAMAGE;

    /** Freno al tensar, porcentaje de la velocidad del jugador (45 = x0.45; vanilla 20). */
    public static final ForgeConfigSpec.DoubleValue BOW_MOVE_FACTOR;

    /** El interruptor de la ballesta, y sus cuatro numeros. Ver {@code CrossbowTuning}. (o_o) */
    public static final ForgeConfigSpec.BooleanValue CROSSBOW_REWORK;

    /** Ticks de carga hasta el disparo. Vanilla 25; el diseno pide 15. */
    public static final ForgeConfigSpec.IntValue CROSSBOW_CHARGE_TICKS;

    /** Velocidad del perno en bloques por tick. Vanilla 3.15; el diseno pide 2.7. */
    public static final ForgeConfigSpec.DoubleValue CROSSBOW_BOLT_SPEED;

    /** Dano del perno a quemarropa. Vanilla 6.3; el diseno pide el 140% de la flecha del arco. */
    public static final ForgeConfigSpec.DoubleValue CROSSBOW_BOLT_DAMAGE;

    /** Freno mientras se carga, porcentaje (100 = sin freno; vanilla 20). */
    public static final ForgeConfigSpec.DoubleValue CROSSBOW_MOVE_FACTOR;

    /**
     * Dano por pulso del haz sonico de los guanteletes del Guardian.
     *
     * <p><b>El haz pega veinte veces, asi que este numero es un veinteavo del total.</b> Cinco por
     * pulso son cien de dano por habilidad, con la armadura ignorada. Cero deja la habilidad sin
     * dano, para probar la pose. (o_o)</p>
     */
    public static final ForgeConfigSpec.DoubleValue WARDEN_SONIC_DAMAGE;

    /** Alcance del haz sonico en bloques. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_SONIC_RANGE;

    /** Interruptor del rework del Warden. Apagado deja el Warden de vanilla entero. (o_o) */
    public static final ForgeConfigSpec.BooleanValue WARDEN_REWORK;
    public static final ForgeConfigSpec.DoubleValue WARDEN_HEALTH;
    public static final ForgeConfigSpec.DoubleValue WARDEN_HEARING;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_PER_RUMOR;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_PER_HIT;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_PER_SENSOR;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_DECAY;
    public static final ForgeConfigSpec.DoubleValue WARDEN_POI_FAR;
    public static final ForgeConfigSpec.DoubleValue WARDEN_POI_NEAR;
    public static final ForgeConfigSpec.IntValue WARDEN_FATIGUE_PER_HIT;
    public static final ForgeConfigSpec.IntValue WARDEN_FATIGUE_THRESHOLD_FULL;
    public static final ForgeConfigSpec.IntValue WARDEN_FATIGUE_THRESHOLD_EMPTY;
    public static final ForgeConfigSpec.IntValue WARDEN_EXPOSED_TICKS;
    public static final ForgeConfigSpec.IntValue WARDEN_SUMMON_MIN;
    public static final ForgeConfigSpec.IntValue WARDEN_SUMMON_MAX;
    public static final ForgeConfigSpec.IntValue WARDEN_SENSOR_MIN;
    public static final ForgeConfigSpec.IntValue WARDEN_SENSOR_MAX;
    public static final ForgeConfigSpec.DoubleValue WARDEN_FAR_RANGE;
    public static final ForgeConfigSpec.IntValue WARDEN_ATTACK_COOLDOWN_FULL;
    public static final ForgeConfigSpec.IntValue WARDEN_ATTACK_COOLDOWN_LOW;
    /** Dano de cada zarcillo de sculk: la pared baja que se salta. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_TENDRIL_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue WARDEN_CLAW_LEAP_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue WARDEN_STOMP_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue WARDEN_CHARGE_DAMAGE;
    /** Dano del haz del control mental: bajo, la hipnosis cobra en segundos. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_LANCE_DAMAGE;
    /** Dano del impacto del gob: UN golpe por explosion, mas alto que el del zarcillo. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_VOMIT_DAMAGE;
    /** Fraccion del dano de proyectil que el Warden ignora (0,5 = la mitad). (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_PROJECTILE_RESISTANCE;
    public static final ForgeConfigSpec.DoubleValue WARDEN_ENGAGE_MIN;
    public static final ForgeConfigSpec.DoubleValue WARDEN_ENGAGE_MAX;
    public static final ForgeConfigSpec.BooleanValue WARDEN_INFECT_TRAIL;
    public static final ForgeConfigSpec.BooleanValue WARDEN_INFECT_MOBS;
    public static final ForgeConfigSpec.DoubleValue WARDEN_INFECT_MOBS_RADIUS;
    public static final ForgeConfigSpec.IntValue WARDEN_INFECT_MOBS_INTERVAL;
    public static final ForgeConfigSpec.DoubleValue WARDEN_AGGRO_RANGE;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_CALM_TICKS;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_EVADE_TICKS;
    public static final ForgeConfigSpec.IntValue WARDEN_AGGRO_PER_NOISE;
    public static final ForgeConfigSpec.IntValue WARDEN_MIND_TICKS;
    public static final ForgeConfigSpec.IntValue WARDEN_MIND_SLOWNESS;
    public static final ForgeConfigSpec.IntValue WARDEN_BOSS_CLEAR_TICKS;
    public static final ForgeConfigSpec.IntValue WARDEN_DIG_COOLDOWN_TICKS;
    public static final ForgeConfigSpec.DoubleValue WARDEN_DIG_RADIUS;
    public static final ForgeConfigSpec.DoubleValue WARDEN_DIG_MAX;
    public static final ForgeConfigSpec.DoubleValue WARDEN_CHASE_DIG_MIN;
    public static final ForgeConfigSpec.IntValue WARDEN_CHASE_DIG_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue BOSS_TARGET_RADIUS;
    public static final ForgeConfigSpec.DoubleValue BOSS_TARGET_RANGE;
    public static final ForgeConfigSpec.IntValue BOSS_SCAN_INTERVAL;
    public static final ForgeConfigSpec.IntValue BOSS_THREAT_DECAY;
    public static final ForgeConfigSpec.IntValue BOSS_THREAT_EXPIRY;
    public static final ForgeConfigSpec.IntValue BOSS_LOCK_MIN;
    public static final ForgeConfigSpec.IntValue BOSS_LOCK_MAX;
    public static final ForgeConfigSpec.DoubleValue BOSS_SWITCH_MARGIN;
    public static final ForgeConfigSpec.DoubleValue BOSS_SWITCH_FLOOR;
    public static final ForgeConfigSpec.DoubleValue BOSS_JITTER_POINTS;
    public static final ForgeConfigSpec.DoubleValue BOSS_BAR_SHOW;
    public static final ForgeConfigSpec.DoubleValue BOSS_BAR_HIDE;
    public static final ForgeConfigSpec.IntValue BOSS_DAMAGE_THREAT;
    public static final ForgeConfigSpec.IntValue BOSS_PET_HIT_THREAT;
    public static final ForgeConfigSpec.DoubleValue BOSS_PET_OWNER_SHARE;
    public static final ForgeConfigSpec.IntValue BOSS_NOISE_THREAT;
    public static final ForgeConfigSpec.DoubleValue WARDEN_ABILITY_PENETRATION;
    public static final ForgeConfigSpec.DoubleValue WARDEN_MELEE_PENETRATION;
    public static final ForgeConfigSpec.DoubleValue WARDEN_MELEE_DAMAGE;
    public static final ForgeConfigSpec.IntValue WARDEN_MELEE_COOLDOWN;
    public static final ForgeConfigSpec.DoubleValue WARDEN_FLEE_RADIUS;
    public static final ForgeConfigSpec.IntValue WARDEN_FLEE_INTERVAL;
    public static final ForgeConfigSpec.DoubleValue WARDEN_HORDE_DAMAGE;
    public static final ForgeConfigSpec.IntValue WARDEN_HORDE_EXHAUST_TICKS;

    /** Velocidad del Warden reworkeado: la contra de todo su kit. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_SPEED;

    /** Velocidad con la pelea de jefe abierta (fase 2). (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_BOSS_SPEED;

    /** Radio en que la presencia del jugador sostiene el aggro; fuera, el medidor sangra. (o_o) */
    public static final ForgeConfigSpec.DoubleValue WARDEN_AGGRO_PRESS;

    /** Las trazas de gameplay. Apagadas por defecto: ver la nota del gemelo compartido. */
    public static final ForgeConfigSpec.BooleanValue DEBUG;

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
                        "5.0 here is 5.0 even with the bolt flying at 2.7.")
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
                        "that tires and gets exposed. Off leaves the Warden exactly as vanilla.",
                        "Independent from combatRework on purpose: this is a mob, not a weapon.")
                .define("wardenRework", true);

        WARDEN_HEALTH = BUILDER
                .comment("The reworked Warden's health. Vanilla is 500 and that is the value.")
                .defineInRange("wardenHealth", 725.0D, 1.0D, 2000.0D);

        WARDEN_HEARING = BUILDER
                .comment("Hearing radius in blocks: how far its aggro reaches. Bigger makes the",
                        "noise threat actually felt; too big and the hide phase never breathes.",
                        "41.6 is +30% over the old 32.", "The sculk listeners scale with the same",
                        "30% in code (8 -> 11, 16 -> 21).")
                .defineInRange("wardenHearing", 41.6D, 4.0D, 128.0D);

        WARDEN_AGGRO_PER_RUMOR = BUILDER
                .comment("Aggro added by an infested critter moving within the hearing radius.")
                .defineInRange("wardenAggroPerRumor", 2, 0, 50);

        WARDEN_AGGRO_PER_HIT = BUILDER
                .comment("Aggro added by a hit near the Warden: yours, or a critter attacking.")
                .defineInRange("wardenAggroPerHit", 6, 0, 50);

        WARDEN_AGGRO_PER_SENSOR = BUILDER
                .comment("Aggro added for breaking a sculk sensor: destroying the listener makes noise.")
                .defineInRange("wardenAggroPerSensor", 12, 0, 100);

        WARDEN_AGGRO_DECAY = BUILDER
                .comment("Aggro lost per quiet step. Slow on purpose: silence buys time, not a reset.")
                .defineInRange("wardenAggroDecay", 1, 0, 50);

        WARDEN_POI_FAR = BUILDER
                .comment("Point-of-interest distance at zero aggro: the Warden patrols far away.")
                .defineInRange("wardenPoiFar", 28.0D, 1.0D, 128.0D);

        WARDEN_POI_NEAR = BUILDER
                .comment("Point-of-interest distance at full aggro: it 'intuits' closer. Below wardenPoiFar.")
                .defineInRange("wardenPoiNear", 6.0D, 1.0D, 64.0D);

        WARDEN_FATIGUE_PER_HIT = BUILDER
                .comment("Fatigue added per hit the Warden takes. Fatigue is what exposes it.")
                .defineInRange("wardenFatiguePerHit", 10, 0, 100);

        WARDEN_FATIGUE_THRESHOLD_FULL = BUILDER
                .comment("Fatigue needed to tire the Warden at full health. High: hard to expose.")
                .defineInRange("wardenFatigueThresholdFull", 90, 1, 1000);

        WARDEN_FATIGUE_THRESHOLD_EMPTY = BUILDER
                .comment("Fatigue needed to tire it near death. Low: the weakness that wins the fight.")
                .defineInRange("wardenFatigueThresholdEmpty", 40, 1, 1000);

        WARDEN_EXPOSED_TICKS = BUILDER
                .comment("Ticks the Warden stays exposed when it tires (70 = 3.5 seconds).")
                .defineInRange("wardenExposedTicks", 70, 0, 400);

        WARDEN_SUMMON_MIN = BUILDER
                .comment("Minimum ticks between infested critters. Random between min and max.")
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
                .comment("Distance (blocks) from which 'far' attack weights are used. The unpredictability knob.")
                .defineInRange("wardenFarRange", 8.0D, 1.0D, 32.0D);

        WARDEN_ATTACK_COOLDOWN_FULL = BUILDER
                .comment("Ticks the Warden rests between attacks at full health (70 = 3.5 s).",
                        "The rest drops to wardenAttackCooldownLow as its health falls.")
                .defineInRange("wardenAttackCooldownFull", 70, 0, 600);

        WARDEN_ATTACK_COOLDOWN_LOW = BUILDER
                .comment("Ticks of rest between attacks when the Warden is nearly dead (35).",
                        "Never above wardenAttackCooldownFull.")
                .defineInRange("wardenAttackCooldownLow", 35, 0, 600);

        WARDEN_TENDRIL_DAMAGE = BUILDER
                .comment("Damage of each sculk tendril. A normal mob attack: armour and the guard",
                        "apply. The tendril is low, so it can be jumped over.")
                .defineInRange("wardenTendrilDamage", 7.8D, 0.0D, 100.0D);

        WARDEN_CLAW_LEAP_DAMAGE = BUILDER
                .comment("Damage of the landing slash of the claw leap (12).")
                .defineInRange("wardenClawLeapDamage", 15.6D, 0.0D, 100.0D);

        WARDEN_STOMP_DAMAGE = BUILDER
                .comment("Damage of the seismic stomp at the centre; it falls off with distance.")
                .defineInRange("wardenStompDamage", 8.58D, 0.0D, 100.0D);

        WARDEN_CHARGE_DAMAGE = BUILDER
                .comment("Damage of the charge when it lands (6). Low on purpose: the charge is a",
                        "ram, and its cost is the exhaustion afterwards.")
                .defineInRange("wardenChargeDamage", 11.7D, 0.0D, 100.0D);

        WARDEN_LANCE_DAMAGE = BUILDER
                .comment("Damage the sonic lance deals when the hypnosis takes hold. Small on",
                        "purpose: the cost of the mind control is the seconds you spend walking.")
                .defineInRange("wardenLanceDamage", 3.9D, 0.0D, 100.0D);

        WARDEN_VOMIT_DAMAGE = BUILDER
                .comment("Damage of a sculk gob on impact. ONE hit per explosion: the seven",
                        "tendrils it sprouts are decoration and the vanilla damage grace stops",
                        "the rest of the volley from stacking on the same body.")
                .defineInRange("wardenVomitDamage", 11.7D, 0.0D, 100.0D);

        WARDEN_PROJECTILE_RESISTANCE = BUILDER
                .comment("Fraction of a projectile's damage the Warden ignores (0.5 = half).",
                        "Covers arrows, bolts, tridents, thrown potions and every other",
                        "projectile. The arcabuz deals melee-type damage, so it is unaffected.")
                .defineInRange("wardenProjectileResistance", 0.5D, 0.0D, 1.0D);

        WARDEN_ENGAGE_MIN = BUILDER
                .comment("Global floor for every attack's distance window (0 = the attack's own).")
                .defineInRange("wardenEngageMin", 0.0D, 0.0D, 64.0D);

        WARDEN_ENGAGE_MAX = BUILDER
                .comment("Global ceiling: past this the Warden closes in instead of attacking air.")
                .defineInRange("wardenEngageMax", 32.0D, 1.0D, 64.0D);

        WARDEN_INFECT_TRAIL = BUILDER
                .comment("The Warden corrupts the natural ground it walks over into sculk.")
                .define("wardenInfectTrail", true);

        WARDEN_INFECT_MOBS = BUILDER
                .comment("The Warden converts nearby hostile mobs into infested ones. A converted",
                        "Sculk Creeper explodes without breaking blocks and seeds sculk.")
                .define("wardenInfectMobs", true);

        WARDEN_INFECT_MOBS_RADIUS = BUILDER
                .comment("Blocks around the Warden scanned for hostile mobs to convert.")
                .defineInRange("wardenInfectMobsRadius", 16.0D, 1.0D, 64.0D);

        WARDEN_INFECT_MOBS_INTERVAL = BUILDER
                .comment("Ticks between conversion attempts; one mob per attempt.")
                .defineInRange("wardenInfectMobsInterval", 100, 1, 600);

        WARDEN_AGGRO_RANGE = BUILDER
                .comment("Sustain range: while the aggroed type stays within this many blocks,",
                        "the Warden does not calm down.")
                .defineInRange("wardenAggroRange", 50.0D, 1.0D, 128.0D);

        WARDEN_AGGRO_CALM_TICKS = BUILDER
                .comment("Grace in ticks before an aggro bleeds out once its type is gone",
                        "(60 = 3 s); coming close or making noise resets it.")
                .defineInRange("wardenAggroCalmTicks", 60, 0, 12000);

        WARDEN_AGGRO_EVADE_TICKS = BUILDER
                .comment("Hard cap in ticks of continuous evasion before player aggro drops",
                        "(2400 = 2 min).")
                .defineInRange("wardenAggroEvadeTicks", 2400, 0, 24000);

        WARDEN_AGGRO_PER_NOISE = BUILDER
                .comment("Aggro a moving player feeds the Warden per second; standing still feeds",
                        "nothing.")
                .defineInRange("wardenAggroPerNoise", 3, 0, 50);

        WARDEN_MIND_TICKS = BUILDER
                .comment("Ticks the sonic beam's mind control lasts (100 = 5 s); damage or a parry",
                        "breaks it early. 0 turns the control off.")
                .defineInRange("wardenMindTicks", 100, 0, 600);

        WARDEN_MIND_SLOWNESS = BUILDER
                .comment("Slowness amplifier the Warden suffers while controlling someone (3 = IV).")
                .defineInRange("wardenMindSlowness", 3, 0, 6);

        WARDEN_BOSS_CLEAR_TICKS = BUILDER
                .comment("Ticks with no living player in range before the boss fight resets",
                        "(200 = 10 s). 0 keeps it open forever.")
                .defineInRange("wardenBossClearTicks", 200, 0, 1200);

        WARDEN_DIG_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown between digs to an unreachable target (360 = 18 s).")
                .defineInRange("wardenDigCooldownTicks", 360, 0, 2400);

        WARDEN_DIG_RADIUS = BUILDER
                .comment("How many blocks from the frozen target position the Warden may emerge.")
                .defineInRange("wardenDigRadius", 4.0D, 1.0D, 8.0D);

        WARDEN_DIG_MAX = BUILDER
                .comment("Hard ceiling, in blocks, for ANY dig; past it the player is let go (40).")
                .defineInRange("wardenDigMaxBlocks", 40.0D, 1.0D, 128.0D);

        WARDEN_CHASE_DIG_MIN = BUILDER
                .comment("Distance at which a fleeing player starts the chase dig (24).")
                .defineInRange("wardenChaseDigMinBlocks", 24.0D, 1.0D, 64.0D);

        WARDEN_CHASE_DIG_COOLDOWN = BUILDER
                .comment("Cooldown of the chase dig (1200 = 60 s).")
                .defineInRange("wardenChaseDigCooldownTicks", 1200, 0, 7200);

        BOSS_TARGET_RADIUS = BUILDER
                .comment("Radius of the shared threat scan (48).")
                .defineInRange("bossTargetRadius", 48.0D, 1.0D, 128.0D);

        BOSS_TARGET_RANGE = BUILDER
                .comment("A target farther than this stops being valid (64).")
                .defineInRange("bossTargetRange", 64.0D, 1.0D, 128.0D);

        BOSS_SCAN_INTERVAL = BUILDER
                .comment("Ticks between threat scans (20).")
                .defineInRange("bossScanInterval", 20, 1, 200);

        BOSS_THREAT_DECAY = BUILDER
                .comment("Threat lost per scan once the grace is over (2).")
                .defineInRange("bossThreatDecay", 2, 0, 100);

        BOSS_THREAT_EXPIRY = BUILDER
                .comment("Ticks without being seen before an entry is pruned (300).")
                .defineInRange("bossThreatExpiry", 300, 0, 2400);

        BOSS_LOCK_MIN = BUILDER
                .comment("Minimum target lock in ticks (20 = 1 s).")
                .defineInRange("bossLockMinTicks", 20, 1, 1200);

        BOSS_LOCK_MAX = BUILDER
                .comment("Maximum target lock in ticks (60 = 3 s).")
                .defineInRange("bossLockMaxTicks", 60, 1, 2400);

        BOSS_SWITCH_MARGIN = BUILDER
                .comment("Fraction a challenger must beat the current target by (0.20).")
                .defineInRange("bossSwitchMargin", 0.20D, 0.0D, 2.0D);

        BOSS_SWITCH_FLOOR = BUILDER
                .comment("Extra points a challenger must beat the current target by (5).")
                .defineInRange("bossSwitchFloor", 5.0D, 0.0D, 100.0D);

        BOSS_JITTER_POINTS = BUILDER
                .comment("Score noise in points per second (4).")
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
                .comment("Flat threat per pet hit (4).")
                .defineInRange("bossPetHitThreat", 4, 0, 100);

        BOSS_PET_OWNER_SHARE = BUILDER
                .comment("Fraction of a pet's threat that also goes to its owner (0.5).")
                .defineInRange("bossPetOwnerShare", 0.5D, 0.0D, 1.0D);

        BOSS_NOISE_THREAT = BUILDER
                .comment("Threat per noisy player per scan (3).")
                .defineInRange("bossNoiseThreat", 3, 0, 100);

        WARDEN_ABILITY_PENETRATION = BUILDER
                .comment("Percent of the armour/resistance cut a Warden ability ignores (30).")
                .defineInRange("wardenAbilityArmorPenetration", 30.0D, 0.0D, 100.0D);

        WARDEN_MELEE_PENETRATION = BUILDER
                .comment("Percent the basic maul ignores (80).")
                .defineInRange("wardenMeleeArmorPenetration", 80.0D, 0.0D, 100.0D);

        WARDEN_MELEE_DAMAGE = BUILDER
                .comment("Damage of the basic maul that replaces vanilla's melee (14).")
                .defineInRange("wardenMeleeDamage", 28.44D, 0.0D, 100.0D);

        WARDEN_MELEE_COOLDOWN = BUILDER
                .comment("Ticks between basic mauls (20 = one per second).")
                .defineInRange("wardenMeleeCooldownTicks", 20, 1, 200);

        WARDEN_FLEE_RADIUS = BUILDER
                .comment("Non-infested mobs flee the Warden inside this radius (0 = off).")
                .defineInRange("wardenFleeRadius", 16.0D, 0.0D, 64.0D);

        WARDEN_FLEE_INTERVAL = BUILDER
                .comment("Ticks between flee orders (20).")
                .defineInRange("wardenFleeInterval", 20, 1, 200);

        WARDEN_SPEED = BUILDER
                .comment("Movement speed while the Warden is still hiding (phase 1). Vanilla is",
                        "0.30; 0.2496 is +30% over the old 0.192, still below a walking player so",
                        "distance is created by walking.")
                .defineInRange("wardenSpeed", 0.2496D, 0.05D, 0.40D);

        WARDEN_BOSS_SPEED = BUILDER
                .comment("Movement speed once the boss fight is open (phase 2): 0.2704, +30% over",
                        "the old 0.208, still just under a walking player.")
                .defineInRange("wardenBossSpeed", 0.2704D, 0.05D, 0.40D);

        WARDEN_AGGRO_PRESS = BUILDER
                .comment("Radius in which simply being there keeps the aggro grace refreshed.",
                        "Outside it only noise and damage hold the meter.")
                .defineInRange("wardenAggroPress", 12.0D, 0.0D, 64.0D);
        WARDEN_HORDE_DAMAGE = BUILDER
                .comment("Damage of the horde shout to bodies standing very close (8).")
                .defineInRange("wardenHordeDamage", 10.4D, 0.0D, 100.0D);

        WARDEN_HORDE_EXHAUST_TICKS = BUILDER
                .comment("Ticks the Warden stays exhausted after the shout (100 = 5 s): no",
                        "attacks, no counterattack and barely walking. That is the window.")
                .defineInRange("wardenHordeExhaustTicks", 100, 0, 600);

        DEBUG = BUILDER
                .comment("Gameplay trace lines: [guardia] per blocked hit, [curar] per heal,",
                        "[pala] per orb, [carga] per cancelled charge, [frenzy] per stack milestone.",
                        "Off by default; these were playtest instrumentation that logged on the",
                        "combat path every time it ran. Turn on to diagnose, off to play.")
                .define("debug", false);

        SPEC = BUILDER.build();
    }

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

    /** Los dos numeros del martillo. Ver el gemelo compartido para el porque. */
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
     * El Warden reworkeado, en un valor solo. Ver el gemelo compartido.
     *
     * <p>Apagado tambien quiere decir vanilla en los numeros; el default antes de cargar la config
     * es {@link WardenTuning#DESIGN}. (o_o)</p>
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

    /** El target compartido: una sola lectura para todos los jefes. (o_o) */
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

    public static com.cortes.combat.net.ServerSettings settings() {
        return settings(null);
    }

    public static com.cortes.combat.net.ServerSettings settings(Level level) {
        return new com.cortes.combat.net.ServerSettings(ModGameRules.combatRework(level), particles(),
                warhammerTuning());
    }

    /** Si las trazas de gameplay estan encendidas. Off antes de que la config cargue. */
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
