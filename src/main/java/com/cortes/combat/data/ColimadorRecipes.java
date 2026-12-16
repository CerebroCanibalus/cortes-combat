package com.cortes.combat.data;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.core.crafting.ShiftableShapedRecipe;
import com.cortes.combat.platform.ResourceIds;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.special.AstralRules;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.conditions.WithConditions;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Las dos recetas del Colimador: la lente y el arma. (o_o)
 *
 * <p><b>La lente:</b> cuatro pepitas de oro en las esquinas y cinco cristales de amatista en
 * el resto dan dos lentes. <b>El arma:</b> Larvikita, una lente, tres lingotes de cobre y un
 * bloque de redstone; el resultado sale con la lente ya cargada, porque la receta la gasto.
 * (^_^)</p>
 */
public final class ColimadorRecipes implements DataProvider {

    private static final Map<Character, Ingredient> KEY = new LinkedHashMap<>();

    /** La forma: Larvikita arriba, la lente entre dos cobres y el redstone con el tercer cobre. (o_o) */
    private static final List<String> PATTERN = List.of("  L", "CAC", "RC ");

    /** Las pepitas de oro en las esquinas y amatista en el resto. (o_o) */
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
                lens(cached, provider),
                colimador(cached, provider)));
    }

    private CompletableFuture<?> lens(CachedOutput cached, HolderLookup.Provider provider) {
        ResourceLocation id = ResourceIds.rl("lente_amatista");
        ItemStack result = new ItemStack(ModItems.LENTE_AMATISTA.get(), 2);
        ShapedRecipe recipe = new ShapedRecipe("", CraftingBookCategory.MISC,
                ShapedRecipePattern.of(LENS_KEY, LENS_PATTERN), result);
        return CompletableFuture.allOf(
                DataProvider.saveStable(cached, provider, Recipe.CONDITIONAL_CODEC,
                        Optional.of(new WithConditions<>(recipe)),
                        output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe").json(id)),
                advancement(cached, provider, id, result,
                        "item.cortescombat.lente_amatista", "has_amethyst",
                        has(Items.AMETHYST_SHARD)));
    }

    private CompletableFuture<?> colimador(CachedOutput cached, HolderLookup.Provider provider) {
        ResourceLocation id = ResourceIds.rl("colimador");
        ItemStack result = new ItemStack(ModItems.COLIMADOR.get());
        // La receta gasto una lente: el arma nace con el saldo lleno. (o_o)
        WeaponData.setColimadorLens(result, AstralRules.LENS_USES);
        ShiftableShapedRecipe recipe = new ShiftableShapedRecipe("", CraftingBookCategory.EQUIPMENT,
                ShapedRecipePattern.of(KEY, PATTERN), result, true);
        return CompletableFuture.allOf(
                DataProvider.saveStable(cached, provider, Recipe.CONDITIONAL_CODEC,
                        Optional.of(new WithConditions<>(recipe)),
                        output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe").json(id)),
                advancement(cached, provider, id, result, "item.cortescombat.colimador",
                        "has_larvikita", has(ModItems.LARVIKITA.get())));
    }

    private CompletableFuture<?> advancement(CachedOutput cached, HolderLookup.Provider registries,
                                             ResourceLocation id, ItemStack icon, String titleKey,
                                             String criterion, Criterion<?> trigger) {
        Advancement advancement = Advancement.Builder.recipeAdvancement()
                .parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT)
                .display(new DisplayInfo(icon,
                        Component.translatable(titleKey),
                        Component.translatable("advancements.cortescombat.weapon"),
                        Optional.empty(),
                        AdvancementType.TASK,
                        false, false, true))
                .addCriterion(criterion, trigger)
                .rewards(AdvancementRewards.Builder.recipe(id))
                .build(id)
                .value();
        return DataProvider.saveStable(cached, registries, Advancement.CONDITIONAL_CODEC,
                Optional.of(new WithConditions<>(advancement)),
                output.createPathProvider(PackOutput.Target.DATA_PACK, "advancement").json(id));
    }

    private static Criterion<?> has(Item item) {
        return InventoryChangeTrigger.TriggerInstance.hasItems(
                ItemPredicate.Builder.item().of(item).build());
    }

    @Override
    public String getName() {
        return CortesCombat.MODID + ":recipes/colimador";
    }
}
