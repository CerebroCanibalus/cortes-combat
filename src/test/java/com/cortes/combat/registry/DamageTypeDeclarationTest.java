package com.cortes.combat.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The warhammer's damage type is one id in Java and three JSON files, and they have to agree.
 *
 * <p><b>Nothing about this can be caught by a compile.</b> The key compiles whether or not the
 * datapack file exists, and the tag files parse whether or not they name the type. The failure
 * shows up as a {@code MissingRegistryKeyException} thrown out of
 * {@code DamageSources#getHolderOrThrow} in the middle of a player's swing, which means it is only
 * ever found by playing.</p>
 *
 * <p>There is a second way these files can be wrong that is worse than missing: a
 * {@code "replace": true} in a tag extension <em>replaces</em> the tag it extends. Vanilla's own
 * {@code bypasses_armor} holds eighteen entries, and a file that replaces it would quietly delete
 * all of them for every player in the game. This mod has shipped exactly that mistake once
 * already, in {@code sounds.json}.</p>
 */
class DamageTypeDeclarationTest {

private static final String ID = "cortescombat:warhammer_ignored_armour";

/**
     * The second declared type, which exists to be recognised rather than to behave differently.
     *
     * <p>It is named here because the test that counts the declared types is what made adding a
     * second one a decision instead of an accident. The axe's type carries no tags at all: it does
     * not bypass armour and it does not bypass a shield, because a charged axe still gets reduced
     * by a diamond plate and breaks a guard by hand rather than by asking a tag to do it.</p>
     */
    private static final String AXE_ID = "cortescombat:axe_charged";

/**
     * El tercer tipo: el golpe cargado del martillo cuando la armadura cuenta en parte.
     *
     * <p><b>Existe por una fraccion.</b> Los otros dos son todo o nada: el del martillo ignora
     * la armadura entera y el del hacha no la ignora nada. Una penetracion del 50 % no se puede
     * decir con una etiqueta, asi que hace falta una fuente que no ignore la armadura pero que
     * atraviese el escudo -- y el ataque tiene que seguir siendo del jugador.</p>
     */
    private static final String PARTIAL_ID = "cortescombat:warhammer_partial";

private static final Path DATA = Path.of("src", "main", "resources", "data");

private static final Path TYPE_FILE =
            DATA.resolve(Path.of("cortescombat", "damage_type", "warhammer_ignored_armour.json"));

private static final Path AXE_FILE =
            DATA.resolve(Path.of("cortescombat", "damage_type", "axe_charged.json"));

/** Read a file under the mod's data folder, or fail with the path in the message. */
    private static String read(Path path) {
        assertTrue(Files.isRegularFile(path), "missing: " + path
                + " -- a damage type is one id in Java and one file here, and only the id compiles");
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path, e);
        }
    }

private static String tag(String name) {
        return read(DATA.resolve(Path.of("minecraft", "tags", "damage_type", name + ".json")));
    }

/**
     * The tag it belongs to, and the other one it belongs to.
     *
     * <p>{@code bypasses_armor} is the whole point: it is what makes {@code LivingEntity} skip
     * {@code CombatRules.getDamageAfterAbsorb}, and without it the flag has nowhere to land.
     * {@code is_player_attack} costs nothing and says what is true -- vanilla reads it in exactly
     * one place, the Overkill advancement, which also demands a mace in the mainhand, so this can
     * never complete by accident -- but a third-party datapack or mod asking "was that a player
     * attack?" gets the true answer.</p>
     */
    @Test
    @DisplayName("it is in bypasses_armor and in is_player_attack")
    void itIsInTheTwoTags() {
        assertTrue(tag("bypasses_armor").contains(ID),
                "bypasses_armor is what actually ignores the armour. Without it the flag is "
                        + "computed and thrown away, which is where it lived for two rounds");
        assertTrue(tag("is_player_attack").contains(ID),
                "it is a player attack. Vanilla reads this tag in one place and cannot fire it, "
                        + "but it is the answer other code asks for");
    }

/**
     * Neither tag replaces the one it extends.
     *
     * <p>This is the assertion that is really about damage. Vanilla's {@code bypasses_armor}
     * carries eighteen damage types -- fire, drowning, the void, starvation -- and {@code replace:
     * true} would delete all eighteen for every world. The failure is invisible in singleplayer
     * testing because nothing else in this mod uses those types.</p>
     */
    @Test
    @DisplayName("neither tag replaces the vanilla one")
    void neitherTagReplaces() {
        for (String name : new String[]{"bypasses_armor", "is_player_attack"}) {
            String json = tag(name);
            assertTrue(json.contains("\"replace\": false"), name + ".json is:\n" + json
                    + "\n\nA tag extension with replace:true deletes the tag it extends. Vanilla's "
                    + "bypasses_armor holds eighteen entries and every one of them would stop "
                    + "ignoring armour for the whole game");
            assertTrue(!json.contains("\"replace\": true"), name + ".json replaces its tag");
        }
    }
}
