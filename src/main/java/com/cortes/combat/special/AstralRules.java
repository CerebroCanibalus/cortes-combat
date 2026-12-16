package com.cortes.combat.special;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Las reglas puras del Colimador y del Residuo Astral: numeros, plazos y geometria sin un solo
 * tipo de Minecraft, para que se puedan probar en JVM pelada. (o_o)
 *
 * <p><b>Todo lo que decide el arma vive aca y no en el handler.</b> El handler tiene el mundo y
 * las entidades; este archivo tiene las cuentas, que es la mitad que un test puede morder sin
 * levantar el juego. (^_^)</p>
 */
public final class AstralRules {

    // ------------------------------------------------------------ Desfase Astral

    /** Cinco niveles: del 10% al 50% de dano extra recibido. (o_o) */
    public static final int MAX_LEVEL = 5;

    /** El amplifier del tope, porque el nivel uno es amplifier cero. (o_o) */
    public static final int MAX_AMPLIFIER = MAX_LEVEL - 1;

    /** Cada nivel suma diez puntos porcentuales al dano que el cuerpo recibe. (o_o) */
    public static final float BONUS_PER_LEVEL = 0.10F;

    /** Cinco segundos de efecto por defecto. (o_o) */
    public static final int EFFECT_TICKS = 100;

    /** El rayo sube un nivel cada 2 segundos sobre la misma entidad. (o_o) */
    public static final int PROMOTE_TICKS = 40;

    /** Deriva: cada nivel adelanta la subida diez ticks. (o_o) */
    public static final int DERIVA_STEP_TICKS = 10;

    /** Piso de la subida: no baja de un segundo. (o_o) */
    public static final int DERIVA_MIN_TICKS = 20;

    public static final int DERIVA_MAX_LEVEL = 2;

    /** Tick entre golpe y golpe de las capas que colapsan cuando el efecto se apaga. (o_o) */
    public static final int COLLAPSE_INTERVAL_TICKS = 3;

    /**
     * Las capas que golpean al apagarse el efecto: una por nivel, con el piso y el tope. (o_o)
     */
    public static int collapseLayers(int amplifier) {
        return Math.max(1, Math.min(MAX_LEVEL, amplifier + 1));
    }

    /**
     * La parte amplificada de un golpe: diez puntos por nivel, sobre lo que ya paso armadura. (o_o)
     * No se cobra en el momento: se acumula y se cobra al final, en una capa por nivel. (^_^)
     */
    public static double amplifiedShare(float damage, int layers) {
        if (damage <= 0.0F || layers <= 0) {
            return 0.0D;
        }
        return damage * BONUS_PER_LEVEL * Math.min(MAX_LEVEL, layers);
    }

    // ------------------------------------------------------------ La lente

    /** Ochocientos usos: cuarenta segundos a rampa maxima. (o_o) */
    public static final int LENS_USES = 800;

    public static final int IGNITE_TICKS = 20;

    public static final int RAMP_TICKS = 40;

    /** Pulido: cada nivel ahorra un cuarto del gasto de lente. (o_o) */
    public static final float PULIDO_STEP = 0.25F;

    public static final int PULIDO_MAX_LEVEL = 2;

    /** Cada cuantos ticks de haz se mina la cruz: rapido pero no un agujero por tick. (o_o) */
    public static final int MINE_INTERVAL_TICKS = 2;

    /** Cada cuantos ticks de haz se manda un impulso de temblor de camara. (o_o) */
    public static final int SHAKE_EVERY_TICKS = 6;

    /**
     * Probabilidad de que un bloque roto deje un Residuo Astral, y <b>el residuo no ocupa la
     * celda rota: aparece alrededor de la cruz</b>. Es baja a proposito: la cruz se rompe cada dos
     * ticks y con una probabilidad alta el mundo se llenaba de residuo. (o_o)
     */
    public static float residueBlockChance() {
        return 0.05F;
    }

    // ------------------------------------------------------------ El haz

    /** Alcance base del haz, en bloques. (o_o) */
    public static final double BEAM_RANGE = 24.0D;

