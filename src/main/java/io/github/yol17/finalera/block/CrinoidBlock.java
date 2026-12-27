package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lirio de mar: parece una flor, pero es un animal. Se apila: abajo el tallo y arriba la corona. */
public class CrinoidBlock extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty CROWN = BooleanProperty.create("crown");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** El color: cada colonia es de una sola especie, así que cambia por manchas. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty TONE = net.minecraft.world.level.block.state.properties.IntegerProperty.create("tone", 0, 2);
    private static final VoxelShape STEM = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape TOP = Block.box(3, 0, 3, 13, 15, 13);

    public CrinoidBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CROWN, true).setValue(TONE, 0).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CROWN, TONE, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(CROWN) ? TOP : STEM;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER)
                .setValue(CROWN, !context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState under = level.getBlockState(pos.below());
        return under.is(this) || under.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return state.getValue(WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return side == Direction.UP ? state.setValue(CROWN, !neighbor.is(this)) : state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
}
