package com.cortes.combat.survival;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * La tabla de comidas: <b>cuanto tarda cada una, cuanto bloquea despues, cuanto apila y que
 * efecto compensatorio da</b>. (o_o)
 *
 * <p>Pura a proposito: ids de item como texto y numeros, sin importar Minecraft, para que un test
 * de JVM pelada pueda afirmar los valores. El adaptador ({@code MealView}/{@code MealBuffs}) es
 * quien traduce el id a un item o un efecto de verdad. (o_o)</p>
 *
 * <p><b>Un solo curso decide todo</b> (ver {@code docs/supervivencia-design.md} §5): snack, normal,
 * plato o banquete fijan el tiempo de masticar (base 16/24/32/40 t, <b>+20 %</b> por el ajuste de
 * playtest del 2026-12-17: 19/29/38/48 t), el cooldown de {@code ItemCooldowns} tras comer (2 s /
 * 6 s / 10 s) y el tope de pila (24 / 16 / 6). Lo que no esta en la tabla (items de otros mods)
 * conserva su tiempo de masticar vanilla, no recibe cooldown y no se le toca la pila. (o_o)</p>
 */
public final class MealTable {

    /** Un efecto compensatorio de una comida especial: id de efecto, duracion y amplificador. (o_o) */
    public record Buff(String effect, int ticks, int amplifier) {
    }

    /**
     * El curso de una comida: lo que decide masticar, cooldown y tope de pila. (o_o)
     *
     * <p>Los numeros base (16/24/32/40 t) son los del diseno v2; el +20 % se aplica en
     * {@link #eatTicks()} con una sola constante, para que el ajuste sea un numero y no cuatro
     * ediciones a mano. (o_o)</p>
     */
    public enum Course {
        /** Bocado rapido: base 16 t -> 19 t, cooldown 2 s, pila 24. (o_o) */
        SNACK(16, 40, 24),
        /** Comida normal: base 24 t -> 29 t, cooldown 6 s, pila 16. (o_o) */
        NORMAL(24, 120, 16),
        /** Plato fuerte: base 32 t -> 38 t, cooldown 10 s, pila 6. (o_o) */
        PLATE(32, 200, 6),
        /** El banquete (guiso de conejo): base 40 t -> 48 t, cooldown 10 s, pila 6. (o_o) */
        FEAST(40, 200, 6);

        /** +20 % de tiempo de masticar sobre la base v2 (ajuste de playtest). (o_o) */
        private static final float EAT_BUMP = 1.20F;

        private final int baseEatTicks;
        private final int cooldownTicks;
        private final int stackLimit;

        Course(int baseEatTicks, int cooldownTicks, int stackLimit) {
            this.baseEatTicks = baseEatTicks;
            this.cooldownTicks = cooldownTicks;
            this.stackLimit = stackLimit;
        }

        /** Ticks de masticar de la comida, ya con el +20 %. (o_o) */
        public int eatTicks() {
            return Math.round(baseEatTicks * EAT_BUMP);
        }

        /** Ticks de cooldown de item tras comer: 2 s, 6 s o 10 s. (o_o) */
        public int cooldownTicks() {
            return cooldownTicks;
        }

        /** Tope de pila de la comida: 24, 16 o 6. (o_o) */
        public int stackLimit() {
            return stackLimit;
        }
    }

