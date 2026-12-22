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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import com.google.common.collect.ImmutableMultimap;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Los guanteletes de la pata 1.20.1: el par de guantes, no una espada. (o_o)
 *
 * <p><b>Extiende {@code TieredItem} y no {@code SwordItem}.</b> La durabilidad la escribe
 * {@code TieredItem} desde el tier con los usos de la familia (factor 0.70: menos que la ropera
 * y mas que la daga). Apilan de a dos por {@code getMaxStackSize(ItemStack)}, sin llamar
 * {@code stacksTo} (que lanza con damage): el componente queda en 1 y la receta usa
 * {@link WeaponFamily#stackSize()} para entregar el par en una pila. Seguir fuera de
 * {@code SwordItem} mantiene el nombre del Guardian y las reglas de manos duales.</p>
 *
 * <p><b>Encantamientos genericos.</b> En 1.20.1 las categorias de vanilla miran la clase del
 * item (WEAPON pide {@code SwordItem}, BREAKABLE pide durabilidad), asi que los genericos que le
 * quedan bien se enumeran en {@link #canApplyAtEnchantingTable}: Unbreaking, Mending, Vanishing,
 * Sharpness, Smite, Bane of Arthropods y Knockback. Son los mismos que la pata 1.21.1 deja pasar
 * por sus tags. (o_o)</p>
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

    /** The properties of one exact pair; la durabilidad la pone el constructor de TieredItem. (o_o) */
    public static Item.Properties propertiesFor(WeaponFamily family, WeaponMaterial material) {
        return com.cortes.combat.platform.WeaponData.tagWeapon(new Item.Properties(), family);
    }

    /**
     * The two attributes with the project's exact numbers: family damage plus the material's
     * bonus, and the tempo offset straight from the family. (o_o)
     */
    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,
            AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        // **Mismo factor x0.8 que la pata 1.21.1, sobre el total.** El modificador sale hacia
        // atras porque la base 1.0 del jugador no es nuestra para escalarla; la pata vieja se
        // habia quedado sin el factor y pegaba de mas. (o_o)
        float total = 1.0F + family.attackDamage()
                + CortesTier.of(material).getAttackDamageBonus();
        float damage = total * family.damageFactor() - 1.0F;
        ImmutableMultimap.Builder<net.minecraft.world.entity.ai.attributes.Attribute,
                AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_UUID,
                "Weapon modifier", damage, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_UUID,
                "Weapon modifier", (double) family.attackSpeedOffset(),
                AttributeModifier.Operation.ADDITION));
        return builder.build();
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
     * El stack de dos: el componente maxStackSize queda en 1 porque vanilla no deja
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

    /**
     * Los genericos de vanilla que le quedan bien a un par de guanteletes. (o_o)
     *
     * <p>En 1.20.1 no existen los tags de encantamiento de 1.21.1; la categoria de vanilla es
     * {@code WEAPON -> SwordItem} y {@code BREAKABLE -> canBeDepleted}, asi que sin esta puerta
     * los guanteletes solo verian la durabilidad y nada de dano ni empuje. La lista es corta a
     * proposito: Unbreaking/Mending/Vanishing, Sharpness/Smite/Bane y Knockback.</p>
     */
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        if (enchantment == Enchantments.UNBREAKING
                || enchantment == Enchantments.MENDING
                || enchantment == Enchantments.VANISHING_CURSE
                || enchantment == Enchantments.SHARPNESS
                || enchantment == Enchantments.SMITE
                || enchantment == Enchantments.BANE_OF_ARTHROPODS
                || enchantment == Enchantments.KNOCKBACK) {
            return true;
        }
        return enchantment.category.canEnchant(this);
    }
}
