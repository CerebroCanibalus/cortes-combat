package com.cortes.combat.registry;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.item.ArcabuzItem;
import com.cortes.combat.item.ColimadorItem;
import com.cortes.combat.item.LarvikitaItem;
import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.item.CortesWeaponItem;
import com.cortes.combat.item.WeaponFamily;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every item this mod adds, built from the catalogue rather than written out.
 *
 * <p>Thirty weapons plus two copper materials, and the thirty are <b>not</b> thirty
 * registrations. Each one is a (family, material) pair read out of {@link WeaponFamily}, so the
 * count is a consequence of the design rather than a number someone typed and then had to keep
 * true. Change a family and the item set changes; forget to change one and
 * {@code WeaponCatalogueTest} says so before a player does.</p>
 *
 * <p>The two copper materials are the only items here that are not weapons. They exist because the
 * design decided on its own copper set (DESIGN.md 5bis) rather than adopting Mojang's, and
 * because the ropera's crafting grid names a copper nugget as its second ingredient -- the
 * "copper tip" the design was missing a piece for.</p>
 */
public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CortesCombat.MODID);

    /**
     * The copper ingot is <b>vanilla's</b>, with our texture on it.
     *
     * <p>There was a {@code cortescombat:copper_ingot} here first, and it was wrong twice over.
     * It put two copper ingots in the world, so every tag, recipe and creative tab had to pick one
     * and a player holding the other was holding an item nothing could use. And it was a second
     * economy rather than a reskin, which is not what a copper tier is.</p>
     *
     * <p>So there is no item here at all. {@code assets/minecraft/models/item/copper_ingot.json}
     * points vanilla's item at our texture, and every reference in the mod reads
     * {@code Items.COPPER_INGOT}. A mod can ship a file under the vanilla namespace because the
     * resource packs stack and the mod's is applied after the game's, which is the only way to
     * reskin an item that is not ours.</p>
     *
     * <p>The texture itself is unchanged and still lives at
     * {@code assets/cortescombat/textures/item/copper_ingot.png}.</p>
     */
    /**
     * The ropera's second ingredient on every metal tier.
     *
     * <p>A nugget rather than an ingot, and that is not a saving: the grid has exactly one such
     * cell, and nine nuggets next to the ingot is the recipe Mojang uses for its own copper gear.
     * It is also what makes the ropera the cheapest metal weapon in the set, which is the price of
     * the narrowest cone in the game.</p>
     *
     * <p><b>Vanilla has no copper nugget.</b> {@code Items} in 1.21.1 has gold and iron nuggets and
     * no copper equivalent, and the vanilla jar ships no copper nugget model or texture either. So
     * this one really is an item we register, and it is the only reason the ropera's tip is a
     * nugget: it is the only metal tier whose tip material had to be invented.</p>
     */
    public static final DeferredItem<Item> COPPER_NUGGET =
            ITEMS.registerSimpleItem("copper_nugget", new Item.Properties());

    /**
     * The arcabuz: the thirty-first weapon, and not one of the catalogue's thirty.
     *
     * <p><b>Registered by hand because it is not a (family, material) pair.</b> Every other
     * weapon in this class comes out of the loop below, and that loop is the property the whole
     * catalogue rests on: thirty items because five shapes times an uneven set of materials
     * exist. A firearm is one item with one set of numbers, and forcing it into a family would
     * have meant six identical registrations and a crafting grid nobody drew.</p>
     *
     * <p>So it sits beside the loop, and it gets a {@link
     * com.cortes.combat.core.weapon.WeaponProfile} of its own -- which is what the four tables
     * are keyed by, and {@code WeaponTablesTest} requires a row in all four for every profile.</p>
     *
     * <p>Deliberately <b>not</b> added to {@code #minecraft:swords} by the tag provider. It is
     * not a blade, and that tag exists so vanilla's tag-driven code gets a truthful answer; the
     * one thing it does for us is the derivation's fallback, and that is never reached because
     * the profile component is on the item.</p>
     */
    public static final DeferredItem<ArcabuzItem> ARCABUZ =
            ITEMS.registerItem("arcabuz", ArcabuzItem::of);

    /**
     * The firestone: one explosive ball, and the whole price of a shot.
     *
     * <p>Neither a weapon nor a material, and it is the second item in this class that is neither
     * because the design asks for it: the arcabuz spends one of these per shot, which is what
     * turns "wait a second" from a delay into a cost.</p>
     *
     * <p>A plain item with no components, because nothing about it is read by the combat code.
     * The gun asks the inventory for one and spends one; the rest of the mod never says the
     * word.</p>
     */
    public static final DeferredItem<Item> FIRESTONE =
            ITEMS.registerSimpleItem("firestone", new Item.Properties());

    /**
     * The dead star: the nether star a reactor consumes, once it is spent.
     *
     * <p><b>Registered now, unused for now.</b> It is phase two's currency -- the nether star goes
     * into the reactor's second slot and this is what comes back out -- and the item exists at
     * registration so the texture the designer drew has a model and the atlas stitches it. An item
     * with no behaviour is still an item; giving it a use is a later round.</p>
     */
    public static final DeferredItem<Item> DEAD_STAR =
            ITEMS.registerSimpleItem("dead_star", new Item.Properties());

    /** La Larvikita: la piedra magica que aparece en los cofres de cueva. (o_o) */
    public static final DeferredItem<LarvikitaItem> LARVIKITA =
            ITEMS.registerItem("larvikita", LarvikitaItem::of);

    /**
     * La lente de amatista: se monta en el Colimador y rinde ochocientos usos. (o_o)
     * El item apila y el saldo vive en el componente del arma, porque una pila de lentes con
     * durabilidad propia no puede apilar en ninguna de las dos patas. (^_^)
     */
    public static final DeferredItem<Item> LENTE_AMATISTA =
            ITEMS.registerSimpleItem("lente_amatista", new Item.Properties());

    /**
     * El Colimador: el taladro laser de Larvikita. (o_o)
     *
     * <p><b>Sin perfil de arma, a proposito.</b> Su verbo no es un golpe: es el boton derecho
     * sostenido, que ya viaja en {@code SpecialHeldPayload} como el de cualquier arma, y el rayo
     * mina y dana a la vez. El item solo aporta la encantabilidad. (^_^)</p>
     */
    public static final DeferredItem<ColimadorItem> COLIMADOR =
            ITEMS.registerItem("colimador", properties -> ColimadorItem.of(properties
                    .component(ModComponents.VIEWMODEL_PROFILE.get(),
                            com.cortes.combat.viewmodel.ViewModelDefaults.colimador())));

    /**
     * The core of the Warden: the material of the gloves' best tier, and the only thing in the
     * game that is not made of metal somebody mines.
     *
     * <p><b>The Warden drops it.</b> That is the whole point of the tier: the best gauntlets
     * are not craftable from ore, they are something you go and get. The core is a plain item
     * with no components, because nothing about it is read by the combat code -- it is an
     * ingredient and a trophy.</p>
     */
    public static final DeferredItem<Item> WARDEN_CORE =
            ITEMS.registerSimpleItem("warden_core", new Item.Properties());

    /**
     * El Kit de Mejora de Ballesta: un item y seis mejoras, separadas por su componente. (o_o)
     *
     * <p>Sin durabilidad y sin nada mas: es una pieza de herreria, como la Firestone es una pieza
     * de arcabuz. Lo que hace vive en la tabla de {@code CrossbowModule}, no en el item.</p>
     */
    public static final DeferredItem<CrossbowModuleItem> CROSSBOW_MODULE =
            ITEMS.registerItem("crossbow_module", CrossbowModuleItem::new, new Item.Properties().stacksTo(8));

    /** La Plantilla de Refuerzo de Ballesta: un item y cuatro niveles. (o_o) */
    public static final DeferredItem<com.cortes.combat.item.CrossbowTemplateItem> CROSSBOW_TEMPLATE =
            ITEMS.registerItem("crossbow_template",
                    com.cortes.combat.item.CrossbowTemplateItem::new);

    /** La RAM: la moneda del vendedor IA, cae de los furros. (o_o) */
    public static final DeferredItem<Item> RAM =
            ITEMS.registerSimpleItem("ram", new Item.Properties());

    /** El Balsamo Antiamor: baja tres corazones de amor de un sorbo. (^o^) */
    public static final DeferredItem<com.cortes.combat.furfun.BalsamoAntiamorItem> BALSAMO_ANTIAMOR =
            ITEMS.registerItem("balsamo_antiamor", com.cortes.combat.furfun.BalsamoAntiamorItem::new);

    /** El Invocador de Helluva Bunny: se compra al vendedor por una buena pila de RAM. (o_o) */
    public static final DeferredItem<com.cortes.combat.furfun.HelluvaInvocadorItem> INVOCADOR_HELLUVA =
            ITEMS.registerItem("helluva_invocador",
                    com.cortes.combat.furfun.HelluvaInvocadorItem::new);

    /** Los cinco juguetes unicos que vende el robot. (o_o) */
    public static final DeferredItem<com.cortes.combat.furfun.SombreroAlibabaItem> SOMBRERO_ALIBABA =
            ITEMS.registerItem("sombrero_alibaba",
                    com.cortes.combat.furfun.SombreroAlibabaItem::new,
                    new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.cortes.combat.furfun.MicrofonoNapoleocoItem> MICROFONO_NAPOLEOCO =
            ITEMS.registerItem("microfono_napoleoco",
                    com.cortes.combat.furfun.MicrofonoNapoleocoItem::new,
                    new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.cortes.combat.furfun.MechaAntonietaItem> MECHA_ANTONIETA =
            ITEMS.registerItem("mecha_antonieta",
                    com.cortes.combat.furfun.MechaAntonietaItem::new,
                    new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.cortes.combat.furfun.MandoVendedorItem> MANDO_VENDEDOR =
            ITEMS.registerItem("mando_vendedor",
                    com.cortes.combat.furfun.MandoVendedorItem::new,
                    new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.cortes.combat.furfun.PaqueteSorpresaItem> PAQUETE_SORPRESA =
            ITEMS.registerItem("paquete_sorpresa",
                    com.cortes.combat.furfun.PaqueteSorpresaItem::new,
                    new Item.Properties().stacksTo(1));

    private static final Map<String, DeferredItem<? extends Item>> WEAPONS = new LinkedHashMap<>();

    static {
        // Built in family order then material order, so the registry listing a developer reads is
        // in the shape of the catalogue rather than in the shape of a HashMap.
        for (WeaponFamily family : WeaponFamily.values()) {
            for (WeaponMaterial material : family.materialsInOrder()) {
                registerWeapon(family, material);
            }
        }
    }

    private static void registerWeapon(WeaponFamily family, WeaponMaterial material) {
        String name = family.itemName(material);
        // **Los guanteletes NO son una espada, y no por capricho.** Aunque ahora se gastan como
        // todo el catalogo, siguen teniendo su propia clase `GloveItem` (nombre del Guardian,
        // atributos con el factor x0.8 y las reglas de manos duales); `CortesWeaponItem` extiende
        // `SwordItem` y los confundiria con una espada para categorias y hooks ajenos. (o_o)
        if (family != WeaponFamily.GUANTES) {
            DeferredItem<CortesWeaponItem> item = ITEMS.registerItem(name,
                    properties -> CortesWeaponItem.of(family, material));
            WEAPONS.put(name, item);
            return;
        }
        DeferredItem<com.cortes.combat.item.GloveItem> item = ITEMS.registerItem(name,
                properties -> com.cortes.combat.item.GloveItem.of(family, material));
        WEAPONS.put(name, item);
    }

    /**
     * The items that carry a weapon profile, in catalogue order.
     *
     * <p>Exposed as a list rather than as the map so that a caller iterating it -- the creative
     * tab, the datagen, {@code /cc weapons} -- cannot reorder it by touching the map.</p>
     */
    public static List<DeferredItem<? extends Item>> weapons() {
        return List.copyOf(WEAPONS.values());
    }

    public static DeferredItem<? extends Item> weapon(String name) {
        DeferredItem<? extends Item> item = WEAPONS.get(name);
        if (item == null) {
            throw new IllegalArgumentException("no weapon called " + name + ", have " + WEAPONS.keySet());
        }
        return item;
    }

    /** The icon for the creative tab: the family's stone version, or the first one it has. */
    public static ItemStack tabIcon() {
        WeaponFamily first = WeaponFamily.values()[0];
        WeaponMaterial material = first.existsIn(WeaponMaterial.STONE)
                ? WeaponMaterial.STONE
                : first.materialsInOrder().iterator().next();
        // Cast to ItemLike explicitly: a DeferredItem is both an ItemLike and a Holder<Item>, so
        // new ItemStack(holders.get(...)) is ambiguous and the compiler says so.
        ItemLike like = WEAPONS.get(first.itemName(material));
        return new ItemStack(like);
    }

    private ModItems() {
    }
}
