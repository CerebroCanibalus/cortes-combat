package com.cortes.combat.balance;

import com.cortes.combat.CortesCombat;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Writes the balance files into the config directory, where the player can edit them.
 *
 * <p><b>It runs on the server start and not in the constructor.</b> The items are registered by
 * then and not before, and the first version of this exporter was called from the constructor:
 * a fresh install died with {@code Trying to access unbound value}. The same reason
 * {@code WeaponPackExporter} moved.</p>
 *
 * <p><b>The files are the player's once they exist.</b> They are written the first time and
 * rewritten only when the balance itself moves, and the old one is kept as a .bak. A mod that
 * rewrites the file on every start teaches the player that editing it is pointless.</p>
 */
public final class BalanceExporter {

    private BalanceExporter() {
    }

    /** The directory the balance files live in: the same one the weapon packs are read from. */
    public static Path directory() {
        return FMLPaths.CONFIGDIR.get().resolve(CortesCombat.MODID).resolve("weapons");
    }

    /**
     * Writes the balance files that need writing.
     *
     * @return {@code true} when something was written or refreshed, so the caller reloads the
     *         pack store and the new numbers count in this same boot
     */
    public static boolean export() {
        try {
            BalanceFiles.Result result = BalanceFiles.write(directory());
            for (String message : result.messages()) {
                CortesCombat.LOGGER.info("[balance] {}", message);
            }
            if (result.kept() > 0) {
                CortesCombat.LOGGER.info("[balance] {} archivo(s) de balance intactos (los tuyos)",
                        result.kept());
            }
            return result.written() + result.refreshed() > 0;
        } catch (IOException e) {
            // A config that cannot be written is not a reason to stop the game: the balance
            // falls back to the tables, which are the same numbers the file would have had.
            CortesCombat.LOGGER.warn("[balance] no se pudieron escribir los archivos de balance: {}",
                    e.getMessage());
            return false;
        }
    }
}
