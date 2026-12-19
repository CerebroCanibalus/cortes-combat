package com.cortes.combat.platform;

import com.cortes.combat.core.weapon.ChargeProfile;
import com.cortes.combat.core.weapon.GuardProfile;
import com.cortes.combat.core.weapon.KnockbackProfile;
import com.cortes.combat.core.weapon.ReachProfile;
import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.ArcabuzItem;
import com.cortes.combat.item.CortesWeaponItem;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.AmmoProfile;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.state.ArcabuzState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The 1.20.1 twin of the item-data facade. Same questions, answered without components.
 *
 * <p><b>Statics come from the item class, dynamics from NBT, and the tables cover the
 * rest</b> -- which is exactly the three layers the shared side already had (component, pack,
 * table), minus the first. A registration-time component was a claim the item made about
 * itself ("I am a ropera"), and the claim is still written down: it now lives in the item's
 * own class ({@code ArcabuzItem} is an arcabuz the way a class is anything) instead of in a
 * component the game attaches. The read side asks the class and the write side never existed
 * for statics, so nothing is lost and nothing is invented.</p>
 *
 * <p>Charge, reach, special, knockback, viewmodel and ammo have no per-stack source here and
 * return null, the way a stack without those components always did: the callers fall back to
 * tables and packs unchanged. The arcabuz's chamber is the one genuinely mutable value and
 * rides in the {@code cortescombat} sub-tag, encoded with the same codec the attachment used,
 * so a save written by either leg reads the same state. (⌒‿⌒)</p>
 */
public final class WeaponData {

    private WeaponData() {
    }

    public static WeaponProfile weaponProfile(ItemStack stack) {
        if (stack.getItem() instanceof ArcabuzItem) {
            return WeaponProfile.ARCABUZ;
        }
        if (stack.getItem() instanceof CortesWeaponItem weapon) {
            return weapon.family().profile();
        }
        return null;
    }

    public static ChargeProfile chargeProfile(ItemStack stack) {
        return null;
    }

    public static ReachProfile reachProfile(ItemStack stack) {
        return null;
    }

    public static SpecialType special(ItemStack stack) {
        return null;
    }

    public static KnockbackProfile knockbackProfile(ItemStack stack) {
        return null;
    }

    public static ReachProfile shotReach(ItemStack stack) {
        // **Declara, no resuelve.** El cono del disparo lo resuelve `WeaponStats.of` (pack >
        // tabla); devolver la tabla aca la hacia ganar sobre el pack y el `shot:` del YAML nunca
        // se leia. Ninguna arma nuestra lo declara por item, asi que no hay nada que contestar. (o_o)
        return null;
    }

    public static GuardProfile guardProfile(ItemStack stack) {
        if (stack.getItem() instanceof ArcabuzItem) {
            return GuardProfile.NONE;
        }
        if (stack.getItem() instanceof CortesWeaponItem weapon) {
            return weapon.family().guard();
        }
        return null;
    }

    public static com.cortes.combat.viewmodel.ViewModelProfile viewmodelProfile(ItemStack stack) {
        // **El Colimador se contesta por su clase**, como el arcabuz: este item no tiene molde de
        // arma (no hay fila de `WeaponProfile`) y su pose es propia. (o_o)
        if (stack.getItem() instanceof com.cortes.combat.item.ColimadorItem) {
            return com.cortes.combat.viewmodel.ViewModelDefaults.colimador();
        }
        return null;
    }

    public static AmmoProfile ammoProfile(ItemStack stack) {
        return null;
    }

    /**
     * Whether two stacks are the same item with the same data.
     *
     * <p>1.20.1 spells the data "tags": same question as the shared twin, same answer.</p>
     */
    public static boolean sameStack(ItemStack stack, ItemStack other) {
        return ItemStack.isSameItemSameTags(stack, other);
    }

    public static ArcabuzState arcabuzState(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        if (!root.contains("arcabuz")) {
            return null;
        }
        return ArcabuzState.CODEC.parse(NbtOps.INSTANCE, root.get("arcabuz")).result().orElse(null);
    }

    public static void setArcabuzState(ItemStack stack, ArcabuzState state) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        root.put("arcabuz", ArcabuzState.CODEC.encodeStart(NbtOps.INSTANCE, state)
                .getOrThrow(false, s -> {
                }));
        stack.getOrCreateTag().put("cortescombat", root);
    }

    /**
     * Registration-time claims the 1.20.1 item cannot carry on itself. The read side above
     * asks the item class instead, so these are deliberate no-ops and not forgotten writes:
     * writing NBT here would stamp every fresh stack with defaults its table row already
     * provides, and a default written down is a default that can go stale.
     */
    /** El kit de una ballesta, en el sub-tag que ya guarda el estado del arcabuz. (o_o) */
    public static com.cortes.combat.ranged.CrossbowModule crossbowModule(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        return com.cortes.combat.ranged.CrossbowModule.byId(root.getString("module"));
    }

    public static void setCrossbowModule(ItemStack stack,
                                         com.cortes.combat.ranged.CrossbowModule module) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        root.putString("module", module == null ? "none" : module.id());
        stack.getOrCreateTag().put("cortescombat", root);
    }

    /** El nivel de refuerzo de la ballesta o de la plantilla (NBT en 1.20.1). (o_o) */
    public static int crossbowLevel(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        return root.getInt("level");
    }

    /** Guarda el nivel de refuerzo en la ballesta o en la plantilla. (o_o) */
    public static void setCrossbowLevel(ItemStack stack, int level) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        root.putInt("level", level);
        stack.getOrCreateTag().put("cortescombat", root);
    }

    /** La postura activa, en el mismo sub-tag que ya guarda el estado del arcabuz. (o_o) */
    public static com.cortes.combat.stance.ActiveStance activeStance(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        if (!root.contains("stance")) {
            return null;
        }
        return com.cortes.combat.stance.ActiveStance.CODEC
                .parse(NbtOps.INSTANCE, root.get("stance")).result().orElse(null);
    }

    public static void setActiveStance(ItemStack stack,
                                       com.cortes.combat.stance.ActiveStance active) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        if (active == null) {
            root.remove("stance");
        } else {
            root.put("stance", com.cortes.combat.stance.ActiveStance.CODEC
                    .encodeStart(NbtOps.INSTANCE, active).getOrThrow(false, s -> {
                    }));
        }
        stack.getOrCreateTag().put("cortescombat", root);
    }

    /** Los usos que le quedan a la lente del Colimador, en el sub-tag de siempre. (o_o) */
    public static int colimadorLens(ItemStack stack) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        return root.getInt("colimador_lens");
    }

    /** Guarda el saldo de la lente en el Colimador. (o_o) */
    public static void setColimadorLens(ItemStack stack, int uses) {
        CompoundTag root = stack.getOrCreateTag().getCompound("cortescombat");
        root.putInt("colimador_lens", Math.max(0, uses));
        stack.getOrCreateTag().put("cortescombat", root);
    }

    public static Item.Properties tagArcabuz(Item.Properties properties) {
        return properties;
    }

    public static Item.Properties tagWeapon(Item.Properties properties, WeaponFamily family) {
        return properties;
    }
}
