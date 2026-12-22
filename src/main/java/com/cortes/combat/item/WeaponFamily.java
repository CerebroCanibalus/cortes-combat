package com.cortes.combat.item;

import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.core.weapon.WeaponShape;

import java.util.EnumSet;
import java.util.Set;

/**
 * One of the five weapon families, as the single place a weapon is decided.
 *
 * <p>This enum is the catalogue. Thirty items exist because five families times an uneven set of
 * materials exist, and the unevenness is the design: the dagger has a wooden one because it is the
 * access weapon, the warhammer has no wooden or stone one because it is the commitment weapon, and
 * the other three skip wood because a blade with no tier reads as a stick. DESIGN.md 5bis.</p>
 *
 * <p><b>The whole asymmetry is expressed as two sets, not as thirty registrations.</b> That is
 * what makes the count a test instead of an agreement: if a material moves from one set to
 * another, the catalogue changes by one line and {@code WeaponCatalogueTest} re-counts it.</p>
 *
 * <p>The {@code *} ingredient is per family and not per material, because both families that use
 * it have a rule rather than a list. The ropera's extra is a nugget on every metal, a flint on
 * stone and a gold ingot on netherite, and that rule is the reason the ropera recipe is written
 * by hand rather than coming out of a tag. The warhammer's extra is an iron block everywhere and
 * gold on netherite.</p>
 */
public enum WeaponFamily {

    /**
     * The ropera: the narrowest cone in the game, the hardest single hit among the light weapons,
     * and the fastest thing that can still hurt.
     *
     * <p>No charge and no right click. Its answer to a fight is precision, and precision is a
     * thing you either have or do not; a window that fills up while you aim at an exact spot is
     * a second thing to manage, and the design says no.</p>
     */
    // Retune 1.7.1b: +0.5 de dano de familia. (o_o)
    ROPERA("ropera", "Ropera", "Ropera", WeaponProfile.ROPERA, WeaponShape.ROPERA,
            7.0F, 2.0F, 0.80F),

    /**
     * The halberd: the widest cone in the game after the sabre's, and a long reach paid for
     * with it. It is no longer the longest -- the trident is, on a fifteen degree corridor.
     *
     * <p>Its right click is the multi-hit, and the shape is the most expensive grid in the mod on
     * purpose -- four material pieces and three sticks for the weapon that covers a crowd.</p>
     */
    ALABARDA("alabarda", "Alabarda", "Alabarda", WeaponProfile.HALBERD, WeaponShape.ALABARDA,
            5.0F, 0.616F, 1.25F),

    /**
     * The warhammer: still the second slowest thing in the game and the lowest base damage, and
     * the only weapon that escalates.
     *
     * <p>0.9 was twenty two ticks between swings, and the playtest called the weapon unusable
     * rather than heavy, which is a distinction worth keeping: "slow" is a cost the player chose,
     * "unusable" is one they work around. At 1.05 it is nineteen, still slower than the halberd's
     * eighteen and still the heaviest thing that moves.</p>
     *
     * <p>But it cannot go further, and the escalation is the reason. The streak pays out over a
     * four second window of consecutive hits, and a weapon that swings much faster than that is
     * a weapon whose ceiling it never actually reaches -- the speed would spend the window the
     * escalation was saving up for. This is the one number in the catalogue that is bounded by
     * another system rather than by feel.</p>
     */
    MARTILLO("martillo", "Martillo de Guerra", "War Hammer", WeaponProfile.WARHAMMER, WeaponShape.MARTILLO,
            3.25F, 1.05F, 1.50F),

