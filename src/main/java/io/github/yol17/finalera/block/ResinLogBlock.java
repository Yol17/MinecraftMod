package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Araucaria herida, con resina endurecida: da ámbar una vez. */
public class ResinLogBlock extends RotatedPillarBlock {
    public ResinLogBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModItems.AMBER.get(), 1 + level.random.nextInt(2)));
            level.setBlock(pos, ModBlocks.ARAUCARIA_LOG.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS)), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
