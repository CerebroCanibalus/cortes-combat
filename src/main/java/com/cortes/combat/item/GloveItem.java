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
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * The gloves: a pair of gauntlets, and NOT a sword.
 *
 * <p><b>Why they are not a {@code SwordItem}.</b> Because vanilla does not allow it, and the
 * reason is in {@code TieredItem}'s constructor: it calls
 * {@code properties.durability(tier.getUses())} on whatever properties it is given. That call
 * writes the {@code MAX_STACK_SIZE} component with a one, and an item that has durability
 * cannot have a stack size above one (verified in the 1.21.1 sources,
 * {@code Item.Properties#validateComponents}: "Item cannot have both durability and be
 * stackable"}).</p>
 *
 * <p>So a sword always stacks to one, always wears out, and -- because
 * {@code Item#isEnchantable} asks for a stack size of one -- is always enchantable. The General
 * asked for a pair of gauntlets that <b>stack in two</b>, and that is only possible with an item
 * that is not a tiered item.</p>
 *
 * <p><b>And the enchantments stay.</b> The one rule that had to be bent is
 * {@code Item#isEnchantable}, which vanilla defines as "a stack of one with durability": a pair
 * of gauntlets in one slot is neither, and the table would refuse them. This class says yes,
 * and the enchantments of the mod work on the gloves exactly as they work on everything else.
 * The ones that do nothing are the vanilla durability ones -- Unbreaking and Mending -- because
 * gauntlets here do not wear out.</p>
 *
 * <p><b>The damage and the tempo are the family's</b>, with the material's bonus on top, the
 * same arithmetic every other weapon in the mod uses.</p>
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

    /** The properties of one exact pair, shared by every item that resolves to the same pair. */
    public static Item.Properties propertiesFor(WeaponFamily family, WeaponMaterial material) {
        return com.cortes.combat.platform.WeaponData.tagWeapon(new Item.Properties()
                // **El stack de dos, y sin durabilidad.** Son las dos mitades de la misma regla
                // de vanilla: un item con durabilidad apila de a uno, y uno que apila de a dos
                // no se puede encantar. Los guanteletes eligen el stack de dos y renuncian a
                // wear.
                .stacksTo(family.stackSize())
                .attributes(attributesFor(family, material)), family);
    }

    private static ItemAttributeModifiers attributesFor(WeaponFamily family,
                                                        WeaponMaterial material) {
        // The same arithmetic as `SwordItem#createAttributes`, written out because this item is
        // not a tiered item and has no tier to ask.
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

    /**
     * The enchantability of the tier.
     *
     * <p>The material's own number, the same one every other weapon of the tier carries. Without
     * this the table would price a pair of gauntlets as if it were a stick.</p>
     */
    @Override
    public int getEnchantmentValue() {
        return material.enchantmentValue();
    }

    /**
     * Whether the table will take them.
     *
     * <p><b>Vanilla says "a stack of one with durability", and a pair of gauntlets is
     * neither.</b> The General asked for a pair that stacks in two, and a pair that stacks in
     * two cannot be enchanted by the vanilla rule. This class says yes: the enchantments of the
     * mod are a big part of what a weapon is here, and losing all of them over the shape of a
     * stack would be a worse trade than the one this class makes.</p>
     *
     * <p>What does not work is the vanilla durability enchantments -- Unbreaking and Mending --
     * because the gloves do not wear out. The forty two of the mod do not care.</p>
     */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return true;
    }

    /** The tier, for the anvil and the tooltip. The gloves never wear, but the tier is the tier. */
    public CortesTier tier() {
        return CortesTier.of(material);
    }
}
