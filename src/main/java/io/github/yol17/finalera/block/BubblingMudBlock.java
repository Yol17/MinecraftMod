package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Barro del fondo de un charco por donde se escapa gas. Las burbujas avisan que abajo hay una veta de carbón. */
public class BubblingMudBlock extends Block {
    public BubblingMudBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockPos top = pos.above();
        while (top.getY() < pos.getY() + 6 && level.getFluidState(top).is(FluidTags.WATER)) {
            top = top.above();
        }
        if (top.equals(pos.above())) {
            return;
        }
        double x = pos.getX() + 0.2 + random.nextDouble() * 0.6;
        double z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
        for (int i = 0; i < 4; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.BUBBLE_COLUMN_UP, x + random.nextDouble() * 0.2, pos.getY() + 1.05 + i * 0.25, z + random.nextDouble() * 0.2, 0.0, 0.08, 0.0);
        }
        for (int i = 0; i < 3; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.BUBBLE_POP, x + random.nextGaussian() * 0.12, top.getY() - 0.06, z + random.nextGaussian() * 0.12, 0.0, 0.02, 0.0);
        }
        if (random.nextInt(3) == 0) {
            level.playLocalSound(x, top.getY(), z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.5F + random.nextFloat() * 0.3F, 0.5F + random.nextFloat() * 0.5F, false);
        }
    }
}
