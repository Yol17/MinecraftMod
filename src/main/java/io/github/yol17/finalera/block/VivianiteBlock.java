package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Cristales que crecen sobre huesos y troncos enterrados. En la oscuridad son transparentes; la luz los oxida y se ponen azules.
 * Como en la realidad, no vuelven atrás. Quien mira si les llega luz es CaveLight.
 */
public class VivianiteBlock extends FormationBlock {
    public static final int DEEPEST = 3;
    public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, DEEPEST);

    public VivianiteBlock(Properties properties) {
        super(properties, 12, 9, false);
        registerDefaultState(defaultBlockState().setValue(TONE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TONE);
    }

    /** Un paso más hacia el azul. */
    public static void darken(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(TONE) < DEEPEST) {
            level.setBlock(pos, state.setValue(TONE, state.getValue(TONE) + 1), Block.UPDATE_CLIENTS);
        }
    }
}
