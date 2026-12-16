package com.cortes.combat.block;

import com.cortes.combat.registry.ModDamageTypes;
import com.cortes.combat.special.AstralRules;
import com.cortes.combat.special.ManyfoldBook;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * El Residuo Astral: lo que el Colimador deja donde mina, y el precio de minar con el. (o_o)
 *
 * <p>Gemelo 1.20.1: mismo cuerpo que la pata nueva, sin {@code codec()} (en 1.20.1 los bloques
 * no tienen) y el libro escrito se arma con NBT en vez de componentes. Se atraviesa, frena en
 * camara lenta, y dos capas que cubran el cuerpo son la reclamacion del Manyfold. (^_^)</p>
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
            // El residuo se planta (el Colimador o la corona de un bloque roto). (o_o)
            soundAt(level, pos, "cortescombat:residuo_place", 0.8F, 1.0F);
        }
    }

    /** Cuando el residuo desaparece -- roto a mano, por el rayo o al caducar -- suena su rotura. (o_o) */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState,
                         boolean movedByPiston) {
        if (!level.isClientSide && state.is(this) && !newState.is(this)) {
            soundAt(level, pos, "cortescombat:residuo_break", 0.8F, 1.0F);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Un sonido del bloque en el centro de la celda, si el evento existe. (o_o) */
    private static void soundAt(Level level, BlockPos pos, String name, float volume, float pitch) {
        var event = com.cortes.combat.sound.CombatSounds.event(name);
        if (event != null) {
            level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                    event, SoundSource.BLOCKS, volume, pitch);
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
        // **Primero se juntan los bloques de verdad y despues se sortea entre ellos.** Antes se
        // sorteaba una celda del cubo, casi siempre aire, y el residuo se apagaba sin romper nada. (o_o)
        List<BlockPos> candidates = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    BlockPos target = pos.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(target);
                    if (state.isAir() || state.is(this) || !state.getFluidState().isEmpty()) {
                        continue;
                    }
                    // Tambien rompe cofres y maquinaria: el onRemove suelta el contenido. (o_o)
                    if (state.getDestroySpeed(level, target) < 0.0F) {
                        continue;
                    }
                    candidates.add(target);
                }
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        level.destroyBlock(candidates.get(random.nextInt(candidates.size())), true);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, new Vec3(AstralRules.RESIDUE_SLOW_XZ,
                AstralRules.RESIDUE_SLOW_Y, AstralRules.RESIDUE_SLOW_XZ));
        if (level.isClientSide) {
            return;
        }
        if (entity instanceof ItemEntity item && item.getItem().is(Items.WRITABLE_BOOK)) {
            // El libro con pluma que cae en el residuo sale escrito por el Manyfold. (o_o)
            item.setItem(manyfoldBook());
            var mark = com.cortes.combat.sound.CombatSounds.event("cortescombat:desfase_mark");
            if (mark != null) {
                level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        mark, SoundSource.BLOCKS, 0.9F, 0.7F);
            }
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        if (living instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        living.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                AstralRules.RESIDUE_CONFUSION_TICKS, 0, false, false, false));
        if (level.getGameTime() % AstralRules.RESIDUE_DAMAGE_TICKS == 0) {
            living.hurt(level.damageSources().magic(), AstralRules.RESIDUE_DAMAGE);
        }
        if (fullySubmerged(level, living)) {
            // Dos capas cubren el cuerpo entero: el Manyfold lo reclama. (o_o)
            living.invulnerableTime = 0;
            living.hurt(ModDamageTypes.manyfold(living), AstralRules.MANYFOLD_DAMAGE);
        }
    }

    /** Si las dos capas verticales que cubren el cuerpo son residuo. (o_o) */
    private boolean fullySubmerged(Level level, Entity entity) {
        BlockPos feet = BlockPos.containing(entity.getX(), entity.getY() + 0.05D, entity.getZ());
        BlockPos head = BlockPos.containing(entity.getX(),
                entity.getY() + entity.getBbHeight() - 0.05D, entity.getZ());
        return level.getBlockState(feet).is(this) && level.getBlockState(head).is(this);
    }

    /** El libro escrito del Manyfold, con sus paginas en NBT como pide 1.20.1. (o_o) */
    private static ItemStack manyfoldBook() {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        CompoundTag tag = book.getOrCreateTag();
        tag.putString("title", ManyfoldBook.TITLE);
        tag.putString("author", ManyfoldBook.AUTHOR);
        tag.putBoolean("resolved", true);
        ListTag pages = new ListTag();
        for (String page : ManyfoldBook.pages()) {
            pages.add(StringTag.valueOf(page));
        }
        tag.put("pages", pages);
        return book;
    }
}
