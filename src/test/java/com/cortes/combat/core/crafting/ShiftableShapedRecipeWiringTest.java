package com.cortes.combat.core.crafting;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the shiftable recipe is registered, and that the provider writes its type.
 *
 * <h2>Why a test that reads the source, again</h2>
 *
 * <p>Same reason as {@code RecipeBookPopulationTest}, and the failure it guards is worse.
 * {@code ShiftableShapedRecipe} extends a Minecraft class and holds a Minecraft codec, so it cannot
 * be loaded here at all. What can be checked is whether it is <em>wired</em>, and wiring is exactly
 * what broke.</p>
 *
 * <h2>The bug this file exists for, and it is a good one</h2>
 *
 * <p>The serializer was first written as a {@code static final} field in a nested class. That is the
 * idiomatic shape for a registry entry and <b>it does not run</b>: a static initialiser happens when
 * the class is first touched, and the only reader was {@code getSerializer()}, which only runs on a
 * recipe that has already been built &mdash; and a recipe is built after the manager looks its
 * {@code "type"} up in the very registry the field initialiser would fill.</p>
 *
 * <p>So it was a loop: the lookup finds nothing, so the class never loads, so the field never
 * initialises. <b>Thirty weapons whose recipes silently do not exist, and no error anywhere.</b> It
 * compiles, the build is green, and the class in question is real.</p>
 */
class ShiftableShapedRecipeWiringTest {

private static final Path MAIN = Path.of("src", "main", "java", "com", "cortes", "combat");

/** The recipe's own path, in one place: {@code Path#resolve} takes one argument, not four. */
    private static Path theRecipe() {
        return Path.of("src", "main", "java", "com", "cortes", "combat", "core",
                "crafting", "ShiftableShapedRecipe.java");
    }

private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + file + ": " + e.getMessage(), e);
        }
    }

/**
     * Registered from the mod's constructor.
     *
     * <p><b>The loop, stated as an assertion.</b> The register call has to be reachable from startup,
     * because the only alternative is a static initialiser nothing triggers.</p>
     */
    @Test
    @DisplayName("the serializer is registered from the mod's constructor")
    void theSerializerIsRegisteredAtStartup() {
        String mod = read(MAIN.resolve("platform").resolve("ModPlatform.java"));

        assertTrue(mod.contains("ShiftableShapedRecipe.ModRecipes.register(modEventBus)"),
                "**This is the whole test.** The serializer has to reach the mod event bus, and the "
                        + "reason is a wall, not a style: the built-in registries are frozen BEFORE "
                        + "FML constructs the mods, so the first version -- a plain "
                        + "Registry.register from the constructor, which is what vanilla's own "
                        + "package-private helper does -- died at datagen with 'Registry is already "
                        + "frozen'. Same registry, different moment.");
    }

/** And the registration is not a static field again, which is how it broke the first time. */
    @Test
    @DisplayName("the serializer is not a static field waiting for someone to read it")
    void theSerializerIsNotAStaticField() {
        String recipe = read(theRecipe());

        assertFalse(recipe.contains("static final RecipeSerializer"),
                "a static final serializer field is the shape that does not run. It initialises "
                        + "when the class is first touched, and nothing touches it: the recipe "
                        + "manager would have to find it to build a recipe, and building a recipe is "
                        + "what would touch it");
        assertTrue(recipe.contains("DeferredRegister"),
                "and it goes through a DeferredRegister over Registries.RECIPE_SERIALIZER, which "
                        + "registers during the mod event bus -- the only window still open by then");
        // **And that the register method actually reaches it.** The first version of this only
        // asserted the DeferredRegister exists, and commenting out its `register(modEventBus)` left
        // the suite green: the caller is still there, calling a method that now does nothing.
        // Two halves of one fact, and only one of them was asserted.
        assertTrue(recipe.contains("SERIALIZERS.register(modEventBus)"),
                "the DeferredRegister has to be handed to the bus. A DeferredRegister that is "
                        + "created and never registered is a static field with extra steps: the "
                        + "entry stays a supplier, get() throws, and the failure lands on the first "
                        + "recipe instead of at startup");
    }

/**
     * The recipe's own serializer, not vanilla's.
     *
     * <p><b>The line that decides whether the behaviour survives a reload.</b> The JSON names a type,
     * the manager calls {@code getSerializer()} to find what reads the next line, and returning
     * vanilla's hands back a plain {@code ShapedRecipe} that matches in one corner again &mdash;
     * with no error, because vanilla's serializer perfectly well describes the file.</p>
     */
    @Test
    @DisplayName("the recipe reports our serializer, so the behaviour survives a reload")
    void theRecipeReportsOurSerializer() {
        String recipe = read(theRecipe());

        assertTrue(recipe.contains("@Override") && recipe.contains("getSerializer"),
                "the method has to be overridden at all, or the file is read as vanilla's recipe");
        assertTrue(recipe.contains("ModRecipes.serializer()"),
                "and it has to return ours. Vanilla's reads the same file perfectly and produces a "
                        + "plain ShapedRecipe, which matches in one corner -- so the bug is not an "
                        + "error, it is the feature quietly switching off after a /reload");
    }
}
