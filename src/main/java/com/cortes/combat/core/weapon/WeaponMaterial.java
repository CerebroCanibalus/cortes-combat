package com.cortes.combat.core.weapon;

import java.util.Locale;

/**
 * The seven materials this mod cuts weapons out of, as pure data.
 *
 * <p>Deliberately <b>not</b> an implementation of vanilla's {@code Tier}. That interface returns
 * a {@code TagKey<Block>} and an {@code Ingredient}, both Minecraft types, so an enum holding one
 * could not be class-loaded by a unit test on a bare JVM -- and this enum is exactly the kind of
 * thing that wants a test, because the whole catalogue is generated from it. A tier that quietly
 * lost its repair material would ship thirty items that cannot be repaired, and nothing in the
 * game would say so.</p>
 *
 * <p>So identity lives here, numbers that need Minecraft live in {@link CortesTier}, and the glue
 * between them is one method instead of a second list to keep in sync.</p>
 *
 * <h2>The copper question</h2>
 *
 * <p>Copper is Mojang's from 1.21.9 on, and we ship our own (DESIGN.md 5bis). Seven entries where
 * vanilla has six. When the version that brings copper age arrives this enum loses one line and
 * the recipes keep working, because they read the material tag rather than a named item.</p>
 *
 * <p><b>The uses and enchantment numbers are Mojang's for the six vanilla tiers, copied from the
 * 1.21.1 sources so a player repairing an item at an anvil gets the number they expect.</b> They
 * were copied rather than invented because there is no design reason for our iron to survive a
 * different number of hits than vanilla's iron.</p>
 *
 * <h2>And the two that are not Mojang's, on purpose</h2>
 *
 * <p><b>Gold and copper, and the playtest asked for both.</b> Vanilla's gold is thirty two uses,
 * which is a joke with a durability bar attached: a golden sword breaks in the time it takes to
 * notice it works. The design's gold is <em>between stone and iron</em>, which is where a fragile
 * material with the best enchantability in the game belongs -- it still dies first of the metals,
 * but it dies after a fight instead of during one.</p>
 *
 * <p>Copper goes <em>above</em> iron, and the price is on its damage: see
 * {@code CortesTier#getAttackDamageBonus}, where copper sits below stone. The identity that falls
 * out is legible -- <b>copper lasts and does not hit</b> -- and it is the one arrangement where
 * the warhammer's first tier is a commitment rather than a free upgrade.</p>
 */
public enum WeaponMaterial {

    /** The access tier. Only the dagger has one; the other four start above it. */
    WOODEN("wooden", 0, 59, 15, "wooden_tool_materials"),

    STONE("stone", 1, 131, 5, "stone_tool_materials"),

    /**
     * Ours, and above iron rather than between it and stone.
     *
     * <p>Three hundred and twenty against iron's two hundred and fifty. It pays for that with the
     * lowest damage bonus in the set -- below stone -- so the tier reads as "the durable one" and
     * not as a free step up. See the class comment.</p>
     */
    COPPER("copper", 2, 320, 13, "copper_tool_materials"),

    IRON("iron", 3, 250, 14, "iron_tool_materials"),

    /**
     * Between stone and iron, which vanilla never was.
     *
     * <p>One hundred and ninety against vanilla's thirty two, and the enchantability stays at
     * Mojang's twenty two -- the highest of any tier. <b>Gold is the material you enchant, not the
     * one you fight with</b>, and a material with the best enchantability in the game cannot also
     * break before the enchantment pays for itself.</p>
     */
    GOLDEN("golden", 4, 190, 22, "gold_tool_materials"),

    DIAMOND("diamond", 5, 1561, 10, "diamond_tool_materials"),
    NETHERITE("netherite", 6, 2031, 15, "netherite_tool_materials"),

    /**
     * The Warden's tier: the only material in the game that is not a metal anybody mines.
     *
     * <p><b>The core of the Warden is the material</b>, and that is the whole reason this tier
     * exists: the gloves are the one weapon whose best version is not craftable from ore. The
     * Warden drops a core, and the core is what the gauntlets are made of.</p>
     *
     * <p><b>It sits above netherite, and it pays for it with enchantability.</b> Two thousand two
     * hundred uses against netherite's two thousand and thirty one, the best damage bonus in the
     * set (5.0), and the lowest enchantability of the four top tiers (12): the Warden tier is
     * the one you fight with, not the one you enchant. A tier that was both the toughest and
     * the best to enchant would be strictly better than everything and the progression would
     * stop there.</p>
     */
    WARDEN("warden", 7, 2200, 12, "warden_tool_materials");

    private final String id;
    private final int rank;
    private final int uses;
    private final int enchantmentValue;
    private final String repairTag;

    WeaponMaterial(String id, int rank, int uses, int enchantmentValue, String repairTag) {
        this.id = id;
        this.rank = rank;
        this.uses = uses;
        this.enchantmentValue = enchantmentValue;
        this.repairTag = repairTag;
    }

    /** The registry suffix. Also the texture suffix, so the two cannot drift apart. */
    public String id() {
        return id;
    }

    /** Where this material sits in the progression. */
    public int rank() {
        return rank;
    }

