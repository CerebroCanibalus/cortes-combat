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

    @Test
    @DisplayName("every profile resolves to something")
    void nothingResolvesToNothing() {
        // The failure this pins is silence. A missing sprite is not an error: the particle spawns,
        // the atlas hands back the missing texture, and the swing draws nothing. So the only place
        // that can catch it is here.
        for (WeaponProfile profile : WeaponProfile.values()) {
            String sprite = SlashSprite.of(profile);
            assertFalse(sprite == null || sprite.isBlank(),
                    profile + " resolved to no sprite at all");
        }
        assertEquals(SlashSprite.FALLBACK, SlashSprite.of(null),
                "a bare hand has no profile and must still draw something");
    }

    @Test
    @DisplayName("the weapons with art of their own get their own")
    void ownArtIsItsOwn() {
        assertEquals("sword_hit", SlashSprite.of(WeaponProfile.SWORD));
        assertEquals("axe_hit", SlashSprite.of(WeaponProfile.AXE));
        assertEquals("daga_hit", SlashSprite.of(WeaponProfile.DAGGER));
        assertEquals("shotel_hit", SlashSprite.of(WeaponProfile.SABRE));
        assertEquals("alabarda_hit", SlashSprite.of(WeaponProfile.HALBERD));
        assertEquals("martillo_hit", SlashSprite.of(WeaponProfile.WARHAMMER));
        assertEquals("ropera_hit", SlashSprite.of(WeaponProfile.ROPERA));
        // **The maza and the pala are new here, and they used to fall through to the sword.** The
        // art was drawn later, as five frame strips like everything else.
        assertEquals("maza_hit", SlashSprite.of(WeaponProfile.MACE));
        assertEquals("shovel", SlashSprite.of(WeaponProfile.SHOVEL));
        // **Los guanteletes entraron ultimos y se quedaron sin fila.** El par dibujaba el arco de
        // una espada en cada punetazo, y el remate -- el cuarto golpe, el que se mira -- era el
        // que mas mentia. (^_^)
        assertEquals("gauntlet_hit", SlashSprite.of(WeaponProfile.GUANTES));
        // **La mano limpia.** Era el ultimo golpe dibujando el arco de una espada: sin item no hay
        // perfil de arma y caia al fallback, que es justo el error que este catalogo existe para
        // no tener. El arte ya estaba dibujado (`punch_hit.png`). (o_o)
        assertEquals("punch_hit", SlashSprite.of(WeaponProfile.UNARMED));

        for (WeaponProfile profile : new WeaponProfile[]{
                WeaponProfile.SWORD, WeaponProfile.AXE, WeaponProfile.DAGGER,
                WeaponProfile.SABRE, WeaponProfile.HALBERD, WeaponProfile.WARHAMMER,
                WeaponProfile.ROPERA, WeaponProfile.MACE, WeaponProfile.SHOVEL,
                WeaponProfile.GUANTES, WeaponProfile.UNARMED}) {
            assertTrue(SlashSprite.hasOwn(profile), profile + " claims art and has none");
        }
    }

    @Test
    @DisplayName("everything else borrows the sword's slash")
    void theRestFallsBack() {
        // A decision, not a shrug. Nothing rendering reads as the game being broken; one asset
        // reused reads as one asset reused. The pickaxe and the trident are the ones that land
        // here today -- the maza, the pala and the bare hand used to and now have their own art,
        // so they moved out of this list and into `ownArtIsItsOwn`.
        for (WeaponProfile profile : new WeaponProfile[]{
                WeaponProfile.NONE, WeaponProfile.PICKAXE, WeaponProfile.TRIDENT}) {
            assertEquals(SlashSprite.FALLBACK, SlashSprite.of(profile),
                    profile + " should be borrowing the sword's slash");
            assertFalse(SlashSprite.hasOwn(profile),
                    profile + " should not claim art it does not have");
        }
    }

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
    @DisplayName("no two profiles share a sprite unless the pair is declared")
    void theNamesAreDistinct() {
        Set<String> seen = new HashSet<>();
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (!SlashSprite.hasOwn(profile)) {
                continue;
            }
            String sprite = SlashSprite.of(profile);
            if (seen.add(sprite)) {
                continue;
            }
            String declared = DECLARED_SHARES.get(sprite);
            assertEquals(profile.id(), declared,
                    "two profiles are drawing the same slash (" + sprite + ") and the pair is not "
                            + "declared in DECLARED_SHARES. Add it there with a reason, or give "
                            + "this weapon art of its own");
        }
    }

    /** And a declared share cannot go stale: a sprite nobody draws any more is a lie in the map. */
    @Test
    @DisplayName("every declared share names a sprite that is really being drawn")
    void declaredSharesAreNotStale() {
        Set<String> drawn = new HashSet<>();
        for (WeaponProfile profile : WeaponProfile.values()) {
            if (SlashSprite.hasOwn(profile)) {
                drawn.add(SlashSprite.of(profile));
            }
        }
        for (String sprite : DECLARED_SHARES.keySet()) {
            assertTrue(drawn.contains(sprite),
                    "DECLARED_SHARES names " + sprite + " but nothing draws it any more. A stale "
                            + "entry here would hide the next accidental share of a different sprite");
        }
    }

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

    @Test
    @DisplayName("a charged hit draws the weapon's strip as well as the crit")
    void theChargedHitDoesNotCutTheStrip() {
        // **El reporte: "los golpes fuertes cortan la particula de ataque".** `hit` devolvia antes
        // de dibujar la tira cuando el golpe venia cargado: solo salia el critico de vanilla, y el
        // golpe mas fuerte de cada arma se veia igual que el de cualquier otra -- que en pantalla es
        // "se corto la particula". El guard mira la FORMA: la tira se dibuja SIEMPRE y el critico se
        // suma en la rama del cargado, sin `return` en el medio. (o_o)
        String particles = code("src/main/java/com/cortes/combat/particle/SlashParticles.java");
        assertTrue(particles.contains("trace(attacker,sprite,point,target);slash(level,sprite,point);"),
                "la tira y su traza tienen que salir antes de preguntar por la carga");
        assertFalse(particles.contains("if(charged){burst(level,target);return;}"),
                "**la rama del cargado volvio a cortar la tira con un `return`**");
        assertTrue(particles.contains("if(charged){burst(level,target);}"),
                "el critico tiene que SUMARSE en la rama del cargado, despues de la tira");
        String hitBody = particles.substring(particles.indexOf("publicstaticvoidhit("),
                particles.indexOf("publicstaticvoiddamageIndicator("));
        int slashAt = hitBody.indexOf("slash(level,sprite,point)");
        int burstAt = hitBody.indexOf("burst(level,target)");
        assertTrue(slashAt >= 0 && burstAt > slashAt,
                "la tira va primero y el critico despues: el orden es la mitad de la lectura");
    }

    @Test
    @DisplayName("the halberd's sweep is listed, because it is not a hit")
    void theSweepIsItsOwnSprite() {
        assertEquals("barrido_alabarda", SlashSprite.SWEEP);
        assertTrue(SlashSprite.SPRITES.contains(SlashSprite.SWEEP),
                "the sweep throws on its own, whether or not anything was hit, so it needs its own");
        assertFalse(SlashSprite.SWEEP.equals(SlashSprite.of(WeaponProfile.HALBERD)),
                "and it is not the same sprite as the halberd's hit slash: one throws on a "
                        + "right click whether or not anything was hit, the other says that "
                        + "something was hit");
    }

    @Test
    @DisplayName("the gloves' remate is its own sprite, and it is listed")
    void theGlovesRemateIsItsOwnSprite() {
        // El cuarto golpe del par pega el doble y derriba: la misma tira del punetazo comun diria
        // "un golpe mas". El arte existe y tiene que estar en la lista y en el JSON, o la particula
        // cae en el fallback y el remate se dibuja como una espada. (^_^)
        assertEquals("gauntlet_combo_hit", SlashSprite.GLOVE_COMBO);
        assertTrue(SlashSprite.SPRITES.contains(SlashSprite.GLOVE_COMBO),
                "el remate no esta en SPRITES: cae al indice cero y dibuja el slash de la espada");
        assertFalse(SlashSprite.GLOVE_COMBO.equals(SlashSprite.of(WeaponProfile.GUANTES)),
                "y no es el mismo arte que el punetazo comun: es el evento el que cambia");
    }

    @Test
    @DisplayName("the sprite id carries no path prefix")
    void spriteIdIsBare() {
        // Vanilla declares the particles atlas as
        // {"type":"directory","source":"particle","prefix":""}, so textures/particle/sword_hit.png
        // is the sprite cortescombat:sword_hit and NOT cortescombat:particle/sword_hit.
        //
        // The prefix is empty in vanilla's own declaration, which is the part that is easy to get
        // wrong by assuming it repeats the directory name. Reading it out of the vanilla atlas file
        // rather than from memory is what stops this being a guess.
        assertEquals("cortescombat:sword_hit", SlashSprite.spriteId("sword_hit"));
        assertFalse(SlashSprite.spriteId("sword_hit").contains("/"),
                "an id with a path in it will not be found in the atlas");
    }
}