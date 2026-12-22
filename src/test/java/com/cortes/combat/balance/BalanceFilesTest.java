package com.cortes.combat.balance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the exporter does to the player's files.
 *
 * <p><b>Three behaviours, and the second one is the one that matters.</b> A file that is not
 * there gets written. A file whose balance is still current is <em>not touched</em>, because
 * the player owns it. And a file whose balance moved is written again with the old one kept
 * next to it.</p>
 *
 * <p>A mod that rewrites the player's file on every start teaches him that editing it is
 * pointless, and the teaching happens before he ever notices it is wrong.</p>
 */
class BalanceFilesTest {

@TempDir
    Path dir;

@Test
    void theFirstRunWritesOneFilePerGroup() throws IOException {
        BalanceFiles.Result result = BalanceFiles.write(dir);
        assertEquals(BalanceCatalog.groups().size(), result.written());
        assertEquals(0, result.kept());
        assertEquals(0, result.refreshed());
        for (String group : BalanceCatalog.groups().keySet()) {
            Path file = dir.resolve("balance_" + group + ".yaml");
            assertTrue(Files.exists(file), "the file of " + group + " was not written");
            String text = Files.readString(file, StandardCharsets.UTF_8);
            assertTrue(text.contains("# balance_hash: "),
                    "the file of " + group + " does not say which balance it is");
        }
    }

@Test
    void aSecondRunDoesNotTouchThePlayersFile() throws IOException {
        BalanceFiles.write(dir);
        Path file = dir.resolve("balance_ropera.yaml");
        String before = Files.readString(file, StandardCharsets.UTF_8);
        // The player edits the file: this is the whole point of the file being his.
        Files.writeString(file, before.replace("distance: 3.96", "distance: 4.2"),
                StandardCharsets.UTF_8);

        BalanceFiles.Result result = BalanceFiles.write(dir);

        assertEquals(0, result.written(), "nothing had to be written");
        assertEquals(0, result.refreshed(), "the balance did not move, so nothing was rewritten");
        assertTrue(result.kept() > 0);
        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("distance: 4.2"),
                "the edit was lost: a mod that overwrites the file teaches the player not to edit it");
    }
}
