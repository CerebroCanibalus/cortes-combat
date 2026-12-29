package com.cortes.combat.furfun;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Arma el {@code ItemStack} real de una oferta: item, cantidad, encantamientos y pocion. (o_o)
 *
 * <p>Lo usan los dos lados: el servidor para entregar lo comprado y el cliente para el icono y el
 * nombre de la fila. (^o^)</p>
 */
public final class VendorStacks {

    private VendorStacks() {
    }

    public static ItemStack stackFor(VendorOffers.Offer offer, RegistryAccess registries) {
        ResourceLocation id = ResourceLocation.tryParse(offer.itemId());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
        ItemStack stack = new ItemStack(item, Math.max(1, offer.count()));
        for (VendorOffers.EnchantSpec spec : offer.enchantments()) {
            ResourceLocation enchantId = ResourceLocation.tryParse(spec.id());
            if (enchantId == null) {
                continue;
            }
            var registry = registries.registryOrThrow(Registries.ENCHANTMENT);
            var holder = registry.getHolder(ResourceKey.create(Registries.ENCHANTMENT, enchantId));
            if (holder.isPresent() && spec.level() > 0) {
                stack.enchant(holder.get(), spec.level());
            }
        }
        if (offer.potionId() != null) {
            ResourceLocation potionId = ResourceLocation.tryParse(offer.potionId());
            if (potionId != null) {
                var registry = registries.registryOrThrow(Registries.POTION);
                var holder = registry.getHolder(ResourceKey.create(Registries.POTION, potionId));
                if (holder.isPresent()) {
                    Holder<Potion> potion = holder.get();
                    stack.set(DataComponents.POTION_CONTENTS, new PotionContents(potion));
                }
            }
        }
        return stack;
    }
}
