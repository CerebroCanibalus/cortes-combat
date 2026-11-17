package com.cortes.combat.weaponpack;

import com.cortes.combat.balance.BalanceYaml;
import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.AutoProfile;
import com.cortes.combat.item.WeaponTables;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * El texto de un {@code auto-<modid>.yaml}, <b>sin un solo tipo de Minecraft</b>.
 *
 * <p><b>Clase separada de {@code AutoPackGenerator} por una razon medida, no por gusto:</b> el
 * generador importa {@code Item}, {@code ItemStack}, {@code BuiltInRegistries} e
 * {@code ItemTags}, asi que la JVM que corre los tests no puede cargarlo
 * ({@code NoClassDefFoundError} desde la primera linea del test). La verificacion de bytecode
 * resuelve los tipos de los cuerpos y no hay forma de pedirle que no -- asi que el cuerpo puro
 * vive aca y el adaptador al juego se queda con el escaneo.</p>
 *
 * <p>Las reglas del formato, y cada una tiene su razon en la ronda que lo escribio:</p>
 *
 * <ol>
 *   <li><b>Secciones por arquetipo, ids alfabeticos adentro</b> -- el archivo se lee de arriba
 *       abajo cuando alguien lo corrige, y una lista barajada por orden de registro se lee una
 *       vez y no se toca mas.</li>
 *   <li><b>El tier va como comentario</b>, no como numero: el dano del arma ajena ya escala
 *       por material en su propio mod, y la carga escala en el codigo
 *       ({@code AutoProfile.tieredCharge*}). Lo que el comentario da es la respuesta a
 *       "cual linea toco" sin mentir sobre el mecanismo.</li>
 *   <li><b>La espada larga es la unica con {@code reach}</b> -- es consenso de escritorio, no
 *       un dato del juego, y vive en el archivo para que el usuario lo pueda cambiar. (⌒‿⌒)</li>
 * </ol>
 */
public final class AutoPackYaml {

    private AutoPackYaml() {
    }

    /**
     * Version del formato y de las reglas de deteccion.
     *
     * <p><b>Existe para que una instalacion vieja reciba las reglas nuevas.</b> El generador
     * nunca pisa un archivo que existe -- es del usuario --, asi que sin un marcador de version
     * las armas que el clasificador aprendio a detectar despues (los tags comunes, las lanzas,
     * las dagas ajenas) se quedaban sin linea para siempre en todas las partidas ya creadas. Ese
     * es literalmente el reporte "solo la mitad de Simply Swords tiene stats": metadatos viejos
     * con un clasificador nuevo. (μ_μ)</p>
     */
    public static final int GENERATOR_VERSION = 3;

    /** El prefijo de los archivos que escribe este mod, y que no cuentan como cobertura. */
    public static final String AUTO_PREFIX = "auto-";

    /**
     * A foreign weapon detected, ready for the YAML.
     *
     * @param damage what the item brings, in points, the same unit the tooltip uses. It is
     *               written as a comment and not as a field: see {@link #of}.
     * @param speed what the item brings, in attacks per second
     */
    public record Detected(String id, String archetype, Float longReach, AutoProfile.OreTier tier,
                           Float damage, Float speed) {

        /**
         * The constructor without the numbers the item brings.
         *
         * <p>A detected weapon without a damage is one whose damage nobody read: the file says
         * "?" and says so, instead of pretending it knows.</p>
         */
        public Detected(String id, String archetype, Float longReach, AutoProfile.OreTier tier) {
            this(id, archetype, longReach, tier, null, null);
        }
    }

    /** El orden de las secciones: el mismo de la portada de arquetipos. */
    private static final List<String> ORDER = List.of("dagger", "sword", "rapier", "sabre",
            "spear", "polearm", "hammer", "mace", "axe");

    /** El titulo de la seccion, en uso: el nombre del arquetipo y el espanol al lado. */
    private static final Map<String, String> SPANISH = Map.of(
            "dagger", "dagas",
            "sword", "espadas",
            "rapier", "roperas",
            "sabre", "sables",
            "hammer", "martillos",
            "mace", "mazas",
            "spear", "lanzas",
            "polearm", "alabardas",
            "axe", "hachas");