    /**
     * The attack damage bonus this material adds on top of a weapon's family damage.
     *
     * <p><b>It lives here and not only in {@code CortesTier}, because the number is ours and the
     * tier is only the adapter to Minecraft's {@code Tier}.</b> The balance exporter needs it
     * with no Minecraft on the classpath, and a second copy of the same switch is a second copy
     * of the same balance: the day one of them moves and the other does not, the tooltip and the
     * hit disagree and nothing says which one is lying.</p>
     *
     * <p>Copper sits below stone, and that is the price of its durability: it lasts and it does
     * not hit.</p>
     */
    public float attackDamageBonus() {
        return switch (this) {
            case WOODEN, GOLDEN -> 0.0F;
            case COPPER -> 0.5F;
            case STONE -> 1.0F;
            case IRON -> 2.0F;
            case DIAMOND -> 3.0F;
            case NETHERITE -> 4.0F;
            case WARDEN -> 5.0F;
        };
    }

    public int uses() {
        return uses;
    }

    public int enchantmentValue() {
        return enchantmentValue;
    }

    /**
     * The vanilla tool-material tag, without a namespace.
     *
     * <p>Recipes read this rather than a named item, so a datapack that adds a material to a
     * vanilla tag has its material accepted by our recipes for free. Copper is the exception and
     * needs its own tag, generated alongside the recipes.</p>
     */
    public String repairTag() {
        return repairTag;
    }

    /** Whether the ropera's second ingredient is a nugget rather than the tier's own edge. */
    public boolean isMetal() {
        return this != WOODEN && this != STONE;
    }

    /**
     * Whether the warhammer exists in this material.
     *
     * <p>A rank rather than a list of the three that qualify, so adding a material later cannot
     * leave the warhammer out by omission.</p>
     *
     * <p><b>The Warden's tier is not one of them</b>, and the reason is the same as the copper
     * one's: the core of the Warden is not a metal anybody forges a blade out of, and a warhammer
     * of the Warden's tier would be a second best weapon with the best durability in the game.
     * The Warden's material belongs to the gloves alone.</p>
     */
    public boolean isWarhammerMaterial() {
        return rank >= COPPER.rank && this != WARDEN;
    }

    /** Every material but stone, which the warhammer skips because it is the beginner's tier. */
    public boolean isRapierMaterial() {
        return this != WOODEN && this != WARDEN;
    }

    /**
     * Whether the gloves exist in this material.
     *
     * <p><b>Wood and the four metals that matter, and the Warden; and NOT copper.</b> The first
     * version was the five metals plus the Warden, with copper as the entry tier. Copper is the
     * <em>durable</em> one -- three hundred and twenty uses, above iron -- and on the fastest
     * weapon in the game that is not a material, it is a permanent weapon: the gloves swing every
     * five ticks, so the thing that is supposed to wear out fast never wears out. The owner's call
     * is that copper is the one material the gloves do not get, and wood takes its place as the
     * cheap first version. Stone stays out for the same reason it stays out of the warhammer: it
     * is not a tier any glove needs twice.</p>
     */
    public boolean isGloveMaterial() {
        return this == WOODEN || this == IRON || this == GOLDEN
                || this == DIAMOND || this == NETHERITE || this == WARDEN;
    }

    /**
     * The same name in English, for the {@code en_us} file.
     *
     * <p><b>A switch and not a lookup table, and the two are not interchangeable.</b> The
     * Spanish one is a noun and goes in front of the weapon ("Ropera de Hierro"), because that is
     * how Spanish builds it; English puts the material first and needs an adjective ("Iron
     * Ropera"). So the English string cannot be assembled from the Spanish one by moving a
     * space, and a table shared between the two languages would have to encode the grammar
     * difference as data.</p>
     *
     * <p>{@code Netherite} is the same word in both, and that is not an oversight: it is Mojang's
     * own spelling and inventing an English spelling for it would be worse than borrowing it.</p>
     */
    public String displayNameEn() {
        return switch (this) {
            case WOODEN -> "Wooden";
            case STONE -> "Stone";
            case COPPER -> "Copper";
            case IRON -> "Iron";
            case GOLDEN -> "Golden";
            case DIAMOND -> "Diamond";
            case NETHERITE -> "Netherite";
            case WARDEN -> "Warden";
        };
    }

    /**
     * The name a player reads, in Spanish, because that is the language this mod is written in.
     *
     * <p>Separate from {@link #id()} on purpose. The id is a registry name: it ends up in every
     * datapack, every recipe filename and every world save, and it is what appears in a bug
     * report. The display name is what a player reads in the hotbar and it is translated. The two
     * being the same string is a coincidence of English, and the moment either is translated they
     * stop being interchangeable.</p>
     */
    public String displayName() {
        return switch (this) {
            case WOODEN -> "Madera";
            case STONE -> "Piedra";
            case COPPER -> "Cobre";
            case IRON -> "Hierro";
            case GOLDEN -> "Oro";
            case DIAMOND -> "Diamante";
            case NETHERITE -> "Netherite";
            case WARDEN -> "Guardián";
        };
    }

    public static WeaponMaterial byId(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        for (WeaponMaterial material : values()) {
            if (material.id.equals(key)) {
                return material;
            }
        }
        throw new IllegalArgumentException("Unknown material: " + id);
    }
}
