package com.cortes.combat.block;

import com.cortes.combat.special.AstralRules;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * El Residuo Astral: lo que el Colimador deja donde mina, y el precio de minar con el. (o_o)
 *
 * <h2>Lo que hace</h2>
 *
 * <p>Vive cuarenta segundos en veinte pulsos de dos segundos. Cada pulso puede criar un endermite
 * o romper un bloque vecino, y al llegar al ultimo pulso se deshace solo. Parado encima aplica
 * confusion y cobra un corazon cada diez segundos. No tiene item ni loot table: se quita picandolo
 * y no se puede recoger de ninguna manera, Silk Touch incluido. (^_^)</p>
 *
 * <p><b>El reloj vive en el estado, no en el block entity.</b> El contador es el reloj: cada
 * tick programado avanza el pulso y, al final, retira el bloque. Asi el estado entra en la
 * semilla de los chunks y sobrevive a recargar el mundo sin una entidad que guardar. La entidad
 * existe solo para que el renderer dibuje el cubo con el shader proyectivo, igual que el portal
 * del End; el bloque no guarda nada ahi. (o_o)</p>
 *
 * <p><b>{@code BaseEntityBlock} devuelve {@code INVISIBLE} por defecto</b>, que es justo lo que
 * queremos: el modelo del bloque es solo la particula y el cubo lo dibuja el
 * {@code ResiduoAstralRenderer} con {@code astral_block}. (o_o)</p>
 */
public class ResiduoAstralBlock extends BaseEntityBlock {

    /** El pulso actual: de cero al ultimo; el siguiente tick programa el que viene. (o_o) */
    public static final IntegerProperty PULSES =
            IntegerProperty.create("pulses", 0, AstralRules.RESIDUE_PULSES - 1);

    public ResiduoAstralBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PULSES, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(ResiduoAstralBlock::new);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ResiduoAstralBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PULSES);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                        boolean movedByPiston) {
        // El primer pulso corre al plazo, no en el colocar mismo: el rayo puede plantar veinte
        // residuos en un segundo y no queremos que todos pulse a la vez. (o_o)
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, AstralRules.RESIDUE_PULSE_TICKS);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) {
            return;
        }
        pulse(level, pos, random);
        int current = state.getValue(PULSES);
        if (current >= AstralRules.RESIDUE_PULSES - 1) {
            // Cuarenta segundos: el residuo se rompe solo. (o_o)
            level.removeBlock(pos, false);
            return;
        }
        level.setBlock(pos, state.setValue(PULSES, current + 1), 3);
        level.scheduleTick(pos, this, AstralRules.RESIDUE_PULSE_TICKS);
    }

    /** Un pulso: quiza un endermite y quiza un bloque vecino roto. (o_o) */
    private void pulse(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < AstralRules.RESIDUE_ENDERMITE_CHANCE) {
            spawnEndermite(level, pos);
        }
        if (random.nextFloat() < AstralRules.RESIDUE_BREAK_CHANCE) {
            breakNeighbour(level, pos, random);
        }
    }

    private void spawnEndermite(ServerLevel level, BlockPos pos) {
        BlockPos above = pos.above();
        if (!level.getBlockState(above).isAir()) {
            return;
        }
        int nearby = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Endermite.class,
                new net.minecraft.world.phys.AABB(pos)
                        .inflate(AstralRules.RESIDUE_ENDERMITE_RADIUS)).size();
        if (nearby >= AstralRules.RESIDUE_ENDERMITE_MAX) {
            return;
        }
        EntityType.ENDERMITE.spawn(level, above, MobSpawnType.TRIGGERED);
    }

    private void breakNeighbour(ServerLevel level, BlockPos pos, RandomSource random) {
        int radius = AstralRules.RESIDUE_BREAK_RADIUS;
        BlockPos target = pos.offset(
                random.nextInt(radius * 2 + 1) - radius,
                random.nextInt(radius * 2 + 1) - radius,
                random.nextInt(radius * 2 + 1) - radius);
        if (target.equals(pos)) {
            return;
        }
        BlockState state = level.getBlockState(target);
        if (state.isAir() || state.is(this) || !state.getFluidState().isEmpty()) {
            return;
        }
        // Tambien rompe cofres y maquinaria: el onRemove del contenedor suelta el contenido. (o_o)
        if (state.getDestroySpeed(level, target) < 0.0F) {
            return;
        }
        level.destroyBlock(target, true);
    }

    /**
     * Parado encima: confusion fuerte y dano cada diez segundos. (o_o)
     * Servidor solo: el cliente no cobra vida y la confusion syncroniza sola. (^_^)
     */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }
        if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        living.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                AstralRules.RESIDUE_CONFUSION_TICKS, 0, false, false, false));
        if (level.getGameTime() % AstralRules.RESIDUE_DAMAGE_TICKS == 0) {
            living.hurt(level.damageSources().magic(), AstralRules.RESIDUE_DAMAGE);
        }
    }
}
