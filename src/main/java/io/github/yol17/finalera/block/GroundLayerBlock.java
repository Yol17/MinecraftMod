package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Una capa fina de tierra suelta, para que un escalón de un bloque se suba sin saltar. Al plantar o construir encima, desaparece sola. */
public class GroundLayerBlock extends Block {
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, 7);
    private static final VoxelShape[] SHAPES = new VoxelShape[8];

    static {
        for (int i = 1; i < 8; i++) {
            SHAPES[i] = Block.box(0, 0, 0, 16, i * 2, 16);
        }
    }

    public GroundLayerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LAYERS, 4));
    }

    /** El suelo donde viven los animales de antes, con o sin una capa fina encima. */
    public static boolean isPastGround(BlockState state) {
        return state.is(io.github.yol17.finalera.registry.ModTags.PAST_GROUND) || state.getBlock() instanceof GroundLayerBlock;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(LAYERS)];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        // Como una losa: se pisa arriba, no se atraviesa. Si no, los animales nacerían metidos adentro y el juego los descarta.
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
}