    /** Horizonte: cada nivel suma seis bloques al alcance. (o_o) */
    public static final double HORIZONTE_STEP = 6.0D;

    public static final int HORIZONTE_MAX_LEVEL = 2;

    /** Cascada: nivel uno agrega diagonales, nivel dos abre una capa mas. (o_o) */
    public static final int CASCADA_MAX_LEVEL = 2;

    // ------------------------------------------------------------ El Residuo Astral

    /** Cuarenta segundos de vida. (o_o) */
    public static final int RESIDUE_LIFETIME_TICKS = 800;

    /** Un pulso cada dos segundos: veinte pulsos en toda su vida. (o_o) */
    public static final int RESIDUE_PULSE_TICKS = 40;

    public static final int RESIDUE_PULSES = RESIDUE_LIFETIME_TICKS / RESIDUE_PULSE_TICKS;

    /**
     * Probabilidad por pulso de romper un bloque vecino. (o_o)
     * Sube con candidatos reales y no con celdas de aire: con cinco por ciento y un sorteo a
     * ciegas en el cubo, el residuo se apagaba sin haber roto nada y no se notaba. (^_^)
     */
    public static final float RESIDUE_BREAK_CHANCE = 0.35F;

    public static final int RESIDUE_BREAK_RADIUS = 2;

    /** Probabilidad por pulso de criar un endermite. (o_o) */
    public static final float RESIDUE_ENDERMITE_CHANCE = 0.05F;

    public static final double RESIDUE_ENDERMITE_RADIUS = 8.0D;

    public static final int RESIDUE_ENDERMITE_MAX = 3;

    /** Dano cada diez segundos parado encima. (o_o) */
    public static final int RESIDUE_DAMAGE_TICKS = 200;

    public static final float RESIDUE_DAMAGE = 2.0F;

    /** Lo que dura la conmocion visual refrescada por tick al pisarlo. (o_o) */
    public static final int RESIDUE_CONFUSION_TICKS = 60;

    /** Camara lenta dentro del residuo: factor horizontal de velocidad. (o_o) */
    public static final double RESIDUE_SLOW_XZ = 0.45D;

    /** Camara lenta dentro del residuo: factor vertical; la gravedad sigue, el descenso es lento. (o_o) */
    public static final double RESIDUE_SLOW_Y = 0.12D;

    /**
     * El dano del Manyfold: totalmente hundido en dos capas de residuo, ignora armadura y mata
     * en el acto. (o_o)
     */
    public static final float MANYFOLD_DAMAGE = 1000.0F;

    /** Las dos capas de residuo que tienen que cubrir el cuerpo entero. (o_o) */
    public static final int MANYFOLD_LAYERS = 2;

    /**
     * Bloques que el rayo no convierte en residuo: cofres, menas, interactuables y maquinaria.
     * Se compara por el path del id, que es estable entre 1.20.1 y 1.21.1. (o_o)
     */
    private static final Set<String> SPECIAL_PATHS = Set.of(
            "crafting_table", "furnace", "blast_furnace", "smoker", "anvil", "chipped_anvil",
            "damaged_anvil", "grindstone", "stonecutter", "loom", "cartography_table",
            "smithing_table", "fletching_table", "composter", "note_block", "jukebox",
            "enchanting_table", "brewing_stand", "beacon", "lever", "redstone_wire", "repeater",
            "comparator", "observer", "piston", "sticky_piston", "dispenser", "dropper",
            "hopper", "daylight_detector", "target", "tripwire_hook", "tripwire", "redstone_lamp",
            "redstone_torch", "redstone_wall_torch", "rail", "powered_rail", "detector_rail",
            "activator_rail", "tnt", "bell", "spawner", "crafter", "trial_spawner", "campfire",
            "soul_campfire", "lectern", "chiseled_bookshelf", "decorated_pot", "end_portal_frame",
            "respawn_anchor", "chest", "trapped_chest", "ender_chest", "barrel",
            "shulker_box", "vault");

    private AstralRules() {
    }