    /**
     * The dagger: the fastest thing in the game and the widest cone on a short weapon.
     *
     * <p>The only one of the five with a wooden version, and the only one of the five that can be
     * made from a tree on the first day.</p>
     *
     * <p><b>Two point six was eight ticks, and this asks for six.</b> The dagger was already the
     * fastest weapon in the game and the playtest still read it as the slowest thing to actually
     * use, which is the dagger's whole argument: a short reach and low damage are only worth
     * something if the hands are quick. Eight ticks is a swing you can see coming.</p>
     *
     * <p><b>And the damage was cut by order:</b> the playtest asked for a -1.2 nerf on every
     * tier, and this family damage is the one number every tier shares -- the material bonus is
     * added on top, so one subtraction lands on all of them. 1.6F became 0.4F (a wooden dagger
     * is 1.4 damage now, was 2.6). The tempo and the cone are the dagger's argument; the damage
     * was the part that did not pay for the reach it was missing. If a playtest wants it back,
     * the revert is this one number.</p>
     *
     * <p><b>Six is also the last number before the i-frames become a problem</b>, and that is a
     * test rather than a coincidence. {@code AttackTiming.IFRAME_TICKS} is four, and a weapon that
     * swung again inside its own window would silently lose every second hit to it. Six leaves a
     * two tick margin, and {@code IframesTest} fails if anything in the catalogue goes below that.</p>
     */
    // Retune 1.7.1b: +0.5 de dano de familia. (o_o)
    DAGA("daga", "Daga", "Dagger", WeaponProfile.DAGGER, WeaponShape.DAGA,
            1.5F, 2.8F, 0.60F),

    /**
     * The shotel: the widest cone in the game, the shortest reach that is not the warhammer's,
     * and a parry.
     *
     * <p>The only weapon whose full charge doubles rather than adds, which is why its charge
     * window is the shortest in the set: a bigger number needs less time to be a decision.</p>
     *
     * <p><b>Uno coma cinco, y eran uno coma ocho.</b> El playtest pidio el ataque un <b>veinte por
     * ciento mas lento</b>: el shotel pegaba dos cortes cargados y volvia tan rapido que el parry
     * se pagaba solo. Trece ticks por golpe en vez de once es el veinte por ciento, y el doble
     * cargado sigue siendo la identidad -- ahora cuesta esperarlo. (o_o)</p>
     */
    // Retune 1.7.1b: -0.5 de dano de familia. (o_o)
    SHOTEL("shotel", "Shotel", "Shotel", WeaponProfile.SABRE, WeaponShape.SHOTEL,
            1.5F, 1.5F, 0.90F),

    /**
     * The gloves: the only weapon in the mod that is worn in two places at once.
     *
     * <p><b>A family and not a single item, because the tier is the point.</b> The gloves exist
     * in the five metals and in the Warden's tier, and each one is the same weapon with a
     * different toughness -- which is exactly what a family is. The one thing that is NOT like
     * the other five is the hands: the gloves are fought with both, they take turns, and both
     * buttons swing them.</p>
     *
     * <p><b>The damage is low and the speed is the fastest in the mod</b>, and that is the whole
     * design in two numbers: 0.5 of damage and 4.25 of attack speed, a swing every five ticks --
     * the same tempo as the dagger, and <b>not faster</b>: the attack i-frames are four ticks
     * long, so a weapon that swings every five ticks would lose every second hit to them
     * silently. The gloves are as fast as the fastest blade in the game, and not a tick more.
     * What they have instead of the dagger's reach is the combo of four, and the fourth hit is
     * the one that matters.</p>
     *
     * <p><b>No charge and no special.</b> The gloves have no window to fill and nothing on the
     * right button: both buttons are the swing, because the whole point of a pair of gauntlets
     * is that both hands are busy.</p>
     */
    GUANTES("guantes", "Guanteletes", "Gauntlets", WeaponProfile.GUANTES, WeaponShape.GUANTES,
            0.5F, 4.25F, 0.70F);
    /**
     * Every player starts with this much ATTACK_SPEED, and a weapon's attribute is an offset from
     * it rather than a total.
     *
     * <p>Four, verified in 1.21.1: vanilla's sword is
     * {@code SwordItem.createAttributes(tier, 3, -2.4F)} and lands on 1.6, which is four minus two
     * point four. It is written down here because the alternative is a literal 4.0 in two places
     * with nothing saying what it is, and getting the sign wrong makes thirty weapons twice as
     * fast as written with a green build.</p>
     */
    public static final float PLAYER_BASE_ATTACK_SPEED = 4.0F;

