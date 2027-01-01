package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Al tocarlo dice algo, nada más. */
public class NoticeBlock extends Block {
    private final String message;

    public NoticeBlock(Properties properties, String message) {
        super(properties);
        this.message = message;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        player.displayClientMessage(Component.translatable(message), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
