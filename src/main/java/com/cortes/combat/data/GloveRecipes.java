package com.cortes.combat.data;

import com.cortes.combat.platform.ResourceIds;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.WeaponMaterial;
import com.cortes.combat.registry.ModItems;
import com.cortes.combat.registry.ModTools;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderLookup;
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
import com.cortes.combat.core.crafting.ShiftableShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.neoforged.neoforge.common.conditions.WithConditions;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The gloves of the Warden: the one recipe of the family that cannot come out of the loop.
 *
 * <h2>The grid</h2>
 *
 * <pre>
 *   XX
 *   C
 * </pre>
 *
 * <p>Two echo shards and the core of the Warden, in the shape of the family's own grid with one
 * cell changed: the third plate of metal is the core instead. That is the whole economy of the
 * tier in three cells -- the Warden tier asks for the deep dark's own shard, and the thing that
 * makes it the best pair in the game is the part that is not metal.</p>
 *
 * <h2>Why it is not the catalogue's loop</h2>
 *
 * <p>The same reason the arcabuz's and the firestone's are not: a provider whose job is "loop
 * the families by material" cannot hold one recipe with one ingredient that exists in a single
 * tier. The core has no cell in {@code WeaponShape}, because a grid is shared by six tiers and
 * the core is in one of them.</p>
 *
 * <p>So the generic provider skips this pair (see
 * {@code WeaponFamily#recipeIsHandWritten}) and this one writes it. The other five tiers of the
 * gloves come out of the loop like every other weapon in the mod.</p>
 *
 * <p><b>And the recipe hands out two.</b> A guante is half a pair: the player needs one in
 * each hand, and a recipe that gives one at a time makes the second one a second trip to the
 * bench for no reason.</p>
 */
public final class GloveRecipes implements DataProvider {

    private static final Map<Character, Ingredient> KEY = new LinkedHashMap<>();

    static {
        // **Echo shards y no netherite**: el pedido cambio el material del crafteo al eco del
        // Warden. El nucleo sigue siendo la pieza que no es metal. (o_o)
        KEY.put('X', Ingredient.of(Items.ECHO_SHARD));
        // The core. The one ingredient in the game that is not a metal.
        KEY.put('C', Ingredient.of(ModItems.WARDEN_CORE.get()));
    }

    /**
     * The grid, with the empty cell written as a space.
     *
     * <p>{@code #} is not "empty" for Minecraft: it is a symbol with no entry in the key, and
     * the recipe fails to load with an error that names the character instead of the recipe.
     * The empty cell is a space.</p>
     */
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
        return registries.thenCompose(provider -> CompletableFuture.allOf(
                DataProvider.saveStable(cached, provider, Recipe.CONDITIONAL_CODEC,
                        Optional.of(new WithConditions<>(recipe())),
                        recipePath()),
                advancement(cached, provider)));
    }

    private static ShapedRecipe recipe() {
        Item result = ModItems.weapon(
                WeaponFamily.GUANTES.itemName(WeaponMaterial.WARDEN)).get();
        return new ShiftableShapedRecipe("", CraftingBookCategory.EQUIPMENT,
                ShapedRecipePattern.of(KEY, PATTERN),
                new ItemStack(result, WeaponFamily.GUANTES.stackSize()), true);
    }

    private Path recipePath() {
        return output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe")
                .json(ResourceIds.rl("warden_guantes"));
    }

    /**
     * The recipe book entry, unlocked by holding an echo shard.
     *
     * <p>Not by holding the core: the core is the reward of a Warden kill, and a player who
     * already has one is going to craft the gloves without ever opening the book. The echo shard
     * is the moment the recipe becomes <em>possible</em>, which is when the book should say
     * something.</p>
     */
    private CompletableFuture<?> advancement(CachedOutput cached,
                                             HolderLookup.Provider registries) {
        ResourceLocation id = ResourceIds.rl("warden_guantes");
        ItemStack shown = new ItemStack(ModItems.weapon(
                WeaponFamily.GUANTES.itemName(WeaponMaterial.WARDEN)).get());

        Advancement advancement = Advancement.Builder.recipeAdvancement()
                .parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT)
                .display(new DisplayInfo(shown,
                        Component.translatable("item.cortescombat.warden_guantes"),
                        Component.translatable("advancements.cortescombat.familia.guantes"),
                        Optional.empty(),
                        AdvancementType.TASK,
                        false, false, true))
                .addCriterion("has_echo_shard", has(Items.ECHO_SHARD))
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
        return CortesCombat.MODID + ":recipes/warden_guantes";
    }
}
