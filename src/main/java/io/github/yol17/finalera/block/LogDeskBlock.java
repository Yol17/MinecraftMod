package io.github.yol17.finalera.block;

import io.github.yol17.finalera.client.screen.ClientScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** La mesa del camarote. El cuaderno está siempre abierto arriba: se lee sin llevarlo encima. */
public class LogDeskBlock extends DecorBlock {
    public LogDeskBlock(Properties properties) {
        super(properties, Block.box(0, 0, 0, 16, 13, 16));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            ClientScreens.openNotebook();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
