package com.cortes.combat.data;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The 1.20.1 body of the gloves of the Warden's recipe.
 *
 * <p>Same grid, same result, same two ingredients -- and the same three differences every
 * provider on this leg has: the folders are plural ({@code recipes}, {@code advancements}), the
 * files are hand-written JSON objects rather than vanilla's own codecs, and the recipe type is
 * the name of the serializer this mod registers.</p>
 *
 * <p>The grid and the why are in the shared twin.</p>
 */
public final class GloveRecipes implements DataProvider {

    private static final Map<Character, Ingredient> KEY = new LinkedHashMap<>();

    static {
        // **Echo shards y no netherite**: mismo cambio que el gemelo de 1.21.1. (o_o)
        KEY.put('X', Ingredient.of(Items.ECHO_SHARD));
        KEY.put('C', Ingredient.of(ModItems.WARDEN_CORE.get()));
    }

    private static final List<String> PATTERN = List.of("XX", "C ");

    private final PackOutput output;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public GloveRecipes(PackOutput output,
                        CompletableFuture<HolderLookup.Provider> registries) {
        this.output = output;
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cached) {
        return registries.thenCompose(provider -> {
            var id = RecipeJson.rl("warden_guantes");
            ItemStack result = new ItemStack(ModItems.weapon(
                    WeaponFamily.GUANTES.itemName(WeaponMaterial.WARDEN)).get(),
                    WeaponFamily.GUANTES.stackSize());
            com.google.gson.JsonObject recipe = RecipeJson.shaped(
                    "cortescombat:shiftable_shaped", CraftingBookCategory.EQUIPMENT, "",
                    PATTERN, KEY, result, true);
            com.google.gson.JsonObject advancement = RecipeJson.advancement(
                    result,
                    "item.cortescombat.warden_guantes",
                    "advancements.cortescombat.familia.guantes",
                    id, "has_echo_shard", RecipeJson.hasItems(Items.ECHO_SHARD));
            return CompletableFuture.allOf(
                    RecipeJson.write(output, cached, id, "recipes", recipe),
                    RecipeJson.write(output, cached, id, "advancements", advancement));
        });
    }

    @Override
    public String getName() {
        return CortesCombat.MODID + ":recipes/warden_guantes";
    }
}
