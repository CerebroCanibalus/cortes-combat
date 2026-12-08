package com.cortes.combat.config;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * The survival rework as a per-world game rule.
 *
 * <p>A gamerule is the right home for this: it is saved with the world, it can be flipped at
 * runtime with {@code /gamerule cortescombatSurvivalRework true|false}, and it never gets
 * overwritten by the loader on exit the way a config file does. It supersedes the
 * {@code survivalRework} key in {@code cortescombat-server.toml}, which is kept only as the
 * default for worlds created before this rule existed (and as a fallback when no level is
 * available).</p>
 */
public final class ModGameRules {

    /** {@code true} (rework on) is the default, matching the old config default. */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_SURVIVAL_REWORK =
            GameRules.register("doCortesReworkFood", GameRules.Category.PLAYER,
                    GameRules.BooleanValue.create(true));

public static final GameRules.Key<GameRules.BooleanValue> RULE_COMBAT_REWORK =
            GameRules.register("doCortesReworkCombat", GameRules.Category.PLAYER,
                    GameRules.BooleanValue.create(true));

    private ModGameRules() {
    }

    /**
     * Whether the survival rework is on for this level. Falls back to the config value when
     * no level is available (early load, or a context with no world).
     */
    public static boolean survivalRework(Level level) {
        if (level != null) {
            try {
                return level.getGameRules().getBoolean(RULE_SURVIVAL_REWORK);
            } catch (RuntimeException ignored) {
                // A level with no game rules (or a key not yet registered) falls back.
            }
        }
        return ServerConfig.survivalRework();
    }

    public static boolean combatRework(Level level) {
        if (level != null) {
            try {
                return level.getGameRules().getBoolean(RULE_COMBAT_REWORK);
            } catch (RuntimeException ignored) {
            }
        }
        return ServerConfig.combatRework();
    }
}
