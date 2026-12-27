package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Algo que creció pegado a la roca, en cualquiera de sus caras. Con cincel sale entero; con otra cosa se rompe. */
public class FormationBlock extends Block implements SimpleWaterloggedBlock {
    /** Para dónde apunta: la roca está del otro lado. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private final VoxelShape[] shapes = new VoxelShape[6];
    private final boolean floorOnly;

    public FormationBlock(Properties properties, int width, int height, boolean floorOnly) {
        super(properties);
        this.floorOnly = floorOnly;
        double low = 8 - width / 2.0;
        double high = 8 + width / 2.0;
        shapes[Direction.UP.ordinal()] = Block.box(low, 0, low, high, height, high);
        shapes[Direction.DOWN.ordinal()] = Block.box(low, 16 - height, low, high, 16, high);
        shapes[Direction.NORTH.ordinal()] = Block.box(low, low, 16 - height, high, high, 16);
        shapes[Direction.SOUTH.ordinal()] = Block.box(low, low, 0, high, high, height);
        shapes[Direction.WEST.ordinal()] = Block.box(16 - height, low, low, 16, high, high);
        shapes[Direction.EAST.ordinal()] = Block.box(0, low, low, height, high, high);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).ordinal()];
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, floorOnly ? Direction.UP : context.getClickedFace())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos rock = pos.relative(facing.getOpposite());
        return level.getBlockState(rock).isFaceSturdy(level, rock, facing);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return side == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos) ? state.getFluidState().createLegacyBlock()
                : super.updateShape(state, side, neighbor, level, pos, neighborPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
