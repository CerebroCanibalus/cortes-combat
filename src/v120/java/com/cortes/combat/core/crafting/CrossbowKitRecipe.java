package com.cortes.combat.core.crafting;

import com.cortes.combat.CortesCombat;
import com.cortes.combat.item.CrossbowModuleItem;
import com.cortes.combat.platform.WeaponData;
import com.cortes.combat.ranged.CrossbowModule;
import com.cortes.combat.registry.ModItems;

import com.google.gson.JsonObject;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import net.minecraftforge.eventbus.api.IEventBus;

/**
 * La receta de herreria del Kit de Mejora en 1.20.1: <b>mismo contrato, otra base</b>.
 *
 * <p>La pata vieja no tiene {@code SmithingRecipeInput} (el input es un {@code Container} de tres
 * slots) ni codecs de receta (el serializer lee y escribe JSON y bytes a mano). Las tres preguntas
 * y el resultado son los mismos que los del gemelo de 1.21.1: plantilla vacia, base ballesta,
 * agregado kit, y el resultado es la ballesta que entro con el modulo del kit. (o_o)</p>
 */
public class CrossbowKitRecipe implements SmithingRecipe {

    private final ResourceLocation id;

    public CrossbowKitRecipe(ResourceLocation id) {
        this.id = id;
    }

    /** Si esta entrada puede ser el kit: el item, con un modulo de verdad adentro. (o_o) */
    public static boolean isKit(ItemStack stack) {
        return stack.is(ModItems.CROSSBOW_MODULE.get())
                && CrossbowModuleItem.moduleOf(stack) != CrossbowModule.NONE;
    }

    /** Si esta entrada es una plantilla de refuerzo. (o_o) */
    public static boolean isTemplate(ItemStack stack) {
        return stack.is(ModItems.CROSSBOW_TEMPLATE.get());
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.isEmpty() || isTemplate(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return stack.is(Items.CROSSBOW);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return stack.isEmpty() || isKit(stack);
    }

    @Override
    public boolean matches(Container input, Level level) {
        ItemStack template = input.getItem(0);
        ItemStack addition = input.getItem(2);
        if (!isBaseIngredient(input.getItem(1))) {
            return false;
        }
        if (!template.isEmpty() && !isTemplate(template)) {
            return false;
        }
        if (!addition.isEmpty() && !isKit(addition)) {
            return false;
        }
        if (template.isEmpty() && addition.isEmpty()) {
            return false;
        }
        if (isTemplate(template)) {
            int current = WeaponData.crossbowLevel(input.getItem(1));
            int offered = com.cortes.combat.item.CrossbowTemplateItem.levelOf(template);
            if (offered <= current) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        ItemStack result = input.getItem(1).copy();
        if (isTemplate(input.getItem(0))) {
            WeaponData.setCrossbowLevel(result,
                    com.cortes.combat.item.CrossbowTemplateItem.levelOf(input.getItem(0)));
        }
        CrossbowModule module = CrossbowModuleItem.moduleOf(input.getItem(2));
        if (module != CrossbowModule.NONE) {
            WeaponData.setCrossbowModule(result, module);
        }
        return result;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(Items.CROSSBOW);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY,
                Ingredient.of(Items.CROSSBOW),
                Ingredient.of(ModItems.CROSSBOW_MODULE.get()));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Serializer.SERIALIZER.get();
    }

    /** Lector de JSON y de red, vacios los dos: la receta no tiene datos. (o_o) */
    public static final class Serializer implements RecipeSerializer<CrossbowKitRecipe> {

        private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
                DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, CortesCombat.MODID);

        private static final RegistryObject<RecipeSerializer<CrossbowKitRecipe>> SERIALIZER =
                SERIALIZERS.register("crossbow_kit", Serializer::new);

        @Override
        public CrossbowKitRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new CrossbowKitRecipe(id);
        }

        @Override
        public CrossbowKitRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new CrossbowKitRecipe(id);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CrossbowKitRecipe recipe) {
            // Sin datos: el id lo pone el manager al leer. (o_o)
        }

        public static void register(IEventBus modEventBus) {
            SERIALIZERS.register(modEventBus);
        }
    }
}
