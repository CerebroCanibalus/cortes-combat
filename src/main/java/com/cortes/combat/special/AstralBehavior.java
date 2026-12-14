package com.cortes.combat.special;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Las dos preguntas del rayo que necesitan el mundo: que bloque es especial y como se rompe un
 * bloque con sus drops. (o_o)
 *
 * <p><b>Los contenedores sueltan su contenido solos.</b> El {@code onRemove} de cofres, barriles,
 * hornos y tolvas llama a {@code Containers.dropContentsOnDestroy} cuando el estado cambia, y
 * {@code destroyBlock} cambia el estado; adelantar el vaciado a mano lo tiraria dos veces y
 * duplicaria el loot. (^_^)</p>
 */
public final class AstralBehavior {

    private AstralBehavior() {
    }

    /** Si el bloque es cofre, mena, interactuable o maquinaria: el rayo no deja residuo sobre el. (o_o) */
    public static boolean isSpecial(BlockState state) {
        if (state.hasBlockEntity()) {
            return true;
        }
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return AstralRules.isSpecialBlockPath(path);
    }

    /**
     * Rompe el bloque con drops, respetando los que no se pueden romper. (o_o)
     * Devuelve si lo rompio. (^_^)
     */
    public static boolean breakWithDrops(Level level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        return level.destroyBlock(pos, true);
    }
}
