package io.github.yol17.finalera.block;

import io.github.yol17.finalera.client.screen.ClientScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** El atril de la entrada de la galería: qué falta de cada colección. */
public class CollectionBoardBlock extends DecorBlock {
    public CollectionBoardBlock(Properties properties) {
        super(properties, Block.box(2, 0, 2, 14, 16, 14));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            ClientScreens.openCollections(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
