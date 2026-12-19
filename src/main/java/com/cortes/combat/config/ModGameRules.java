package com.cortes.combat.config;

import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

/**
 * Los game rules del mod.
 *
 * <h2>El interruptor de supervivencia ya NO es un game rule</h2>
 *
 * <p>Existio {@code doCortesReworkFood} y se quito (ronda de playtest #3, 2026-12-17): la
 * gamerule se guardaba en el mundo, el cliente de la 1.21.1 no la recibe (su {@code ClientLevel}
 * tiene reglas por defecto), y un mundo con la regla en false quedaba apagado sin que el archivo
 * de config lo dijera. El unico interruptor es {@code survivalRework} en
 * {@code cortescombat-server.toml} ({@code ServerConfig.survivalRework()}). El game rule viejo
 * que quede en un level.dat existente se ignora. (o_o)</p>
 */
public final class ModGameRules {

    /** Si el rework de combate esta activo en este mundo. (o_o) */
    public static final GameRules.Key<GameRules.BooleanValue> RULE_COMBAT_REWORK =
            GameRules.register("doCortesReworkCombat", GameRules.Category.PLAYER,
                    GameRules.BooleanValue.create(true));

    private ModGameRules() {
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