    /**
     * El multiplicador de dano que el Desfase Astral le pone a un golpe entrante. (o_o)
     * Nivel uno recibe diez por ciento mas; el tope, cincuenta. (^_^)
     */
    public static float damageMultiplier(int amplifier) {
        int level = Math.max(0, Math.min(MAX_AMPLIFIER, amplifier)) + 1;
        return 1.0F + BONUS_PER_LEVEL * level;
    }

    /** Ticks entre subidas de nivel con el encantamiento Deriva en {@code derivaLevel}. (o_o) */
    public static int promoteTicks(int derivaLevel) {
        int level = Math.max(0, Math.min(DERIVA_MAX_LEVEL, derivaLevel));
        return Math.max(DERIVA_MIN_TICKS, PROMOTE_TICKS - DERIVA_STEP_TICKS * level);
    }

    /**
     * Si un efecto con {@code duration} ticks restantes ya toca subir de nivel. (o_o)
     * El plazo se mide contra los cinco segundos del efecto: cuando queda lo que falto,
     * sube y vuelve a cien. (^_^)
     */
    public static boolean promotes(int duration, int derivaLevel) {
        return duration <= EFFECT_TICKS - promoteTicks(derivaLevel);
    }

    /** El amplifier siguiente, con tope. (o_o) */
    public static int promotedAmplifier(int currentAmplifier) {
        return Math.min(MAX_AMPLIFIER, Math.max(0, currentAmplifier) + 1);
    }

    /**
     * Usos de lente gastados tras {@code elapsed} ticks de haz. (o_o)
     * La rampa es lineal en los primeros cuarenta ticks: medio uso por tick al arrancar y
     * uno entero a rampa plena. La integral da treinta usos en la rampa y luego uno por tick. (^_^)
     */
    public static double lensSpent(double elapsed) {
        if (elapsed <= 0.0D) {
            return 0.0D;
        }
        if (elapsed <= RAMP_TICKS) {
            // integral de 0.5 + 0.5 * (e / RAMP) de 0 a elapsed. (o_o)
            return 0.5D * elapsed + 0.25D * elapsed * elapsed / RAMP_TICKS;
        }
        double full = 0.5D * RAMP_TICKS + 0.25D * RAMP_TICKS;
        return full + (elapsed - RAMP_TICKS);
    }

    /** Usos enteros que se descuentan entre dos ticks de haz, con Pulido aplicado. (o_o) */
    public static int lensBurn(int prevElapsed, int elapsed, int pulidoLevel) {
        int level = Math.max(0, Math.min(PULIDO_MAX_LEVEL, pulidoLevel));
        double saving = 1.0D - PULIDO_STEP * level;
        int before = (int) Math.floor(lensSpent(Math.max(0, prevElapsed)) * saving);
        int after = (int) Math.floor(lensSpent(Math.max(0, elapsed)) * saving);
        return Math.max(0, after - before);
    }

    /** Alcance del haz con Horizonte. (o_o) */
    public static double beamRange(int horizonteLevel) {
        int level = Math.max(0, Math.min(HORIZONTE_MAX_LEVEL, horizonteLevel));
        return BEAM_RANGE + HORIZONTE_STEP * level;
    }

    /**
     * Las celdas de la cruz que el haz mina, como offsets desde el bloque golpeado. (o_o)
     * El plano es perpendicular a la cara: centro mas los cuatro cardinales de ese plano.
     * Cascada uno suma las cuatro diagonales; cascada dos agrega la cruz de una capa mas
     * adentro, en el sentido contrario a la normal. (^_^)
     */
    public static List<int[]> crossOffsets(int nx, int ny, int nz, int cascadaLevel) {
        int[] u = planeU(nx, ny, nz);
        int[] v = planeV(nx, ny, nz);
        List<int[]> out = new ArrayList<>();
        int base = cascadaLevel >= 2 ? 5 : 0;
        out.add(new int[]{0, 0, 0});
        add(out, u, 1);
        add(out, u, -1);
        add(out, v, 1);
        add(out, v, -1);
        if (cascadaLevel >= 1) {
            add2(out, u, v, 1, 1);
            add2(out, u, v, 1, -1);
            add2(out, u, v, -1, 1);
            add2(out, u, v, -1, -1);
        }
        for (int i = 0; i < base; i++) {
            int[] first = out.get(i);
            out.add(new int[]{first[0] - nx, first[1] - ny, first[2] - nz});
        }
        return out;
    }

