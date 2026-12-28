package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import java.util.ArrayDeque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Roca floja, de techo o de piso. Con pasos cerca cruje, larga polvo y al rato cae y queda hecha piedras. Solo cae ella: lo de
 * alrededor, natural o construido, no se toca. No cae si tiene algo macizo abajo o un puntal de madera cerca.
 */
public class CrackedRockBlock extends Block implements Fallable {
    public static final BooleanProperty SHAKING = BooleanProperty.create("shaking");
    /** Lo menos que tarda en caer desde el primer crujido, en ticks. */
    public static final int WARNING = 24;
    /** Lo más que se viene abajo de una vez. */
    public static final int MOST = 24;

    public CrackedRockBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(RubbleBlock.ROCK, RubbleBlock.Rock.STONE).setValue(SHAKING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(RubbleBlock.ROCK, SHAKING);
    }

    private static boolean isLoose(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.CRACKED_ROCK.get());
    }

    /** Un tronco o una cerca que llega hasta el techo, a dos bloques o menos, lo sostiene. */
    public static boolean isPropped(LevelReader level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, -1, 2))) {
            if (level.getBlockState(near).is(ModTags.PIT_PROPS)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canFall(LevelReader level, BlockPos pos) {
        return FallingBlock.isFree(level.getBlockState(pos.below())) && !isPropped(level, pos);
    }

    /** Cruje el pedazo entero, y cada bloque cae un poco después que el anterior. */
    public static void shake(ServerLevel level, BlockPos start) {
        BlockState first = level.getBlockState(start);
        if (!isLoose(level, start) || first.getValue(SHAKING) || !canFall(level, start)) {
            return;
        }
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(start.immutable()));
        while (!next.isEmpty() && found.size() < MOST) {
            BlockPos pos = next.poll();
            if (level.isLoaded(pos) && isLoose(level, pos) && canFall(level, pos) && found.add(pos)) {
                // También en diagonal: los techos de cueva van en escalones.
                for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                    next.add(near.immutable());
                }
            }
        }
        int delay = WARNING;
        for (BlockPos pos : found) {
            level.setBlock(pos, level.getBlockState(pos).setValue(SHAKING, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, ModBlocks.CRACKED_ROCK.get(), delay);
            delay += 1 + level.random.nextInt(3);
        }
        level.playSound(null, start, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.6F, 0.45F);
        level.playSound(null, start, SoundEvents.POINTED_DRIPSTONE_LAND, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SHAKING)) {
            return;
        }
        BlockState calm = state.setValue(SHAKING, false);
        if (!canFall(level, pos)) {
            level.setBlock(pos, calm, Block.UPDATE_CLIENTS);
            return;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, calm);
        falling.setHurtsEntities(1.5F, 9);
        falling.dropItem = false;
        level.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaced, FallingBlockEntity falling) {
        BlockState rubble = ModBlocks.LOOSE_ROCKS.get().defaultBlockState().setValue(RubbleBlock.ROCK, state.getValue(RubbleBlock.ROCK)).setValue(RubbleBlock.WATERLOGGED, replaced.getFluidState().isSource());
        level.setBlockAndUpdate(pos, rubble.canSurvive(level, pos) ? rubble : replaced.getFluidState().createLegacyBlock());
        level.playSound(null, pos, SoundEvents.DEEPSLATE_FALL, SoundSource.BLOCKS, 1.4F, 0.6F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 14, 0.4, 0.1, 0.4, 0.08);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean shaking = state.getValue(SHAKING);
        // Aun quieta suelta un polvillo cada tanto: es la pista para reconocerla.
        if ((shaking || random.nextInt(24) == 0) && FallingBlock.isFree(level.getBlockState(pos.below()))) {
            for (int i = 0; i < (shaking ? 5 : 1); i++) {
                level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), pos.getX() + random.nextDouble(), pos.getY() - 0.05, pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
            }
        }
    }
}