    private final String id;

    private final String displayName;

    /**
     * The same name for the {@code en_us} file, and it is <b>not a translation of all six</b>.
     *
     * <p>The project's own decision on which of these names survive being read by an English
     * speaker:</p>
     *
     * <ul>
     *   <li><b>Ropera, Alabarda and Arcabuz stay as they are.</b> Not because they were left
     *       untranslated by accident, but because they are the iconic ones -- a "rapier" and a
     *       "halberd" are ordinary English words for ordinary things, and renaming the weapon set
     *       to a generic vocabulary gives the two languages two different weapons instead of the
     *       same one.</li>
     *   <li><b>Martillo de Guerra becomes War Hammer and Daga becomes Dagger.</b> These two are
     *       descriptive rather than iconic, so the English word is a better name than a literal
     *       translation would be.</li>
     *   <li><b>Shotel stays "Shotel".</b> It is a Muslim term for the curved sword, and the
     *       argument for keeping it is that translating it into another script is a transliteration
     *       -- the same word in different letters, as happens with this kind of name in Russian.
     *       A transliteration of a Latin-script word is the word itself, so this entry is
     *       deliberately identical to the Spanish one.</li>
     * </ul>
     */
    private final String displayNameEn;

    private final WeaponProfile profile;
    private final WeaponShape shape;
    private final float attackDamage;
    private final float attackSpeed;
    /** Cuanto de la durabilidad del material conserva esta familia. (o_o) */
    private final float durabilityFactor;

    private final Set<WeaponMaterial> materials;

    WeaponFamily(String id, String displayName, String displayNameEn, WeaponProfile profile,
                 WeaponShape shape, float attackDamage, float attackSpeed,
                 float durabilityFactor) {
        this.id = id;
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
        this.profile = profile;
        this.shape = shape;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.durabilityFactor = durabilityFactor;
        this.materials = materialsFor(profile);
    }

    /**
     * What the family's attack speed is as an attribute offset, not a total.
     *
     * <p>The three lines this exists for. Vanilla's sword is built with
     * {@code createAttributes(tier, 3, -2.4F)} and ends up at 1.6, because a player's base
     * ATTACK_SPEED is four and the argument is added to it. The catalogue stores the total, because
     * that is the number a design reads, and handing the total to an API that wants the offset
     * makes every weapon four plus too fast -- a ropera at six, which is three ticks between
     * swings.</p>
     *
     * <p>It lives here, next to both numbers, because the arithmetic has to be somewhere a test
     * can reach. The previous test read {@code family.attackSpeed()} and asserted the interval it
     * implied, which was the declared number and therefore always agreed with itself while every
     * weapon in the game was running at double tempo.</p>
     */
    public float attackSpeedOffset() {
        return attackSpeed - PLAYER_BASE_ATTACK_SPEED;
    }

    /**
     * The ticks between swings this family actually gets, which is the design table.
     *
     * <p>Pure, so the five numbers the whole catalogue hangs on are a test rather than an
     * agreement.</p>
     */
    public int swingInterval() {
        return com.cortes.combat.attack.AttackTiming.ticksFor(attackSpeed);
    }

    /** The registry suffix. Also the texture suffix, so the two cannot drift apart. */
    public String id() {
        return id;
    }