    /**
     * El texto del YAML, ordenado: secciones por arquetipo (en el orden de la portada), ids
     * alfabeticos adentro, el tier anotado en cada linea.
     */
    public static String of(String modid, List<Detected> weapons) {
        List<Detected> sorted = new ArrayList<>(weapons);
        sorted.sort(Comparator
                .comparing((Detected d) -> order(d.archetype()))
                .thenComparing(Detected::id));

        StringBuilder out = new StringBuilder();
        out.append("# ================================================================\n");
        out.append("#  AUTOGENERADO POR CORTES COMBAT  /  AUTO-GENERATED BY CORTES COMBAT\n");
        out.append("#  mod: ").append(modid).append("\n");
        out.append("#  generator: ").append(GENERATOR_VERSION).append("\n");
        out.append("# ================================================================\n");
        out.append("#  ESTE ARCHIVO ES TUYO / THIS FILE IS YOURS:\n");
        out.append("#   - Cada linea se corrige o se borra aca; despues /cc reload.\n");
        out.append("#   - Borrar el archivo entero lo regenera en el proximo arranque\n");
        out.append("#     (Each line is fixed or deleted here, then /cc reload. Deleting\n");
        out.append("#     the whole file regenerates it on the next start.)\n");
        out.append("#   - Si el mod actualiza sus reglas, el archivo VIEJO se guarda como\n");
        out.append("#     <archivo>.bak y se escribe uno nuevo: tus ediciones quedan ahi.\n");
        out.append("#     (When this mod updates its rules, the OLD file is kept as\n");
        out.append("#     <file>.bak and a new one is written: your edits live there.)\n");
        out.append("#  REGLAS / RULES:\n");
        out.append("#   - el DANO y la VELOCIDAD se declaran, con nuestro rebalance ya\n");
        out.append("#     aplicado: el archivo es para que el jugador cambie numeros\n");
        out.append("#     (damage and attack speed ARE declared, with our rebalance already\n");
        out.append("#     applied: the file is there so the player changes numbers)\n");
        out.append("#   - la CARGA ya trae el tier aplicado: el mejor material carga\n");
        out.append("#     antes, y eso queda escrito (the charge already has the tier in it)\n");
        out.append("#   - el tier anotado escala la CARGA en el codigo: mejor material =\n");
        out.append("#     carga completa antes y con mas bonus (the tier scales CHARGE in\n");
        out.append("#     code: better material = faster full charge and a bigger bonus)\n");
        out.append("#   - arquetipo equivocado: cambia el NOMBRE aca mismo (wrong archetype:\n");
        out.append("#     change the archetype NAME right here)\n");
        out.append("#   - spear usa el sistema del tridente (spear rides the trident system)\n");
        out.append("# ================================================================\n\n");
        out.append("version: 1\n\nweapons:\n");

        String current = null;
        for (Detected d : sorted) {
            if (!d.archetype().equals(current)) {
                current = d.archetype();
                out.append("\n  # ---- ").append(current);
                out.append(" (").append(SPANISH.getOrDefault(current, current));
                out.append(") ----\n");
            }
            out.append("  - match: { id: ").append(d.id()).append(" }   # tier: ");
            out.append(d.tier().name()).append('\n');
            out.append("    archetype: ").append(d.archetype()).append('\n');
            appendStats(out, d);
            if (d.longReach() != null) {
                out.append("    reach: { distance: ").append(d.longReach()).append(" }\n");
            }
        }
        return out.toString();
    }

