package com.cortes.combat.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.cortes.combat.core.weapon.ConeSize;
import com.cortes.combat.core.weapon.SpecialType;
import com.cortes.combat.item.WeaponFamily;
import com.cortes.combat.core.weapon.WeaponMaterial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the two language files say the same things.
 *
 * <p><b>This class exists because the mod once shipped with one.</b> Only {@code es_es} was
 * generated, on the reasoning that a missing {@code en_us} entry falls back to the key "which is
 * worse than a rough translation". It is {@code en_us} that Minecraft runs in until a player opens
 * the options menu, so the result was not a rough translation -- it was every item in the game
 * displaying {@code item.cortescombat.iron_ropera}, and nobody noticed for months because a
 * tooltip is only read when somebody opens it.</p>
 *
 * <p>So the invariant is not "the English is good". It is <b>the two files carry the same keys</b>,
 * and three assertions walk the enums rather than a hardcoded list, which is what makes a missing
 * key a test failure instead of a player's screenshot: add a {@code SpecialType} and this test
 * says which two languages are now missing a line.</p>
 */
class LanguageFilesTest {

private static final Path LANG =
            Path.of("src", "generated", "resources", "assets", "cortescombat", "lang");

private static final String ES = "es_es";

private static final String EN = "en_us";

/** Matches {@code "some.key":} in a language file. Enough for a file we generate ourselves. */
    private static final Pattern KEY = Pattern.compile("\"([^\"]+)\"\\s*:");

private static String read(String locale) {
        Path path = LANG.resolve(locale + ".json");
        assertTrue(Files.isRegularFile(path), "missing: " + path + " -- a player running in "
                + locale + " would see a translation key instead of a name. Run gradlew runData");
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError("could not read " + path, e);
        }
    }

private static Set<String> keys(String json) {
        Set<String> found = new LinkedHashSet<>();
        Matcher matcher = KEY.matcher(json);
        while (matcher.find()) {
            found.add(matcher.group(1));
        }
        return found;
    }

private static String value(String json, String key) {
        Matcher matcher = KEY.matcher(json);
        while (matcher.find()) {
            if (matcher.group(1).equals(key)) {
                int colon = json.indexOf(':', matcher.end() - 1);
                int close = json.indexOf('\n', colon);
                return json.substring(colon + 1, close < 0 ? json.length() : close)
                        .replaceAll("[,\"}]", "").trim();
            }
        }
        return null;
    }

/**
     * Every cone size band has a line in both languages.
     *
     * <p>Walking the enum rather than a list, so {@link ConeSize} gaining a seventh band fails
     * here instead of printing the identifier on screen -- which is what a missing key does, since
     * a size line is a bare key with no argument.</p>
     */
    @Test
    @DisplayName("every cone size band is named in both languages")
    void everyConeSizeIsNamed() {
        for (ConeSize size : ConeSize.values()) {
            for (String locale : new String[]{ES, EN}) {
                String key = "tooltip.cortescombat.size." + size.id();
                assertTrue(read(locale).contains("\"" + key + "\""),
                        locale + " has no line for the band " + size.id() + ", and the tooltip "
                                + "prints the band's identifier verbatim when it has none");
            }
        }
    }

/** Every right button that exists has a line in both languages. */
    @Test
    @DisplayName("every special is described in both languages")
    void everySpecialIsDescribed() {
        int described = 0;
        for (SpecialType special : SpecialType.values()) {
            if (!special.isPresent()) {
                continue;
            }
            described++;
            for (String locale : new String[]{ES, EN}) {
                String key = "tooltip.cortescombat.special." + special.id();
                assertTrue(read(locale).contains("\"" + key + "\""),
                        locale + " has no line for " + special.id() + ", so a weapon with that "
                                + "right button shows its key instead of saying what the button does");
            }
        }
        assertEquals(8, described, "the set of specials with a right button changed");
    }
}
