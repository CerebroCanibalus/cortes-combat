package com.cortes.combat.data;

import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.special.AstralRules;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * La pata 1.20.1 de las dos recetas del Colimador, con carpetas plurales y JSON a mano. (o_o)
 * La lente sale de cuatro pepitas de oro en las esquinas y cinco cristales de amatista; el arma
 * lleva Larvikita, la lente, tres cobres y un bloque de redstone, y nace con la lente cargada en
 * su NBT. (^_^)
 */
public final class ColimadorRecipes implements DataProvider {

    private static final Map<Character, Ingredient> KEY = new LinkedHashMap<>();
    private static final List<String> PATTERN = List.of("  L", "CAC", "RC ");
    private static final Map<Character, Ingredient> LENS_KEY = new LinkedHashMap<>();
    private static final List<String> LENS_PATTERN = List.of("GAG", "AAA", "GAG");

    static {
        KEY.put('L', Ingredient.of(ModItems.LARVIKITA.get()));
        KEY.put('A', Ingredient.of(ModItems.LENTE_AMATISTA.get()));
        KEY.put('C', Ingredient.of(Items.COPPER_INGOT));
        KEY.put('R', Ingredient.of(Items.REDSTONE_BLOCK));
        LENS_KEY.put('G', Ingredient.of(Items.GOLD_NUGGET));
        LENS_KEY.put('A', Ingredient.of(Items.AMETHYST_SHARD));
    }

    private final PackOutput output;
    private final CompletableFuture<HolderLookup.Provider> registries;

    public ColimadorRecipes(PackOutput output,
                            CompletableFuture<HolderLookup.Provider> registries) {
        this.output = output;
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cached) {
        return registries.thenCompose(provider -> CompletableFuture.allOf(
                lens(cached),
                colimador(cached)));
    }

    private CompletableFuture<?> lens(CachedOutput cached) {
        ResourceLocation id = RecipeJson.rl("lente_amatista");
        ItemStack result = new ItemStack(ModItems.LENTE_AMATISTA.get(), 2);
        com.google.gson.JsonObject recipe = RecipeJson.shaped(
                "minecraft:crafting_shaped", CraftingBookCategory.MISC, "",
                LENS_PATTERN, LENS_KEY, result, true);
        com.google.gson.JsonObject advancement = RecipeJson.advancement(
                result, "item.cortescombat.lente_amatista", "advancements.cortescombat.weapon",
                id, "has_amethyst", RecipeJson.hasItems(Items.AMETHYST_SHARD));
        return CompletableFuture.allOf(
                RecipeJson.write(output, cached, id, "recipes", recipe),
                RecipeJson.write(output, cached, id, "advancements", advancement));
    }

    private CompletableFuture<?> colimador(CachedOutput cached) {
        ResourceLocation id = RecipeJson.rl("colimador");
        ItemStack result = new ItemStack(ModItems.COLIMADOR.get());
        // La lente viaja en el NBT del resultado, que es como 1.20.1 guarda el dato. (o_o)
        WeaponData.setColimadorLens(result, AstralRules.LENS_USES);
        com.google.gson.JsonObject recipe = RecipeJson.shaped(
                "cortescombat:shiftable_shaped", CraftingBookCategory.EQUIPMENT, "",
                PATTERN, KEY, result, true);
        com.google.gson.JsonObject advancement = RecipeJson.advancement(
                result, "item.cortescombat.colimador", "advancements.cortescombat.weapon",
                id, "has_larvikita", RecipeJson.hasItems(ModItems.LARVIKITA.get()));
        return CompletableFuture.allOf(
                RecipeJson.write(output, cached, id, "recipes", recipe),
                RecipeJson.write(output, cached, id, "advancements", advancement));
    }

    @Override
    public String getName() {
        return "cortescombat:recipes/colimador";
    }
}