    /**
     * How much guard this family is worth, if any.
     *
     * <p><b>Stated here because the Java class cannot say it.</b> Every one of these items is a
     * {@code SwordItem} -- that is how it gets vanilla's own {@code createAttributes} and therefore
     * the right damage and attack speed per tier -- and {@code GuardStats} used to answer "can this
     * guard" with {@code instanceof SwordItem}. So all thirty of them guarded, including the two
     * whose right button is a special, and nothing anywhere arbitrated between the two meanings of
     * one button.</p>
     *
     * <p>The component is the right layer for it, because the component layer already existed in
     * {@code GuardStats} and the vanilla class check is the fallback it was meant to be.</p>
     *
     * <p>Two different reasons for saying no, and both worth writing down because neither one
     * generalises:</p>
     * <ul>
     *   <li><b>The dagger and the sabre have a special on the right button.</b> The special wins.
     *       A button cannot mean two things and the design says the special is what the right
     *       button is for.</li>
     *   <li><b>The dagger could not guard even without that.</b> Blocking with the fastest weapon
     *       is strictly better than blocking with the sword -- same guard, faster attacks -- which
     *       is the same reason a shield in the off hand would dissolve the unified guard.</li>
     *   <li><b>The warhammer has no special and still cannot guard.</b> It is the commitment
     *       weapon: slow, escalating, highest ceiling and lowest floor. If it also blocked for free
     *       there would be no commitment left in it.</li>
     * </ul>
     *
     * <p><b>None of the five guard.</b> The ropera was left guarding here on the reasoning that
     * it has no special and is the sword-adjacent one, and the playtest settled it: "the ropera
     * can guard, which it should not". The guard is a shield or a sword, and none of the five new
     * families is either -- they are a ropera, an alabarda, a warhammer, a dagger and a sabre. The
     * ropera's whole answer to a fight is precision rather than absorbing.</p>
     *
     * <p>That leaves the guard where the design puts it: the sword family and vanilla shields, and
     * it is the cleaner answer besides, because "which weapons guard" stops being a list with
     * exceptions and becomes "the two things a guard is made of".</p>
     */
    public GuardProfile guard() {
        // One answer for all five, and returning it unconditionally rather than switching over the
        // constants is deliberate: a family added later inherits the right behaviour, and a switch
        // would need a new arm saying so.
        return GuardProfile.NONE;
    }

    /**
     * The bare name a player reads, in Spanish.
     *
     * <p>The material is not in here: it is added by {@link #displayName(WeaponMaterial)} so the
     * two halves are composed in one place and a name never ends up as "de Hierro" with the
     * weapon missing.</p>
     */
    public String displayName() {
        return displayName;
    }

    /** The full name, as the hotbar shows it: {@code Ropera de Hierro}. */
    public String displayName(WeaponMaterial material) {
        return displayName + " de " + material.displayName();
    }

    /** The bare name for {@code en_us}, and the one that is not a translation for three of six. */
    public String displayNameEn() {
        return displayNameEn;
    }

    /**
     * The English name as the hotbar shows it: {@code Iron Ropera}.
     *
     * <p><b>Material first, and the word order is the reason this is a method and not a
     * translation of the Spanish line.</b> Spanish says "Ropera de Hierro" and English says "Iron
     * Ropera" -- the material moves from behind to in front, and it moves because it is an
     * adjective rather than a noun with a preposition. A name built by rearranging the Spanish
     * one would be wrong in every language that does not use "de", and a test asserting the
     * Spanish spelling here would be asserting a coincidence of English.</p>
     */
    public String displayNameEn(WeaponMaterial material) {
        return material.displayNameEn() + " " + displayNameEn;
    }

    public WeaponProfile profile() {
        return profile;
    }

    public WeaponShape shape() {
        return shape;
    }

    /** The weapon's own damage, before the material's bonus and the player's own. */
    public float attackDamage() {
        return attackDamage;
    }

    /**
     * Attacks per second, which is vanilla's own unit for it.
     *
     * <p>This is the attribute the hard cooldown reads, so it is the tempo the player feels. The
     * dagger at 2.6 is a swing every eight ticks and the warhammer at 0.9 is one every twenty
     * two, and that gap is the single largest number in the catalogue.</p>
     */
    public float attackSpeed() {
        return attackSpeed;
    }

    /**
     * What this family answers the right button with.
     *
     * <p><b>Delegated to {@link WeaponTables}, and that is the point of the method.</b> It used to
     * be a field on the family, one of two copies: the game read a table in {@code WeaponStats}
     * keyed by profile, and this field was the copy nobody read. The ropera's right button was
     * silently dead for the entire life of both, because the copy the game reads had no row for
     * it and a {@code putIfAbsent} loop filled the gap with {@code NONE}.</p>
     *
     * <p>So the family no longer stores a special. It asks the one table, by its profile, which
     * is what the game asks. A test that reads {@code ROPERA.special()} now reads the live value
     * instead of a field agreeing with itself.</p>
     */
    public SpecialType special() {
        return WeaponTables.special(profile);
    }

