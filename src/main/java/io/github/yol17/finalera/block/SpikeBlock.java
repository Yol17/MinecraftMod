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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Estalactita, o estalagmita si está parada. Se hace más gruesa sola cuanto más lejos queda de la punta. */
public class SpikeBlock extends Block {
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    /** 0 es la punta. */
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 2);
    private static final VoxelShape[] SHAPES = {Block.box(5, 0, 5, 11, 16, 11), Block.box(4, 0, 4, 12, 16, 12), Block.box(3, 0, 3, 13, 16, 13)};

    public SpikeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HANGING, true).setValue(SIZE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING, SIZE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(SIZE)];
    }

    private static Direction toRock(BlockState state) {
        return state.getValue(HANGING) ? Direction.UP : Direction.DOWN;
    }

    private BlockState sized(BlockState state, LevelReader level, BlockPos pos) {
        BlockState next = level.getBlockState(pos.relative(toRock(state).getOpposite()));
        return state.setValue(SIZE, next.is(this) && next.getValue(HANGING) == state.getValue(HANGING) ? Math.min(2, next.getValue(SIZE) + 1) : 0);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean up = context.getClickedFace() == Direction.DOWN || context.getClickedFace() != Direction.UP && context.getNearestLookingVerticalDirection() == Direction.UP;
        for (boolean hanging : new boolean[] {up, !up}) {
            BlockState state = defaultBlockState().setValue(HANGING, hanging);
            if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                return sized(state, context.getLevel(), context.getClickedPos());
            }
        }
        return null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction side = toRock(state);
        BlockState rock = level.getBlockState(pos.relative(side));
        return rock.is(this) && rock.getValue(HANGING) == state.getValue(HANGING) || rock.isFaceSturdy(level, pos.relative(side), side.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (side.getAxis() != Direction.Axis.Y) {
            return state;
        }
        return state.canSurvive(level, pos) ? sized(state, level, pos) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
    }
}
