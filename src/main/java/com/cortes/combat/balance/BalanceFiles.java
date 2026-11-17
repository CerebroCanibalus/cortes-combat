package com.cortes.combat.balance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The balance files on disk: one per group, in the config directory.
 *
 * <p><b>Pure of Minecraft.</b> It takes a directory and writes files, so a test can point it at
 * a temporary folder and assert the three behaviours that matter: a file that is not there gets
 * written, a file whose balance is still current is left alone, and a file whose balance moved
 * is replaced with the old one kept next to it.</p>
 *
 * <p><b>The third one is the whole point.</b> A balance file is the player's, and a mod that
 * overwrites it on every start is a mod that makes editing it pointless. The file carries the
 * fingerprint of the balance it was written from, and only a change of that fingerprint -- the
 * numbers moved -- rewrites it. The player's edits are never the reason.</p>
 */
public final class BalanceFiles {

    /** The prefix of the files this class owns. */
    public static final String FILE_PREFIX = "balance_";

    /** The suffix of the file where the old balance is kept. */
    public static final String BACKUP_SUFFIX = ".bak";

    /** The marker that says which balance the file was written from. */
    public static final String MARKER_PREFIX = "# balance_hash: ";

    /**
     * The file the old exporter wrote, before the balance was one file per group.
     *
     * <p><b>It is archived and not left alone, and that is not tidiness.</b> Two packs that
     * match the same item with the same specificity do not negotiate: the last one loaded wins,
     * and the legacy file is named so that it loads after the balance files. A leftover from the
     * old exporter would therefore <em>override</em> the balance the player just edited -- and
     * the symptom would be "I changed the number and nothing happened", which is the worst kind
     * of bug: it looks like the mod ignoring you.</p>
     */
    public static final String LEGACY_FILE = "cortescombat_weapons.yaml";

    private BalanceFiles() {
    }

    /**
     * What happened to the files.
     *
     * @param written files that did not exist and now do
     * @param kept files that were already current and were left untouched
     * @param refreshed files whose balance moved: rewritten, with the old one kept as .bak
     */
    public record Result(int written, int kept, int refreshed, List<String> messages) {
        public Result {
            messages = List.copyOf(messages);
        }
    }

    /**
     * Writes the balance of every group into the directory.
     *
     * @param dir the directory the weapon packs live in
     */
    public static Result write(Path dir) throws IOException {
        Files.createDirectories(dir);
        int written = 0;
        int kept = 0;
        int refreshed = 0;
        List<String> messages = new ArrayList<>();
        archiveLegacy(dir, messages);
        for (Map.Entry<String, List<BalanceEntry>> group : BalanceCatalog.groups().entrySet()) {
            String name = group.getKey();
            Path file = dir.resolve(FILE_PREFIX + name + ".yaml");
            String document = BalanceYaml.document(name, group.getValue());
            String currentHash = BalanceYaml.hash(BalanceYaml.body(group.getValue()));
            if (!Files.exists(file)) {
                Files.writeString(file, document, StandardCharsets.UTF_8);
                written++;
                messages.add("escrito: " + file.getFileName());
                continue;
            }
            String onDisk = hashOf(file);
            if (currentHash.equals(onDisk)) {
                kept++;
                continue;
            }
            Path backup = dir.resolve(file.getFileName() + BACKUP_SUFFIX);
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(file, document, StandardCharsets.UTF_8);
            refreshed++;
            messages.add("balance actualizado: " + file.getFileName()
                    + " (el anterior queda en " + backup.getFileName() + ")");
        }
        return new Result(written, kept, refreshed, messages);
    }

    /**
     * The fingerprint the file says it was written from, or {@code null} when it says none.
     *
     * <p>{@code null} is not an error: a file the player wrote by hand has no marker, and the
     * exporter treats it as a file whose balance moved -- which is the safe direction, because
     * the hand-made file is kept as a .bak.</p>
     */
    public static String hashOf(Path file) {
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.startsWith(MARKER_PREFIX)) {
                    return line.substring(MARKER_PREFIX.length()).trim();
                }
            }
        } catch (IOException e) {
            return null;
        }
        return null;
    }

    /**
     * Moves the old all-in-one file aside, once, and says so.
     *
     * <p>It is moved and not deleted: the player may have edited it, and a file that held his
     * edits deserves to survive somewhere he can find it.</p>
     */
    private static void archiveLegacy(Path dir, List<String> messages) throws IOException {
        Path legacy = dir.resolve(LEGACY_FILE);
        if (!Files.exists(legacy)) {
            return;
        }
        Path backup = dir.resolve(LEGACY_FILE + BACKUP_SUFFIX);
        Files.move(legacy, backup, StandardCopyOption.REPLACE_EXISTING);
        messages.add("el archivo viejo " + LEGACY_FILE + " quedo archivado como "
                + backup.getFileName() + " (el balance ahora son un archivo por grupo)");
    }
}
