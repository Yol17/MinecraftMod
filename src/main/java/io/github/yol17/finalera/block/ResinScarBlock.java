package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Tronco que abrió un rayo: la resina y el ámbar quedan a la vista. Se sacan con la mano, una sola vez. */
public class ResinScarBlock extends RotatedPillarBlock {
    public ResinScarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModItems.AMBER.get(), 1 + level.random.nextInt(2)));
            Block.popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(ModItems.RESIN.get(), 1 + level.random.nextInt(3)));
            level.setBlock(pos, ModBlocks.CHARRED_LOG.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS)), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Un hilo de humo, para encontrarlo entre los demás. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + random.nextDouble() * 1.4 - 0.2, pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble() * 1.4 - 0.2, 0.0, 0.02, 0.0);
        }
    }
}
