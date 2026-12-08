package com.cortes.combat.config;

import com.cortes.combat.attack.WarhammerTuning;
import com.cortes.combat.ranged.BowTuning;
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

    /** Ticks to drink any liquid. */
    public static final ForgeConfigSpec.IntValue DRINK_TICKS;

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

    /** Velocidad de la flecha, porcentaje de la de vanilla (125 = x1.25). */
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

    /** Las trazas de gameplay. Apagadas por defecto: ver la nota del gemelo compartido. */
    public static final ForgeConfigSpec.BooleanValue DEBUG;

    static {
        HEAL_INTERVAL = BUILDER
                .comment("Ticks between one point of natural healing. Vanilla uses 80 (4 seconds);",
                        "this mod uses 40 (2 seconds). Lower is faster healing.")
                .defineInRange("healInterval", 40, 1, 400);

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
                .comment("Ticks for the food clock to return one food point. It also paces",
                        "starvation. Vanilla has no food regeneration at all and starves every",
                        "80 ticks. This mod uses 80 (4 seconds). The most important number to",
                        "tune in the mod: fast makes food decoration, slow makes fighting a",
                        "dead end.")
                .defineInRange("foodRegenInterval", 80, 1, 1200);

        DRINK_TICKS = BUILDER
                .comment("Ticks to drink a liquid: stews, honey, milk and potions. Vanilla drinks",
                        "for 32 ticks; this mod proposes 20 so drinking is usable mid-fight.")
                .defineInRange("drinkTicks", DEFAULT_DRINK_TICKS, 1, 64);

        SURVIVAL_REWORK = BUILDER
                .comment("Master toggle for the survival rework: exhaustion removed, food regenerates,",
                        "healing spends food. Off reverts to vanilla hunger and exhaustion.",
                        "",
                        "NOTE: this is now ALSO controlled per-world by the gamerule",
                        "      'doCortesReworkFood' (/gamerule doCortesReworkFood false).",
                        "      The gamerule wins when a world is loaded; this key is the default for",
                        "      new worlds and the fallback when no world is loaded.",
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
                .comment("Arrow speed at full draw, as a percentage of vanilla (125 = x1.25).",
                        "Faster means flatter: less drop and less time in the air.")
                .defineInRange("bowArrowSpeed", 125.0D, 50.0D, 250.0D);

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
                .defineInRange("crossbowBoltSpeed", 2.7D, 0.5D, 6.0D);

        CROSSBOW_BOLT_DAMAGE = BUILDER
                .comment("Bolt damage at point blank (vanilla 6.3, the bow 6.0).",
                        "This is the FINAL damage: the code divides out the speed factor, so",
                        "8.7 here is 8.7 even with the bolt flying at 2.7.")
                .defineInRange("crossbowBoltDamage", 8.7D, 1.0D, 30.0D);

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
                MIN_FOOD_TO_HEAL.get(), FOOD_REGEN_INTERVAL.get());
    }

    /** Ticks to drink, or the default when no world has loaded the config yet. */
    public static int drinkTicks() {
        return SPEC.isLoaded() ? DRINK_TICKS.get() : DEFAULT_DRINK_TICKS;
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

    /** Los valores que el cliente necesita. Ver el gemelo compartido. */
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
