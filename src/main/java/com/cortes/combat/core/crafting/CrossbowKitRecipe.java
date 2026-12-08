package com.cortes.combat.core.crafting;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * La receta de herreria del Kit de Mejora: <b>ballesta + kit, sin plantilla</b>.
 *
 * <h2>Por que una receta propia</h2>
 *
 * <p>Porque una receta de vanilla no puede hacer lo que hace falta. El resultado de
 * {@code SmithingTransformRecipe} es un stack fijo escrito en el JSON, y aca el resultado tiene que
 * ser <b>la ballesta que entro</b>, con su durabilidad, su nombre y su modulo anterior, mas la
 * mejora que traia el kit. Un JSON de herreria no puede copiar un dato del ingrediente al
 * resultado. Treinta lineas de Java si. (o_o)</p>
 *
 * <h2>Y por que la plantilla va vacia</h2>
 *
 * <p>Porque la mesa de herreria de 1.20+ tiene tres slots y la plantilla es la que el jugador no
 * tiene: los seis kits <b>son</b> la plantilla de su propia receta. El slot queda vacio, el menu
 * pregunta {@code isTemplateIngredient} y esta receta contesta que si a vacio -- que es la unica
 * forma de usar la mesa del diseno sin inventar un item mas que dibujar. La ranura acepta lo que
 * entre igual, porque `mayPlace` del slot pregunta a todas las recetas. (^_^)</p>
 */
public class CrossbowKitRecipe implements SmithingRecipe {

    /** Compartida: la receta no tiene datos, asi que se lee y se escribe igual. (o_o) */
    public static final CrossbowKitRecipe INSTANCE = new CrossbowKitRecipe();

    private static final MapCodec<CrossbowKitRecipe> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.point(INSTANCE));

    /** Si esta entrada puede ser el kit: el item, con un modulo de verdad adentro. (o_o) */
    public static boolean isKit(ItemStack stack) {
        return stack.is(ModItems.CROSSBOW_MODULE.get())
                && CrossbowModuleItem.moduleOf(stack) != CrossbowModule.NONE;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        // **Vacio, y es la decision de arriba.** Cualquier otra cosa en el slot de plantilla no es
        // de esta receta. (o_o)
        return stack.isEmpty();
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.is(Items.CROSSBOW);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return isKit(stack);
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template())
                && isBaseIngredient(input.base())
                && isAdditionIngredient(input.addition());
    }

    /**
     * La ballesta que entro, con el modulo del kit.
     *
     * <p><b>Se copia el stack entero</b> y despues se cambia el modulo: durabilidad, nombre y
     * encantamientos de antes de la maldicion viajan con el arma. Construir una ballesta nueva
     * seria borrarle al jugador todo lo que invirtio en ella para venderle un modulo. (o_o)</p>
     */
    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        ItemStack result = input.base().copy();
        CrossbowModule module = CrossbowModuleItem.moduleOf(input.addition());
        if (module != CrossbowModule.NONE) {
            WeaponData.setCrossbowModule(result, module);
        }
        return result;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(Items.CROSSBOW);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY,
                Ingredient.of(Items.CROSSBOW),
                Ingredient.of(ModItems.CROSSBOW_MODULE.get()));
    }

    /** Fuera del libro de recetas: la mesa la resuelve igual y el libro no sabe dibujarla. (o_o) */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.SERIALIZER.get();
    }

    /** El lector del JSON y el registro, en una clase porque son la misma cosa. (o_o) */
    public static final class Serializer implements RecipeSerializer<CrossbowKitRecipe> {

        private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
                DeferredRegister.create(Registries.RECIPE_SERIALIZER, CortesCombat.MODID);

        private static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrossbowKitRecipe>>
                SERIALIZER = SERIALIZERS.register("crossbow_kit", Serializer::new);

        @Override
        public MapCodec<CrossbowKitRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CrossbowKitRecipe> streamCodec() {
            return StreamCodec.unit(INSTANCE);
        }

        public static void register(IEventBus modEventBus) {
            SERIALIZERS.register(modEventBus);
        }
    }
}