    public boolean hasSpecial() {
        return special().isPresent();
    }

    /** Which materials this family exists in. Uneven, and that is the design. */
    public Set<WeaponMaterial> materials() {
        return materials;
    }

    public boolean existsIn(WeaponMaterial material) {
        return materials.contains(material);
    }

    /**
     * An ingredient as a name plus whether that name is a tag.
     *
     * <p>Pure on purpose: {@code Ingredient} is a Minecraft type and would drag the game onto the
     * classpath of anything holding it, which is the mistake this project's other enums have
     * already made once. The datagen turns this into a real {@code Ingredient} and nothing else
     * has to care.</p>
     */
    public record IngredientRef(String id, boolean tag) {

        public static IngredientRef item(String id) {
            return new IngredientRef(id, false);
        }

        public static IngredientRef tag(String id) {
            return new IngredientRef(id, true);
        }
    }

    /** The body ingredient: anything in the material's tool-material tag. */
    public IngredientRef bodyIngredient(WeaponMaterial material) {
        return IngredientRef.tag(material.repairTag());
    }

    /**
     * What goes in the {@code *} cell, or {@code null} when this family has no such cell.
     *
     * <p>Both families that have one have a <b>rule</b> rather than a list, and writing the rule
     * down instead of the eleven answers is what makes it checkable:</p>
     *
     * <ul>
     *   <li>The ropera's tip is <b>the tier's own nugget</b> on every metal -- a copper nugget on
     *       copper, an iron nugget on iron, a gold one on gold -- plus a flint on stone and a gold
     *       ingot on netherite. It is not the tier's own <em>ingot</em>, which is why the two metal
     *       cells of one grid want different things and the recipe cannot fall out of a single
     *       tag.</li>
     *   <li>The warhammer's core is an iron <b>block</b> on every tier except netherite, which
     *       takes gold, because the head has to be one piece denser than the two ends.</li>
     * </ul>
     *
     * <p>The diamond tier is the interesting case in both and is deliberate: a diamond ropera is
     * tipped with an emerald and a diamond warhammer is cored with iron, because the rule is about
     * the shape of the object and not about spending the most expensive thing in the game on a
     * decoration.</p>
     */
    public IngredientRef extraIngredient(WeaponMaterial material) {
        if (!shape.needsExtraIngredient()) {
            return null;
        }
        if (profile == WeaponProfile.ROPERA) {
            return switch (material) {
                case STONE -> IngredientRef.item("minecraft:flint");
                case NETHERITE -> IngredientRef.item("minecraft:gold_ingot");
                case DIAMOND -> IngredientRef.item("minecraft:emerald");
                // **The tier's own nugget, per tier.** These three shared one tag
                // (`cortescombat:ropera_tips`) whose only member was our copper nugget, so an iron
                // ropera and a golden one both wanted copper. One tag is one set, and a set cannot
                // say "the metal's own nugget"; three tiers that want three different things are
                // three ingredients. The rule reads as a rule again.
                case COPPER -> IngredientRef.item("cortescombat:copper_nugget");
                case IRON -> IngredientRef.item("minecraft:iron_nugget");
                case GOLDEN -> IngredientRef.item("minecraft:gold_nugget");
                // No ropera exists in wood -- see WeaponMaterial#isRapierMaterial -- so this arm is
                // unreachable. It is here because the switch has to name every constant, and it
                // throws rather than inventing a tip, so a ropera in wood fails loudly if the
                // material set ever changes.
                case WOODEN -> throw new IllegalStateException("no wooden ropera: " + material);
                // And no ropera of the Warden's tier either: the core of the Warden is the
                // gloves' material and nobody else's. Same reason as the wooden one: this arm
                // is unreachable, and it throws rather than inventing a tip.
                case WARDEN -> throw new IllegalStateException("no warden ropera: " + material);
            };
        }
        if (profile == WeaponProfile.WARHAMMER) {
            // **A block, not an ingot**, and the change is the design's: the head is one solid
            // piece, and a block says that in the recipe where an ingot did not. Iron at every
            // tier except netherite, which takes gold.
            return material == WeaponMaterial.NETHERITE
                    ? IngredientRef.item("minecraft:gold_block")
                    : IngredientRef.item("minecraft:iron_block");
        }
        if (profile == WeaponProfile.GUANTES) {
            // The gloves have no '*' cell: their grid is three pieces of metal and nothing
            // else. The one recipe that needs something extra -- the Warden's tier, which needs
            // the core -- is written by hand, so it never comes through this door.
            return null;
        }
        throw new IllegalStateException(shape.id() + " has a '*' cell and no rule for it");
    }