    /**
     * Las celdas de la corona que rodea a la cruz, en el mismo plano de la cara. (o_o)
     *
     * <p><b>Son los vecinos de las celdas de la cruz que no son de la cruz.</b> Para la cruz de
     * cinco da las dieciseis celdas del anillo del 5x5 sin las esquinas exteriores; con Cascada la
     * corona sigue a la cruz mas ancha. El residuo se planta ahi, nunca en la celda rota. (^_^)</p>
     */
    public static List<int[]> ringOffsets(int nx, int ny, int nz, int cascadaLevel) {
        int[] u = planeU(nx, ny, nz);
        int[] v = planeV(nx, ny, nz);
        List<int[]> cross = crossOffsets(nx, ny, nz, cascadaLevel);
        Set<String> taken = new HashSet<>();
        for (int[] c : cross) {
            taken.add(c[0] + "," + c[1] + "," + c[2]);
        }
        List<int[]> out = new ArrayList<>();
        for (int[] c : cross) {
            int a = c[0] * u[0] + c[1] * u[1] + c[2] * u[2];
            int b = c[0] * v[0] + c[1] * v[1] + c[2] * v[2];
            for (int da = -1; da <= 1; da++) {
                for (int db = -1; db <= 1; db++) {
                    if (da == 0 && db == 0) {
                        continue;
                    }
                    int oa = a + da;
                    int ob = b + db;
                    int[] off = new int[]{
                            u[0] * oa + v[0] * ob,
                            u[1] * oa + v[1] * ob,
                            u[2] * oa + v[2] * ob};
                    String key = off[0] + "," + off[1] + "," + off[2];
                    if (taken.add(key)) {
                        out.add(off);
                    }
                }
            }
        }
        return out;
    }

    /** Primer eje del plano perpendicular a la cara. (o_o) */
    private static int[] planeU(int nx, int ny, int nz) {
        if (nx != 0) {
            return new int[]{0, 1, 0};
        }
        return new int[]{1, 0, 0};
    }

    /** Segundo eje del plano perpendicular a la cara. (o_o) */
    private static int[] planeV(int nx, int ny, int nz) {
        if (nz != 0) {
            return new int[]{0, 1, 0};
        }
        return new int[]{0, 0, 1};
    }

    private static void add(List<int[]> out, int[] axis, int sign) {
        out.add(new int[]{axis[0] * sign, axis[1] * sign, axis[2] * sign});
    }

    private static void add2(List<int[]> out, int[] a, int[] b, int sa, int sb) {
        out.add(new int[]{a[0] * sa + b[0] * sb, a[1] * sa + b[1] * sb,
                a[2] * sa + b[2] * sb});
    }

    /**
     * Si el path de un bloque lo vuelve especial para el rayo: no deja residuo sobre el. (o_o)
     * Las menas se reconocen por el sufijo {@code _ore}, ademas de la lista de interactuables
     * y maquinaria. (^_^)
     */
    public static boolean isSpecialBlockPath(String path) {
        if (path == null) {
            return false;
        }
        String p = path.toLowerCase(Locale.ROOT);
        if (p.endsWith("_ore") || p.equals("ancient_debris") || p.contains("amethyst_")) {
            return true;
        }
        if (SPECIAL_PATHS.contains(p)) {
            return true;
        }
        // Las familias interactuables que llevan prefijo de madera o color. (o_o)
        for (String suffix : SPECIAL_SUFFIXES) {
            if (p.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    /** Sufijos de interactuables que el juego nombra por color o madera. (o_o) */
    private static final String[] SPECIAL_SUFFIXES = {
            "_chest", "_shulker_box", "_bed", "_door", "_trapdoor", "_button",
            "_pressure_plate", "_fence_gate", "_banner", "_sign", "_hanging_sign"};
}