    /** Curso de cada comida vanilla; lo que no esta aca conserva su comportamiento vanilla. (o_o) */
    private static final Map<String, Course> COURSES = Map.ofEntries(
            // --- snacks: 19 t, cooldown 2 s, pila 24 (o_o)
            Map.entry("minecraft:dried_kelp", Course.SNACK),
            Map.entry("minecraft:potato", Course.SNACK),
            Map.entry("minecraft:beetroot", Course.SNACK),
            Map.entry("minecraft:tropical_fish", Course.SNACK),
            Map.entry("minecraft:cookie", Course.SNACK),
            Map.entry("minecraft:sweet_berries", Course.SNACK),
            Map.entry("minecraft:glow_berries", Course.SNACK),
            Map.entry("minecraft:melon_slice", Course.SNACK),
            Map.entry("minecraft:spider_eye", Course.SNACK),
            Map.entry("minecraft:poisonous_potato", Course.SNACK),
            Map.entry("minecraft:pufferfish", Course.SNACK),
            Map.entry("minecraft:rotten_flesh", Course.SNACK),
            Map.entry("minecraft:apple", Course.SNACK),
            Map.entry("minecraft:carrot", Course.SNACK),
            Map.entry("minecraft:chorus_fruit", Course.SNACK),
            Map.entry("minecraft:enchanted_golden_apple", Course.SNACK),
            // --- normales: 29 t, cooldown 6 s, pila 16 (o_o)
            Map.entry("minecraft:cod", Course.NORMAL),
            Map.entry("minecraft:salmon", Course.NORMAL),
            Map.entry("minecraft:mutton", Course.NORMAL),
            Map.entry("minecraft:chicken", Course.NORMAL),
            Map.entry("minecraft:beef", Course.NORMAL),
            Map.entry("minecraft:porkchop", Course.NORMAL),
            Map.entry("minecraft:rabbit", Course.NORMAL),
            Map.entry("minecraft:bread", Course.NORMAL),
            Map.entry("minecraft:baked_potato", Course.NORMAL),
            Map.entry("minecraft:cooked_cod", Course.NORMAL),
            Map.entry("minecraft:cooked_rabbit", Course.NORMAL),
            Map.entry("minecraft:cooked_chicken", Course.NORMAL),
            Map.entry("minecraft:golden_carrot", Course.NORMAL),
            // --- platos: 38 t, cooldown 10 s, pila 6 (o_o)
            Map.entry("minecraft:cooked_beef", Course.PLATE),
            Map.entry("minecraft:cooked_porkchop", Course.PLATE),
            Map.entry("minecraft:cooked_mutton", Course.PLATE),
            Map.entry("minecraft:cooked_salmon", Course.PLATE),
            Map.entry("minecraft:pumpkin_pie", Course.PLATE),
            Map.entry("minecraft:beetroot_soup", Course.PLATE),
            Map.entry("minecraft:mushroom_stew", Course.PLATE),
            Map.entry("minecraft:suspicious_stew", Course.PLATE),
            Map.entry("minecraft:golden_apple", Course.PLATE),
            // --- banquete: 48 t, cooldown 10 s, pila 6 (o_o)
            Map.entry("minecraft:rabbit_stew", Course.FEAST));

    /**
     * Comidas que no dan digestion: la manzana dorada encantada (consumible de combate) y la
     * botella ominosa (no es comida: da Mal Presagio). (o_o)
     */
    private static final Set<String> NO_DIGESTION = Set.of(
            "minecraft:enchanted_golden_apple",
            "minecraft:ominous_bottle");

    /**
     * Tag opcional para que otros mods o un pack saquen un consumible de la digestion, igual que
     * la encantada. (o_o)
     */
    public static final String NO_DIGESTION_TAG = "cortescombat:no_digestion";

    /** La pocion y los liquidos que se beben, para el lector de duracion. (o_o) */
    private static final String POTION = "minecraft:potion";
    private static final String HONEY = "minecraft:honey_bottle";
    private static final String MILK = "minecraft:milk_bucket";

    /** Cooldown de item tras beber una pocion: 3 s. (o_o) */
    public static final int POTION_COOLDOWN_TICKS = 60;

    /** Efectos compensatorios por id de comida (docs/supervivencia-design.md §5.6). (o_o) */
    private static final Map<String, List<Buff>> BUFFS = Map.of(
            "minecraft:golden_carrot", List.of(
                    new Buff("minecraft:night_vision", 900, 0)),
            "minecraft:pumpkin_pie", List.of(
                    new Buff("minecraft:absorption", 400, 0)),
            "minecraft:rabbit_stew", List.of(
                    new Buff("minecraft:regeneration", 100, 0)));

    private MealTable() {
    }

    /** Ticks de masticar para ese id, o {@code vanillaTicks} si la tabla no opina. (o_o) */
    public static int eatTicks(String itemId, int vanillaTicks) {
        Course course = COURSES.get(itemId);
        return course != null ? course.eatTicks() : vanillaTicks;
    }

    /** Ticks de cooldown de item tras comer esa comida; {@code 0} si la tabla no opina. (o_o) */
    public static int cooldownTicks(String itemId) {
        Course course = COURSES.get(itemId);
        return course != null ? course.cooldownTicks() : 0;
    }

    /** Tope de pila para esa comida; {@code 0} si la tabla no opina (se deja la vanilla). (o_o) */
    public static int stackLimit(String itemId) {
        Course course = COURSES.get(itemId);
        return course != null ? course.stackLimit() : 0;
    }

    /** Si esa comida queda fuera de la digestion (encantada, ominosa, o tag). (o_o) */
    public static boolean noDigestion(String itemId) {
        return NO_DIGESTION.contains(itemId);
    }

    /** Los efectos compensatorios de esa comida; vacio para casi todas. (o_o) */
    public static List<Buff> buffs(String itemId) {
        return BUFFS.getOrDefault(itemId, List.of());
    }

    /** Si ese id es una pocion bebible. (o_o) */
    public static boolean isPotion(String itemId) {
        return POTION.equals(itemId);
    }

    /** Si ese id es la miel (lenta a proposito). (o_o) */
    public static boolean isHoney(String itemId) {
        return HONEY.equals(itemId);
    }

    /** Si ese id es el cubo de leche (lento tambien). (o_o) */
    public static boolean isMilk(String itemId) {
        return MILK.equals(itemId);
    }
}