    /**
     * The numbers of the weapon, written down so the player can change them.
     *
     * <p><b>The charge is written with the tier already applied.</b> The tier scales the charge
     * of a foreign weapon in code, and a pack that declares the charge says "this is the
     * number" -- so a file that wrote the unscaled number would quietly switch the tier
     * scaling off for six hundred weapons. The file has to say the number the game ends up
     * using.</p>
     *
     * <p><b>The damage and the speed are written as comments and not as fields.</b> They are
     * the other mod's balance, and declaring them would undo our rebalance of the vanilla
     * swords: the pack wins over the rebalance, so a file with the item's original damage
     * would give back the point we took off. The player still sees the numbers, which is what
     * the file is for.</p>
     */
    private static void appendStats(StringBuilder out, Detected d) {
        ArchetypeSpec archetype = ArchetypeSpec.builtins().get(d.archetype());
        if (archetype == null || archetype.profile() == null) {
            return;
        }
        WeaponProfile profile = archetype.profile();
        ReachProfile reach = WeaponTables.reach(profile);
        KnockbackProfile knockback = WeaponTables.knockback(profile);
        ChargeProfile charge = WeaponTables.charge(profile);
        out.append("    # ").append(d.id()).append(": dano ")
                .append(d.damage() != null ? BalanceYaml.num(d.damage()) : "?")
                .append(", velocidad ")
                .append(d.speed() != null ? BalanceYaml.num(d.speed()) : "?")
                .append(" -- declarados abajo (el dano ya con nuestro rebalance)\n");
        if (reach != null && d.longReach() == null) {
            // **Una sola clave `reach` por entrada.** La espada larga lleva la suya y el
            // arquetipo escribiria la de su molde: dos claves iguales en la misma entrada son
            // una duplicada, y un parser estricto la rechaza (el nuestro la tolera y se queda
            // con la ultima, que es exactamente el tipo de cosa que funciona en tu maquina y
            // falla en la del otro).
            out.append("    reach: { distance: ").append(BalanceYaml.num(reach.distance()))
                    .append(" }\n");
            out.append("    cone: { horizontal: ").append(BalanceYaml.num(reach.horizontalAngle()))
                    .append(", vertical: ").append(BalanceYaml.num(reach.verticalAngle()))
                    .append(" }\n");
        }
        out.append("    stats:\n");
        if (d.damage() != null) {
            // **El dano y la velocidad SI se declaran, por pedido del General.** El archivo
            // automatico es para que el jugador cambie numeros, y el dano es el numero que
            // mas se toca. Lo que se escribe es el dano CON NUESTRO REBALANCE YA APLICADO
            // (ver AutoPackGenerator#rebalancedDamage): declarar el dano original le
            // devolveria el punto a las espadas ajenas, porque el pack le gana al rebalance.
            out.append("      damage_points: ").append(BalanceYaml.num(d.damage())).append('\n');
        }
        if (d.speed() != null) {
            out.append("      attack_speed: ").append(BalanceYaml.num(d.speed())).append('\n');
        }
        if (charge != null && charge.canCharge()) {
            out.append("      charge: { can_charge: true, bonus: ")
                    .append(BalanceYaml.num(AutoProfile.tieredChargeBonus(charge.bonus(), d.tier())))
                    .append(", full_charge_ticks: ")
                    .append(AutoProfile.tieredChargeTicks(charge.fullChargeTicks(), d.tier()))
                    .append(" }\n");
        } else {
            out.append("      charge: { can_charge: false }\n");
        }
        if (knockback != null) {
            out.append("      knockback: { horizontal: ")
                    .append(BalanceYaml.num(knockback.horizontal()))
                    .append(", vertical: ").append(BalanceYaml.num(knockback.vertical()))
                    .append(" }\n");
        }
        SpecialType special = archetype.special();
        if (special != null && special != SpecialType.NONE) {
            out.append("    special: ").append(special.id()).append('\n');
        }
    }

    private static int order(String archetype) {
        int index = ORDER.indexOf(archetype);
        return index < 0 ? Integer.MAX_VALUE : index;
    }

    /** El orden de las secciones, para el test que lo camina. */
    static List<String> order() {
        return ORDER;
    }

    /**
     * Si el archivo lo escribio la version actual del generador.
     *
     * <p><b>Vive aca y no en {@code AutoPackGenerator} por la razon de siempre</b>: el generador
     * importa tipos de Minecraft y esta JVM no puede cargarlo, asi que una regla que decide si
     * un archivo del usuario se reescribe o se respeta no puede vivir ahi -- quedaria sin test.
     * Esta version solo abre un archivo de texto. (⌒‿⌒)</p>
     *
     * <p>Se lee el encabezado y no el YAML entero: el marcador es una linea de comentario que el
     * loader ignora, y buscar el numero en el texto completo encontraria un {@code # tier:} con
     * el mismo digito.</p>
     */
    public static boolean isCurrent(java.nio.file.Path file) {
        try (var lines = java.nio.file.Files.lines(file, java.nio.charset.StandardCharsets.UTF_8)) {
            return lines.limit(12)
                    .filter(line -> line.startsWith("#  generator:"))
                    .map(line -> line.substring("#  generator:".length()).trim())
                    .mapToInt(Integer::parseInt)
                    .anyMatch(version -> version >= GENERATOR_VERSION);
        } catch (Exception unreadable) {
            // Un archivo que no se puede leer no puede probar que es actual: se respalda.
            return false;
        }
    }

    /**
     * Si un pack lo escribió este mod y no una persona.
     *
     * <p><b>El generador necesita esta pregunta para no abstenerse de su propia salida.</b> La
     * regla "un item ya contestado no genera línea" es correcta para los packs del usuario y
     * catastrófica para los {@code auto-*.yaml}: al regenerar, el store todavía tiene la versión
     * vieja cargada y todos los items aparecen contestados -- medido, un pack de ~170 entradas
     * quedó en 1. (μ_μ)</p>
     */
    public static boolean isAutoGenerated(String origin) {
        return origin != null && origin.toLowerCase().startsWith(AUTO_PREFIX);
    }
}
