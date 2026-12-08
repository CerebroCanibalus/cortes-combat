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

import com.google.common.collect.ImmutableMultimap;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The 1.20.1 body of the gloves: a pair of gauntlets that is NOT a sword.
 *
 * <p>Same rule as the shared twin and for the same reason: {@code TieredItem} writes the
 * durability into the properties, and an item with durability cannot have a stack size above
 * one in 1.21.1. The General asked for the pair to stack in two.</p>
 *
 * <p>1.20.1 has no components, so the two attributes are a hand-written multimap, exactly like
 * the 1.20.1 body of the sword.</p>
 */
public final class GloveItem extends Item {

    private final WeaponFamily family;
    private final WeaponMaterial material;

    private GloveItem(WeaponFamily family, WeaponMaterial material,
                      Item.Properties properties) {
        super(properties);
        this.family = family;
        this.material = material;
    }

    /** The properties of one exact pair. */
    public static Item.Properties propertiesFor(WeaponFamily family, WeaponMaterial material) {
        return com.cortes.combat.platform.WeaponData.tagWeapon(new Item.Properties()
                .stacksTo(family.stackSize()), family);
    }

    /**
     * The two attributes with the project's exact numbers: family damage plus the material's
     * bonus, and the tempo offset straight from the family.
     */
    @Override
    public com.google.common.collect.Multimap<net.minecraft.world.entity.ai.attributes.Attribute,
            AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) {
            return super.getDefaultAttributeModifiers(slot);
        }
        float damage = family.attackDamage() + CortesTier.of(material).getAttackDamageBonus();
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
     * El nombre del guantelete del Guardian, <b>en su color</b>.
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

    /** The enchantability of the tier. */
    @Override
    public int getEnchantmentValue() {
        return material.enchantmentValue();
    }

    /**
     * Whether the table will take them.
     *
     * <p>Vanilla's rule is "a stack of one with durability", and a pair of gauntlets is
     * neither. The 1.20.1 body of the shared rule.</p>
     */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }
}
