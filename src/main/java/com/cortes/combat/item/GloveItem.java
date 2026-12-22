package com.cortes.combat.item;

import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.registry.CortesTier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Los guanteletes: el par de guantes, y no una espada. (o_o)
 *
 * <p><b>Extiende {@code TieredItem} y no {@code SwordItem}.</b> Tienen su factor de
 * durabilidad propio (0.70: menos que la ropera y mas que la daga). {@code TieredItem} da la
 * durabilidad, la reparacion y el valor de encantamiento; seguir fuera de {@code SwordItem} los
 * mantiene fuera de la categoria de espada y conserva el nombre del Guardian y las reglas de
 * manos duales.</p>
 *
 * <p><b>Apilan de a dos sin tocar las properties.</b> La validacion de vanilla no deja un
 * item con durabilidad y MAX_STACK_SIZE mayor a uno, asi que el componente queda en 1 y esta
 * clase responde el stack de dos en {@code getMaxStackSize(ItemStack)} -- la puerta que las
 * pilas, las ranuras y las recetas consultan. La receta usa {@link WeaponFamily#stackSize()}
 * y entrega el par en una sola pila. Un par intacto se apila; dañado, vanilla ya no lo fusiona
 * ({@code ItemStack#isStackable}).</p>
 *
 * <p><b>Encantamientos genericos que les quedan bien:</b> Unbreaking, Mending y Vanishing (por
 * {@code #minecraft:enchantable/durability}), Sharpness/Smite/Bane por {@code blade}/{@code all}
 * y Knockback por {@code shove}. Los tags los ponen los proveedores de datos; esta clase solo
 * conserva su valor de encantamiento y su {@code isEnchantable}. (o_o)</p>
 */
public final class GloveItem extends TieredItem {

    private final WeaponFamily family;
    private final WeaponMaterial material;

    private GloveItem(WeaponFamily family, WeaponMaterial material,
                      Item.Properties properties) {
        super(CortesTier.of(material, family.durabilityFor(material)), properties);
        this.family = family;
        this.material = material;
    }

    /**
     * The properties of one exact pair, shared by every item that resolves to the same pair.
     * La durabilidad la pone {@code TieredItem} desde el tier con usos de la familia. (o_o)
     */
    public static Item.Properties propertiesFor(WeaponFamily family, WeaponMaterial material) {
        return com.cortes.combat.platform.WeaponData.tagWeapon(new Item.Properties()
                .attributes(attributesFor(family, material)), family);
    }

    private static ItemAttributeModifiers attributesFor(WeaponFamily family,
                                                        WeaponMaterial material) {
        // The same arithmetic as `SwordItem#createAttributes`, written out because this item is
        // not a sword and wants no sword tool component.
        //
        // **El factor del 20% va aqui y en el catalogo del balance, y en los dos sobre el
        // TOTAL** (la base 1.0 del jugador mas la familia mas el material): el numero que el
        // jugador lee es el total, y "un 20% menos" tiene que ser cierto del numero que se lee.
        // El modificador sale hacia atras: total x factor menos la base, porque la base es del
        // jugador y no es nuestra para escalarla.
        float total = 1.0F + family.attackDamage() + material.attackDamageBonus();
        float modifier = total * family.damageFactor() - 1.0F;
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(
                        Item.BASE_ATTACK_DAMAGE_ID, modifier,
                        AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(
                        Item.BASE_ATTACK_SPEED_ID, family.attackSpeedOffset(),
                        AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** The one and only way an item of this kind is built. */
    public static GloveItem of(WeaponFamily family, WeaponMaterial material) {
        return new GloveItem(family, material, propertiesFor(family, material));
    }

    public WeaponFamily family() {
        return family;
    }

    public WeaponMaterial material() {
        return material;
    }

    /** The profile every other system asks about, which this item fixes at creation. */
    public WeaponProfile profile() {
        return family.profile();
    }

    /**
     * El nombre del guantelete del Guardian, <b>en su color</b>. (o_o)
     *
     * <p>Es el unico par del sexto tier y el unico que se consigue con un Warden: el color
     * en el nombre es la senal de que no es un guantelete mas. El resto de los tiers se
     * queda en el color de su rareza. (o_o)</p>
     */
    @Override
    public Component getName(ItemStack stack) {
        Component name = super.getName(stack);
        return material == WeaponMaterial.WARDEN ? name.copy().withStyle(WARDEN_NAME) : name;
    }

    /** El verde-teal del Warden: el color de la escultura, no el de una rareza. (o_o) */
    private static final Style WARDEN_NAME =
            Style.EMPTY.withColor(TextColor.fromRgb(0xFF3DD6C4));

    /** La encantabilidad del tier, la misma que el resto de las armas del material. (o_o) */
    @Override
    public int getEnchantmentValue() {
        return material.enchantmentValue();
    }

    /**
     * El stack de dos: el componente MAX_STACK_SIZE queda en 1 porque vanilla no deja
     * durabilidad y pila juntas, y esta puerta devuelve el stack de la familia. (o_o)
     */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return family.stackSize();
    }

    /** Un guantelete se encanta como cualquier arma. (o_o) */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    /** El tier con los usos de esta familia, para el yunque y el tooltip. (o_o) */
    public CortesTier tier() {
        return CortesTier.of(material, family.durabilityFor(material));
    }
}
