package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Un montón de barro que dejó la crecida, con algo que asoma. Si nadie lo junta, en un día se seca y desaparece. */
public class FloodFindBlock extends Block {
    public enum Find implements StringRepresentable {
        FOSSIL, AMBER, FISH;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Find> FIND = EnumProperty.create("find", Find.class);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 3, 15);

    public FloodFindBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FIND, Find.FOSSIL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FIND);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    /** Le toca una vez por minuto, más o menos. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(18) == 0) {
            level.removeBlock(pos, false);
        }
    }

    /** El pez coletea: se lo oye y se lo ve de lejos. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FIND) == Find.FISH && random.nextInt(12) == 0) {
            level.playLocalSound(pos, SoundEvents.COD_FLOP, SoundSource.BLOCKS, 0.7F, 0.8F + random.nextFloat() * 0.3F, false);
            for (int i = 0; i < 5; i++) {
                level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.25, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.1, 0.0);
            }
        }
    }
}
