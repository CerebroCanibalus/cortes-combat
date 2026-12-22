package com.cortes.combat.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.cortes.combat.core.weapon.WeaponProfile;
import com.cortes.combat.item.WeaponFamily;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Every item has a model, and every model points at something that exists.
 *
 * <p>This whole class exists because of one bug that shipped and looked fine. The halberd models
 * were six separate hand-written files, identical except for which texture they named, and the set
 * was drawn before copper was a material: so there was a {@code wooden_alabarda.json} pointing at
 * a texture nobody drew, and no {@code copper_alabarda.json} at all. The copper halberd fell
 * through to datagen's two-line generic, which renders at 1x while its five sisters render at
 * 1.5x in the GUI and 2x in third person.</p>
 *
 * <p>Nothing threw. The textures existed, the recipes existed, the item existed, datagen reported
 * success, and the halberd was visibly half the size it should be. <b>Every one of those four
 * checks below is a thing that was true at the time.</b></p>
 */
class ModelDeclarationTest {

private static final Path ASSETS =
            Path.of("src", "main", "resources", "assets", "cortescombat");

private static final Path GENERATED = Path.of("src", "generated", "resources", "assets",
            "cortescombat");

private static final Pattern LAYER0 = Pattern.compile("\"layer0\"\\s*:\\s*\"([^\"]+)\"");

private static final Pattern PARENT = Pattern.compile("\"parent\"\\s*:\\s*\"([^\"]+)\"");

/** A {@code cube_all} block model's one texture, under the key {@code all}. */
    private static final Pattern ALL_TEXTURE = Pattern.compile("\"all\"\\s*:\\s*\"([^\"]+)\"");

private static String read(Path path) throws IOException {
        assertTrue(Files.isRegularFile(path), "missing: " + path);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

private static String first(Pattern pattern, String json, Path where) {
        Matcher matcher = pattern.matcher(json);
        assertTrue(matcher.find(), "no \"" + pattern.pattern().replaceAll(".*", "") + "\" in " + where);
        return matcher.group(1);
    }

/** Where a hand-drawn model file may live, and where a generated one goes. */
    private static Path handDrawn(String name) {
        return ASSETS.resolve(Path.of("models", "item", name + ".json"));
    }

private static Path generated(String name) {
        return GENERATED.resolve(Path.of("models", "item", name + ".json"));
    }

/**
     * Every item the catalogue claims exists has a model.
     *
     * <p>Sized from {@code WeaponFamily} rather than from the files on disk, so a model that was
     * deleted and a texture that was deleted look identical from here and both fail. Reading the
     * directory instead would have passed with six models and thirty items.</p>
     */
    @Test
    @DisplayName("every item in the catalogue has a model")
    void everyItemHasAModel() throws IOException {
        List<String> missing = new ArrayList<>();
        for (String name : WeaponFamily.allItemNames()) {
            if (!Files.isRegularFile(handDrawn(name)) && !Files.isRegularFile(generated(name))) {
                missing.add(name);
            }
        }
        assertEquals(List.of(), missing,
                "items with no model file at all. They render as the missing-model cube, which is "
                        + "loud, so this is here to name them rather than to catch them");
    }

/**
     * A hand-drawn model never names a texture nobody drew.
     *
     * <p>This is the check that was missing while {@code wooden_alabarda.json} pointed at
     * {@code textures/item/wooden_alabarda.png}. It cost nothing to notice and it broke nothing
     * either, because there is no item called a wooden halberd -- the file was simply never asked
     * for. It sat there as a lie that looked exactly like every other file in the folder.</p>
     */
    @Test
    @DisplayName("a hand-drawn model names a texture that exists")
    void handDrawnModelsNameRealTextures() throws IOException {
        Path folder = ASSETS.resolve(Path.of("models", "item"));
        if (!Files.isDirectory(folder)) {
            return;
        }
        List<String> dangling = new ArrayList<>();
        try (var files = Files.list(folder)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String json = read(file);
                Matcher layer0 = LAYER0.matcher(json);
                if (!layer0.find()) {
                    continue;   // a parent-only model, which is a legal shape
                }
                String reference = layer0.group(1);
                if (!reference.startsWith("cortescombat:")) {
                    continue;   // vanilla's own, e.g. the copper ingot reskin
                }
                Path png = ASSETS.resolve(Path.of("textures",
                        reference.substring("cortescombat:".length()) + ".png"));
                if (!Files.isRegularFile(png)) {
                    dangling.add(file.getFileName() + " -> " + reference);
                }
            }
        }
        assertEquals(List.of(), dangling,
                "hand-drawn models naming a texture that does not exist. Nothing renders them, so "
                        + "nothing complains either");
    }

/**
     *
     * <p><b>This test used to assert the opposite.</b> Five hand-drawn models, one per frame, each
     * a thirty seven kilobyte copy of the same eight elements differing only in UVs. That was not a
     * bad test -- it described a real arrangement. But the arrangement was wrong, and a test that
     * describes a wrong arrangement stops being a test and becomes a lock.</p>
     *
     * <p>The replacement asserts the two things that can still go wrong, and both are silent when
     * they do: the {@code .mcmeta} has to exist beside the strip, because without it the flame is
     * one static frame and the fuse does not visibly burn; and the model has to name the strip,
     * because a predicate pointing at a model that forgot its texture draws the gun with no flame
     * and no error.</p>
     */
    /**
     * Which of the two overrides wins, which vanilla decides in the opposite order to the one the
     * file is written in.
     *
     * <p><b>{@code ItemOverrides} bakes the list back to front</b> -- {@code for (int j = size - 1;
     * j >= 0; j--)} -- and {@code resolve} then returns the first match walking that baked array.
     * The net effect is that <em>the last override in the JSON is the first one tried</em>, which is
     * the opposite of every other override list in the game and of what the file reads like.
     *
     * <p>It is a real bug and it was a real playtest: the file had the fuse first and the loaded
     * pose second, on the reasoning that a lit fuse is the more specific state and so should be
     * checked first. Vanilla checked the loaded pose first, the chamber was loaded for the whole
     * session, and <b>the flame model was never once selected</b> -- reported as "the fuse animation
     * does not play when I shoot".</p>
     *
     * <p>Nothing about the symptom pointed at ordering. The predicate was registered, the model was
     * baked, the {@code .mcmeta} was in the jar, and the override that draws the flame was simply
     * never reached. So the order is asserted here rather than trusted, because it is a property of
     * <em>vanilla's</em> loop and not of anything this file says.</p>
     *
     * <p><b>The icon override sits after the fuse, and that is safe.</b> It is
     * {@code cortescombat:gui}, which is zero in the world, so being tried first it simply does not
     * match and the fuse and the loaded pose resolve in the order this test guards. The invariant is
     * fuse-versus-loaded, and no later entry can break it.</p>
     */
    @Test
    @DisplayName("the lit fuse is written after the loaded pose, because vanilla tries them backwards")
    void theFuseIsWrittenAfterTheLoadedPose() throws IOException {
        String base = read(ASSETS.resolve(Path.of("models", "item", "arcabuz.json")));
        // **Only from `overrides` onward.** Searching the whole file finds
        // `cortescombat:item/arcabuz_fuse` in the `textures` block first -- the particle names
        // `arcabuz_fuse_0` -- and reports the fuse override as first when it is last. Which is what
        // it did, and the fix it proposed was to swap two overrides that were already right.
        int from = base.indexOf("\"overrides\"");
        assertTrue(from >= 0, "arcabuz.json declares no overrides, so it is always the empty pose");
        String onlyOverrides = base.substring(from);

        int fuse = onlyOverrides.indexOf("cortescombat:item/arcabuz_fuse");
        int down = onlyOverrides.indexOf("cortescombat:item/arcabuz_flintlockdown");

        assertTrue(fuse >= 0 && down >= 0,
                "arcabuz.json has to name both the lit model and the loaded one, or one of the two "
                        + "states is not drawn at all. fuse=" + fuse + " flintlockdown=" + down);
        assertTrue(fuse > down,
                "the lit fuse override is written BEFORE the loaded one, so vanilla -- which bakes "
                        + "the list with `for (int j = size - 1; j >= 0; j--)` and resolves the "
                        + "first match of the baked array -- tests the loaded pose first and never "
                        + "reaches the flame. Move the fuse override to be the last one in the file.");
    }

@Test
    @DisplayName("the fuse is four separate frames, and there is no .mcmeta")
    void theFuseIsFourFramesAndNoAnimatedStrip() throws IOException {
        // **The four frames exist and the animated strip does not, and the second half of that is
        // the assertion that matters.**
        //
        // A `.mcmeta` on a five frame strip was tried and it looked like it worked: the strip is
        // only drawn while a fuse is lit, so the flame freezes the moment the fuse goes out, which
        // is true and reads like proof that the animation is scoped correctly. It is not. A sprite's
        // frame index is a clock belonging to the atlas, shared by every model that names the same
        // texture, started when the atlas was stitched and never rewound. So the fuse lit for the
        // first time in a session showed frame 0 and the tenth showed whatever the clock was on --
        // "the animation appears sometimes and does not always start at the beginning".
        //
        // A countdown fuse needs the frame to be a function of the countdown, and only the predicate
        // can be. Four frames and four ascending thresholds is the whole mechanism, and it costs 263
        // bytes each because the geometry is inherited rather than copied.
        Path dir = ASSETS.resolve(Path.of("textures", "item", "arcabuz_fuse"));
        for (int i = 1; i <= 4; i++) {
            Path frame = dir.resolve("arcabuz_fuse_" + i + ".png");
            assertTrue(Files.isRegularFile(frame), "missing the lit frame " + i + ": " + frame);
        }

        Path strip = dir.resolve("arcabuz_fuse_anim.png");
        Path meta = dir.resolve("arcabuz_fuse_anim.png.mcmeta");
        assertTrue(!Files.exists(strip) && !Files.exists(meta),
                "the animated strip is back at " + strip + ". Its frame index is the atlas's clock, "
                        + "not the fuse's, so the flame starts wherever that clock happens to be.");

        // **And each frame is a model in its own right, inheriting the geometry.**
        for (int i = 1; i <= 4; i++) {
            String fuse = read(ASSETS.resolve(Path.of("models", "item", "arcabuz_fuse_" + i + ".json")));
            assertTrue(fuse.contains("arcabuz_fuse_" + i),
                    "the model for lit frame " + i + " has to name that frame, or the gun draws a "
                            + "flame it does not have");
            assertTrue(fuse.contains("arcabuz_flintlockdown"),
                    "the model for lit frame " + i + " has to inherit the geometry from the parent. "
                            + "A model with no parent and no elements draws nothing at all, and "
                            + "reports nothing at all.");
        }

        String base = read(ASSETS.resolve(Path.of("models", "item", "arcabuz.json")));
        assertTrue(base.contains("cortescombat:fuse"),
                "nothing chooses a fuse frame, so the gun is never lit");
        assertTrue(base.contains("arcabuz_flintlockdown"),
                "nothing chooses the flintlock-down model, so loading a firestone would not put"
                        + " the flintlock down. This override is the only thing that can do that:"
                        + " an offset on the viewmodel moves the whole weapon, which is what the"
                        + " playtest rejected four times over as too low and then as not moving.");
    }

/**
     * A texture that exists but is nowhere the atlas looks is not a texture.
     *
     * <p><b>This is the arcabuz's real bug and it was invisible to the test above it.</b> The frame
     * PNGs were on disk, so "names a texture that exists" was green, and the weapon rendered as the
     * missing-model cube in every single frame of every playtest. The client log said it in one
     * line and nothing else did:
     * {@code Missing textures in model cortescombat:arcabuz#inventory}.</p>
     *
     * <p><b>The reason is that a texture has to be in a folder the atlas is built FROM.</b>
     * {@code assets/minecraft/atlases/blocks.json} lists exactly two directories -- {@code block/}
     * and {@code item/} -- plus three {@code single} entities and the trim palettes. Everything
     * else under {@code textures/} is simply not stitched, so the game never loads it and renders
     * the missing sprite instead. The art was in {@code textures/models/}.</p>
     *
     * <p><b>This is the same trap as {@code textures/particle/} against
     * {@code textures/particles/}, which cost two launches earlier in the project.</b> Both are one
     * folder name away from being found, and in both the file exists, the path is right, the model
     * is valid -- and the game never looks. A test that only asks "does the file exist" is asking
     * the question that was already true.</p>
     */
    @Test
    @DisplayName("every texture a model names lives in a folder the atlas is built from")
    void everyNamedTextureIsInAnAtlasSource() throws IOException {
        // Read out of vanilla's blocks.json rather than remembered: its two directory sources.
        Set<String> atlasFolders = Set.of("block/", "item/");
        Set<String> offline = new java.util.TreeSet<>();

        for (Path folder : List.of(handDrawn(""), generated(""))) {
            if (!Files.isDirectory(folder)) {
                continue;
            }
            try (var files = Files.list(folder)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                    String json = read(file);
                    Matcher quoted = Pattern.compile("\"(cortescombat:[^\"]+)\"").matcher(json);
                    while (quoted.find()) {
                        String path = quoted.group(1).substring("cortescombat:".length());
                        boolean inAtlas = atlasFolders.stream().anyMatch(path::startsWith);
                        if (inAtlas) {
                            continue;
                        }
                        // An override predicate is a property name, not a texture. The arcabuz's
                        // overrides all live in the `overrides` array and name `cortescombat:fuse`.
                        if (path.indexOf('/') < 0 && path.indexOf(':') < 0) {
                            continue;
                        }
                        offline.add(file.getFileName() + " -> " + quoted.group(1));
                    }
                }
            }
        }
        assertEquals(Set.of(), offline,
                "these textures are named by a model and are on disk, but they sit in a folder "
                        + "that vanilla's blocks.json does not list as a source, so the atlas "
                        + "never stitches them and the model renders as the missing cube. "
                        + "blocks.json only reads block/ and item/. A file being present is not "
                        + "the same as the game ever looking at it");
    }

/** A cheap content hash, because a file being present is not the same as it being right. */
    private static String hashOf(Path path) {
        try {
            byte[] bytes = Files.readAllBytes(path);
            int h = 0;
            for (byte b : bytes) {
                h = h * 31 + b;
            }
            return Integer.toHexString(h);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path, e);
        }
    }

/**
     * Las familias cuya forma se dibuja a mano, y el motivo de cada una.
     *
     * <p><b>La alabarda</b>: ocho elementos, cinco grupos y transformaciones por mano, que el
     * generico de dos lineas no puede dar. <b>Los guanteletes</b>: salen de un bbmodel de
     * Blockbench por `tools/bbmodel-to-json.py` (ver docs/guantes-render.md) y ademas tienen una
     * variante propia, la del Guardian, que no es una familia. (^_^)</p>
     */
    private static final java.util.Set<WeaponFamily> DRAWN = java.util.EnumSet.of(
            WeaponFamily.ALABARDA, WeaponFamily.GUANTES);
}
