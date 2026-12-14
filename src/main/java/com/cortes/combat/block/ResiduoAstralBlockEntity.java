package com.cortes.combat.block;

import com.cortes.combat.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * La entidad vacia del Residuo Astral: solo existe para que el renderer dibuje el cubo con el
 * shader proyectivo del portal. El reloj de los pulsos vive en el estado del bloque, asi que
 * aca no hay nada que guardar ni tickear. (o_o)
 */
public class ResiduoAstralBlockEntity extends BlockEntity {

    public ResiduoAstralBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESIDUO_ASTRAL.get(), pos, state);
    }

    /** Una cara se dibuja si el vecino no es opaco, como el cubo de cualquier bloque. (o_o) */
    public boolean shouldRenderFace(Direction face) {
        if (level == null) {
            return true;
        }
        BlockPos neighbour = worldPosition.relative(face);
        return !level.getBlockState(neighbour).isSolidRender(level, neighbour);
    }
}
