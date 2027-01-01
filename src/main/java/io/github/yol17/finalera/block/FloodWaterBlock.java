package io.github.yol17.finalera.block;

import io.github.yol17.finalera.event.EventDirector;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** El agua de la crecida: se ve y se nada como cualquiera, pero no corre. La altura la pone el evento, y es él quien la saca. */
public class FloodWaterBlock extends LiquidBlock {
    public FloodWaterBlock(Properties properties) {
        super(Fluids.WATER, properties);
    }

    /** Con esa altura, de 1 a 8 octavos. */
    public static BlockState of(int amount) {
        return ModBlocks.FLOOD_WATER.get().defaultBlockState().setValue(LEVEL, 8 - Math.clamp(amount, 1, 8));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Por si el juego se cortó mal y nadie se acuerda de ella. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!EventDirector.owns(level, pos)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
    }

    /** Un balde no se la lleva: volvería a estar. */
    @Override
    public ItemStack pickupBlock(Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }
}