    /**
     * The registry name of one item, as {@code <material>_<family>}.
     *
     * <p>The same string is the item id, the model name and the texture name. Computing it once
     * here is what stops the three from drifting, and the texture rename from {@code rapier} to
     * {@code ropera} was thirty renames for exactly the reason this method exists.</p>
     */
    /**
     * How many of this weapon stack in one slot. (o_o)
     *
     * <p><b>Two for the gloves, one for everything else.</b> La regla de vanilla no deja un
     * item con durabilidad y MAX_STACK_SIZE mayor a uno en las properties (1.21.1
     * {@code Item.Properties#validateComponents}, 1.20.1 {@code stacksTo}), asi que el
     * componente queda en 1 y {@code GloveItem} responde el stack de dos en
     * {@code getMaxStackSize(ItemStack)} -- la puerta que las pilas, las ranuras y las recetas
     * consultan de verdad.</p>
     */
    public int stackSize() {
        return this == GUANTES ? 2 : 1;
    }

    /**
     * How much of its damage this family keeps.
     *
     * <p><b>One for everybody except the gloves, which keep eight of every ten.</b> The General
     * asked for "twenty percent less damage, every tier", and the number a player reads is the
     * <em>total</em> (the base 1.0 plus the family plus the material), so the factor is applied
     * to the total and the item's modifier is solved backwards from it: the base belongs to the
     * player and is not ours to scale.</p>
     *
     * <p>Without this the only knob would be the family's own number, and that is a flat
     * subtraction: dropping 1.5 to 1.2 would take a third of a point off every tier, which is
     * ten percent of a copper glove and five of a netherite one. The factor is the only way to
     * make "twenty percent less" true of every tier at once.</p>
     */
    public float damageFactor() {
        return this == GUANTES ? 0.8F : 1.0F;
    }

    /**
     * Whether this family's items wear out. (o_o)
     *
     * <p><b>Todas, guanteletes incluidos desde el retune 1.7.1b.</b> Tener durabilidad obliga a
     * apilar de a uno en las dos patas (1.21.1: {@code Item.Properties#validateComponents}; en
     * 1.20.1 {@code stacksTo} tira si el item ya tiene damage), y a cambio abre el set generico
     * de durabilidad (Unbreaking, Mending, Vanishing) en el que los guantes antes no entraban.</p>
     */
    public boolean hasDurability() {
        return true;
    }

    /**
     * Cuanto de la durabilidad del material conserva esta familia. (o_o)
     *
     * <p>Sale del estilo de juego y del coste de la receta: la daga es la de acceso (una pieza y
     * un palo) y la que mas gasta; la ropera es ligera; el shotel es una hoja media; la alabarda
     * gasta cuatro piezas y tres palos; y el martillo, tres piezas mas un bloque y dos palos, es
     * la mas durable. Los guanteletes van en 0.70: menos que la ropera (0.80) y mas que la daga
     * (0.60), que es lo pedido. (o_o)</p>
     */
    public float durabilityFactor() {
        // **Campo del constante y no un `switch (this)`.** Un switch sobre el propio enum dentro de
        // su clase hace que javac junte el mapa de switch en `WeaponFamily$1`, cuyo `<clinit>`
        // llama a `values()`; en 1.20.1 (JDK 17) el constructor dispara ese `<clinit>` por el
        // switch de `materialsFor` y el enum explota con `$VALUES` null antes de terminar de
        // inicializarse. El campo no tiene ese ciclo. (o_o)
        return durabilityFactor;
    }

