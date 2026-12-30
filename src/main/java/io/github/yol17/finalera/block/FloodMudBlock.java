package io.github.yol17.finalera.block;

import io.github.yol17.finalera.titan.TitanWatch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** El barro que la laguna suma durante la pelea. Cada tanto mira si el titán todavía la tiene crecida, y si no, se va solo. */
public class FloodMudBlock extends SwampMudBlock {
    private static final int LOOK = 40;

    public FloodMudBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, LOOK + level.random.nextInt(LOOK));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (TitanWatch.isFlooded(level, pos)) {
            level.scheduleTick(pos, this, LOOK + random.nextInt(LOOK));
        } else {
            // removeBlock dejaría el barro de siempre, que es de lo que está hecho este líquido.
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }
}
