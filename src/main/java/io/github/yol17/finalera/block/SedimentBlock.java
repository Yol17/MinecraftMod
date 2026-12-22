package io.github.yol17.finalera.block;

import io.github.yol17.finalera.fossil.LayeredDig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/** Sedimento de cuatro capas: el pincel saca una y cada golpe de pala, dos. */
public class SedimentBlock extends Block implements LayeredDig {
    public static final int MAX = 4;
    public static final IntegerProperty HEIGHT = IntegerProperty.create("height", 1, MAX);
    private static final VoxelShape[] SHAPES = new VoxelShape[MAX + 1];

    static {
        for (int i = 1; i <= MAX; i++) {
            SHAPES[i] = Block.box(0, 0, 0, 16, i * 4, 16);
        }
    }

    public SedimentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HEIGHT, MAX));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(HEIGHT)];
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(HEIGHT) < MAX;
    }

    @Override
    public boolean brushLayer(BlockState state, ServerLevel level, BlockPos pos) {
        int height = state.getValue(HEIGHT);
        if (height > 1) {
            level.setBlock(pos, state.setValue(HEIGHT, height - 1), Block.UPDATE_ALL);
        } else {
            level.destroyBlock(pos, true);
        }
        return true;
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        int height = state.getValue(HEIGHT);
        int removed = player.getMainHandItem().canPerformAction(ItemAbilities.SHOVEL_DIG) ? 2 : 1;
        if (player.isCreative() || height <= removed) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        level.setBlock(pos, state.setValue(HEIGHT, height - removed), Block.UPDATE_ALL);
        return false;
    }
}