    /** Los usos de una familia en un material: el factor de la familia sobre los usos del tier. (o_o) */
    public int durabilityFor(WeaponMaterial material) {
        return Math.max(1, Math.round(material.uses() * durabilityFactor()));
    }

    /**
     * Whether the recipe of this exact pair is written by hand.
     *
     * <p><b>Only the gloves of the Warden.</b> The generic loop writes a recipe per family and
     * material out of one grid, and the Warden's tier needs the core of the Warden: an
     * ingredient that exists in one tier only, which the grid has no cell for. The generic
     * provider skips these pairs and a hand-written provider writes them.</p>
     *
     * <p>The ropera's recipe is the other one that is not generic, for a different reason: its
     * tip is a different ingredient per tier, and the family expresses that as a rule instead
     * of a list.</p>
     */
    public boolean recipeIsHandWritten(WeaponMaterial material) {
        return this == GUANTES && material == WeaponMaterial.WARDEN;
    }

    /**
     * The core of the Warden, the ingredient of the one hand-written recipe of this family.
     */
    public IngredientRef wardenCoreIngredient() {
        return IngredientRef.item("cortescombat:warden_core");
    }

    public String itemName(WeaponMaterial material) {
        if (!existsIn(material)) {
            throw new IllegalArgumentException(
                    "no " + id + " in " + material.id() + ": " + this + " exists in " + materials);
        }
        return material.id() + "_" + id;
    }

    /**
     * Which materials each family is cut in.
     *
     * <p>Written as a question per material rather than as a list per family, because the two
     * exceptions are both "and not this one". The dagger has no exception, the ropera and the
     * halberd and the shotel skip wood, and the warhammer skips wood and stone.</p>
     */
    private static Set<WeaponMaterial> materialsFor(WeaponProfile profile) {
        Set<WeaponMaterial> set = EnumSet.noneOf(WeaponMaterial.class);
        for (WeaponMaterial material : WeaponMaterial.values()) {
            switch (profile) {
                case ROPERA, HALBERD, SABRE -> {
                    if (material.isRapierMaterial()) {
                        set.add(material);
                    }
                }
                case WARHAMMER -> {
                    if (material.isWarhammerMaterial()) {
                        set.add(material);
                    }
                }
                // The gloves: the five metals and the Warden, and nothing else.
                case GUANTES -> {
                    if (material.isGloveMaterial()) {
                        set.add(material);
                    }
                }
                // **Y el material del Warden es solo de los guantes.** El `default` de aqui
                // metia la daga y cualquier familia nueva en el tier del Guardian, y una daga
                // del Guardian seria el segundo mejor arma con la mejor durabilidad del juego.
                // La regla se escribe una vez: el Warden es de los guantes y de nadie mas.
                default -> {
                    if (material != WeaponMaterial.WARDEN) {
                        set.add(material);
                    }
                }
            }
        }
        return set;
    }

    /** Every item this family contributes, material by material, in progression order. */
    public Iterable<WeaponMaterial> materialsInOrder() {
        return materials.stream().sorted((a, b) -> Integer.compare(a.rank(), b.rank())).toList();
    }

    /**
     * Every item name in the whole catalogue, in family order then progression order.
     *
     * <p>Pure, so the datagen providers and the tests read the same list instead of each keeping
     * their own. It lives here rather than on a provider for a reason that cost a compile error:
     * a static on a class that implements {@code DataProvider} cannot even be <em>read</em> from a
     * bare-JVM test, because the test classpath has no Minecraft in it. Any list a test needs has
     * to live below the Minecraft line.</p>
     */
    public static Set<String> allItemNames() {
        Set<String> names = new java.util.LinkedHashSet<>();
        for (WeaponFamily family : values()) {
            for (WeaponMaterial material : family.materialsInOrder()) {
                names.add(family.itemName(material));
            }
        }
        return names;
    }
}
