package com.cortes.combat.platform;

import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.registry.ModComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Every component this mod reads or writes on an item stack, named once, here.
 *
 * <p><b>Reads return null when the stack carries nothing, exactly like a missing component
 * did.</b> Every call site already falls back to tables (and packs) on null, so the facade
 * never decides, it only delivers: the same {@code null} a hand without a component always
 * gave. Writes only exist for the arcabuz's mutable state; everything else is baked at
 * registration and read back here.</p>
 *
 * <p>The 1.20.1 twin answers from the item class and from NBT instead, because 1.20.1 has no
 * components. Registration-time components ({@code ArcabuzItem.properties},
 * {@code CortesWeaponItem.propertiesFor}) go through {@code tagArcabuz}/{@code tagWeapon} so
 * the 1.20.1 leg can skip what it cannot spell. (⌒‿⌒)</p>
 */
public final class WeaponData {

    private WeaponData() {
    }

    public static com.cortes.combat.core.weapon.WeaponProfile weaponProfile(ItemStack stack) {
        return stack.get(ModComponents.WEAPON_PROFILE);
    }

    public static com.cortes.combat.core.weapon.ChargeProfile chargeProfile(ItemStack stack) {
        return stack.get(ModComponents.CHARGE_PROFILE);
    }

    public static com.cortes.combat.core.weapon.ReachProfile reachProfile(ItemStack stack) {
        return stack.get(ModComponents.REACH_PROFILE);
    }

    public static com.cortes.combat.core.weapon.SpecialType special(ItemStack stack) {
        return stack.get(ModComponents.SPECIAL);
    }

    public static com.cortes.combat.core.weapon.KnockbackProfile knockbackProfile(ItemStack stack) {
        return stack.get(ModComponents.KNOCKBACK_PROFILE);
    }

    public static com.cortes.combat.core.weapon.ReachProfile shotReach(ItemStack stack) {
        return stack.get(ModComponents.SHOT_REACH);
    }

    public static com.cortes.combat.core.weapon.GuardProfile guardProfile(ItemStack stack) {
        return stack.get(ModComponents.GUARD_PROFILE);
    }

    public static com.cortes.combat.viewmodel.ViewModelProfile viewmodelProfile(ItemStack stack) {
        return stack.get(ModComponents.VIEWMODEL_PROFILE);
    }

    public static com.cortes.combat.core.weapon.AmmoProfile ammoProfile(ItemStack stack) {
        return stack.get(ModComponents.AMMO_PROFILE);
    }

    /**
     * Whether two stacks are the same item with the same data.
     *
     * <p>1.21.1 spells the data "components" and 1.20.1 "tags"; the question is the same
     * ("is the held item still the one that claimed the press") and the answer has to be
     * too, so the version word lives here and not at the call site.</p>
     */
    public static boolean sameStack(ItemStack a, ItemStack b) {
        return ItemStack.isSameItemSameComponents(a, b);
    }

    public static com.cortes.combat.state.ArcabuzState arcabuzState(ItemStack stack) {
        return stack.get(ModComponents.ARCABUZ);
    }

    public static void setArcabuzState(ItemStack stack, com.cortes.combat.state.ArcabuzState state) {
        stack.set(ModComponents.ARCABUZ, state);
    }

    /**
     * El kit instalado en una ballesta, o {@code null} si no lleva ninguno.
     *
     * <p>Va por la fachada y no directo al componente: la pata de 1.20.1 no tiene componentes y
     * guarda el mismo dato en NBT. El llamador no tiene por que saber cual es cual. (o_o)</p>
     */
    public static com.cortes.combat.ranged.CrossbowModule crossbowModule(ItemStack stack) {
        return stack.get(ModComponents.CROSSBOW_MODULE);
    }

    public static void setCrossbowModule(ItemStack stack,
                                         com.cortes.combat.ranged.CrossbowModule module) {
        stack.set(ModComponents.CROSSBOW_MODULE, module);
    }

    /** El nivel de refuerzo de la ballesta o de la plantilla, 0..4. (o_o) */
    public static int crossbowLevel(ItemStack stack) {
        Integer level = stack.get(ModComponents.CROSSBOW_LEVEL);
        return level == null ? 0 : level;
    }

    /** Guarda el nivel de refuerzo en la ballesta o en la plantilla. (o_o) */
    public static void setCrossbowLevel(ItemStack stack, int level) {
        stack.set(ModComponents.CROSSBOW_LEVEL, level);
    }

    /**
     * La postura activa del arma, o {@code null} si nunca se cambio. (o_o)
     *
     * <p>Va por la fachada para que la pata de 1.20.1 guarde lo mismo en NBT. Un {@code null}
     * no es un error: es "nace en la stance por defecto del modo por defecto", y el resolver lo
     * completa sin escribir nada.</p>
     */
    public static com.cortes.combat.stance.ActiveStance activeStance(ItemStack stack) {
        return stack.get(ModComponents.ACTIVE_STANCE);
    }

    public static void setActiveStance(ItemStack stack,
                                       com.cortes.combat.stance.ActiveStance active) {
        stack.set(ModComponents.ACTIVE_STANCE, active);
    }

    /** Los usos que le quedan a la lente del Colimador; cero si no tiene o se agoto. (o_o) */
    public static int colimadorLens(ItemStack stack) {
        Integer lens = stack.get(ModComponents.COLIMADOR_LENS);
        return lens == null ? 0 : lens;
    }

    /** Guarda el saldo de la lente en el Colimador. (o_o) */
    public static void setColimadorLens(ItemStack stack, int uses) {
        stack.set(ModComponents.COLIMADOR_LENS, Math.max(0, uses));
    }

    public static Item.Properties tagArcabuz(Item.Properties properties) {
        // **El cono del disparo NO se hornea.** El componente `SHOT_REACH` existe para un arma
        // que de verdad declare un canon propio; horneando una copia de la tabla el item ganaba
        // sobre el pack y la clave `shot:` del YAML se leia como decoracion. Sin la copia la
        // cascada es la de todos los numeros: componente declarado > pack > tabla. (o_o)
        return properties
                .component(ModComponents.WEAPON_PROFILE.get(),
                        com.cortes.combat.core.weapon.WeaponProfile.ARCABUZ)
                .component(ModComponents.GUARD_PROFILE.get(),
                        com.cortes.combat.core.weapon.GuardProfile.NONE);
    }

    public static Item.Properties tagWeapon(Item.Properties properties, WeaponFamily family) {
        return properties
                .component(ModComponents.WEAPON_PROFILE.get(), family.profile())
                .component(ModComponents.GUARD_PROFILE.get(), family.guard());
    }
}
