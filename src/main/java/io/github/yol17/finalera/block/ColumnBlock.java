package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Una estalactita y una estalagmita que se encontraron. Se ensancha en las puntas. */
public class ColumnBlock extends Block {
    public static final BooleanProperty TOP = BlockStateProperties.UP;
    public static final BooleanProperty BOTTOM = BlockStateProperties.DOWN;
    private static final VoxelShape SHAFT = Block.box(4, 0, 4, 12, 16, 12);
    private static final VoxelShape HEAD = Block.box(2, 11, 2, 14, 16, 14);
    private static final VoxelShape FOOT = Block.box(2, 0, 2, 14, 5, 14);

    public ColumnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TOP, true).setValue(BOTTOM, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TOP, BOTTOM);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = state.getValue(TOP) ? Shapes.or(SHAFT, HEAD) : SHAFT;
        return state.getValue(BOTTOM) ? Shapes.or(shape, FOOT) : shape;
    }

    public BlockState joined(LevelReader level, BlockPos pos) {
        return defaultBlockState().setValue(TOP, !level.getBlockState(pos.above()).is(this)).setValue(BOTTOM, !level.getBlockState(pos.below()).is(this));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.UP ? state.setValue(TOP, !neighbor.is(this)) : side == Direction.DOWN ? state.setValue(BOTTOM, !neighbor.is(this)) : state;
    }
}
