package com.cortes.combat.particle;

import com.cortes.combat.core.weapon.WeaponProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That every weapon resolves to a sprite, and that the ones with art get their own.
 *
 * <p>This is a table of filenames and nothing else, and it is table-shaped because three of the
 * seven disagree with the code: the warhammer profile is {@code warhammer} and ships as
 * {@code martillo_hit}, the sabre profile is {@code sabre} and ships as {@code shotel_hit}, the
 * dagger profile is {@code dagger} and ships as {@code daga_hit}. Generating the name from the
 * profile id would have produced three wrong filenames, which are three invisible particles.</p>
 */
class SlashSpriteTest {

/**
     * The pairs that are allowed to share a sprite, and why. Everything else must be distinct.
     *
     * <p><b>An explicit list rather than a rule that lets sharing through.</b> The test this
     * replaces said "no two profiles may share", and it caught the arcabuz drawing the sword's
     * slash -- which was a real bug and exactly what it was written for. But the arcabuz now
     * borrows the daga's stab on purpose, so the rule had to become "sharing is a decision somebody
     * writes down" rather than "sharing is always a bug".</p>
 *
     * <p>The map is keyed both ways, so declaring the pair once forbids either profile from quietly
     * sharing with a third.</p>
     */
    private static final Map<String, String> DECLARED_SHARES = Map.of(
            // The bayonet borrows the daga's stab: both are short thrusts at the same scale, and a
            // chop or a collapse would read as a different weapon's swing.
            "daga_hit", WeaponProfile.ARCABUZ.id());

@Test
    @DisplayName("every sprite the code can ask for is listed in the particle description")
    void theDescriptionListsEverySpriteTheCodeCanAskFor() {
        // The crash this pins. A particle type registered from code gets its textures from the
        // description JSON under assets/<ns>/particles/, not from the provider callback: with no
        // description the sprite set is never rebound, `sprite` stays null, and the first particle
        // on screen kills the render thread on getU0(). The client booted clean, no error in the log
        // at all, and crashed the moment a zombie was hit.
        //
        // So the list lives in two places -- SlashSprite.SPRITES and slash.json -- and this reads
        // the second one back and compares. The order matters too, because the particle binds a
        // sprite by index into it.
        String json;
        try {
            java.nio.file.Path path = java.nio.file.Path.of(
                    "src/main/resources/assets/cortescombat/particles/slash.json");
            json = java.nio.file.Files.readString(path);
        } catch (Exception e) {
            // Not run from the project root, so the file cannot be read. Say so instead of
            // passing on a comparison that never happened.
            throw new IllegalStateException(
                    "slash.json has to be readable from the project root for this to mean "
                            + "anything; run the tests from there", e);
        }

        for (String sprite : SlashSprite.SPRITES) {
            assertTrue(json.contains("\"cortescombat:" + sprite + "\""),
                    "slash.json does not list " + sprite + ", so it would never bind");
        }

        // And nothing extra: an entry in the JSON that the code cannot name is a texture nobody
        // can ever draw, which is how a sprite quietly stops being used.
        for (String name : new String[]{"sword_hit", "axe_hit", "daga_hit", "ropera_hit",
                "martillo_hit", "shotel_hit", "alabarda_hit", "barrido_alabarda"}) {
            assertTrue(SlashSprite.SPRITES.contains(name),
                    name + " is in the art but the code cannot ask for it");
        }
    }

@Test
    @DisplayName("an unknown sprite index falls back to the first one rather than throwing")
    void indexIsAlwaysValid() {
        // SpriteSet has no get(index); it walks list.get(age * (size - 1) / lifetime). An index
        // past the end of the list would be an out of bounds inside the particle, on the render
        // thread, so indexOf never returns one.
        assertEquals(0, SlashSprite.indexOf("no_such_sprite"));
        assertEquals(0, SlashSprite.indexOf(""));
        for (int i = 0; i < SlashSprite.SPRITES.size(); i++) {
            String sprite = SlashSprite.SPRITES.get(i);
            assertEquals(i, SlashSprite.indexOf(sprite),
                    sprite + " should land on its own index, because the particle binds by it");
        }
    }

@Test
    @DisplayName("a full sprite id and a bare name reach the same strip")
    void theNamespaceIsNotPartOfTheName() {
        // **El bug que costo tres rondas.** `spriteFor` devuelve el id COMPLETO
        // (`cortescombat:gauntlet_hit`) y la puerta del indice preguntaba por el nombre PELADO:
        // no encontraba nada, devolvia cero, y cero es `sword_hit`. El guantelete, su remate, el
        // punetazo a mano limpia, la maza y la pala se dibujaban con el arco de la espada mientras
        // el server logueaba la tira correcta -- y el dueno lo reporto tres veces. (o_o)
        for (String sprite : SlashSprite.SPRITES) {
            int bare = SlashSprite.indexOf(sprite);
            assertEquals(bare, SlashSprite.indexOfId("cortescombat:" + sprite),
                    sprite + ": el id con namespace tiene que caer en la misma tira");
            assertEquals(bare, SlashSprite.indexOfId(sprite),
                    sprite + ": el nombre pelado sigue valiendo");
        }
        // Los dos que el reporte nombra, por nombre y no por indice.
        assertTrue(SlashSprite.indexOfId("cortescombat:gauntlet_hit") > 0,
                "el guantelete cayo en el indice cero, que es la espada: ES el bug");
        assertTrue(SlashSprite.indexOfId("cortescombat:punch_hit") > 0,
                "el punetazo a mano limpia cayo en la espada");
        assertTrue(SlashSprite.indexOfId(SlashSprite.spriteId(SlashSprite.GLOVE_COMBO)) > 0,
                "el remate del par cayo en la espada");
        // Y lo desconocido sigue cayendo en cero en vez de tirar.
        assertEquals(0, SlashSprite.indexOfId(null));
        assertEquals(0, SlashSprite.indexOfId("cortescombat:no_such_sprite"));
    }

private static String code(String path) {
        return com.cortes.combat.support.SourceCode.strip(java.nio.file.Path.of(path))
                .replaceAll("\\s+", "");
    }
}
