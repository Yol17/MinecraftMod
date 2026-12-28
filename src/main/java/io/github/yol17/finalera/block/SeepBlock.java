package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Una gotera: una mancha de humedad en el techo, de donde cae una gota cada tanto. Se la escucha antes de verla. */
public class SeepBlock extends FormationBlock {
    private static final int FAR = 14;

    public SeepBlock(Properties properties) {
        super(properties, 12, 1, false);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FACING) != Direction.DOWN || state.getValue(WATERLOGGED) || random.nextInt(3) != 0) {
            return;
        }
        double x = pos.getX() + 0.35 + random.nextDouble() * 0.3;
        double z = pos.getZ() + 0.35 + random.nextDouble() * 0.3;
        level.addParticle(ParticleTypes.DRIPPING_WATER, x, pos.getY() + 0.92, z, 0.0, 0.0, 0.0);
        BlockPos floor = pos;
        while (floor.getY() > pos.getY() - FAR && level.isEmptyBlock(floor.below())) {
            floor = floor.below();
        }
        // El eco: más grave y más fuerte cuanto más alta es la cueva.
        int fall = pos.getY() - floor.getY();
        level.playLocalSound(x, floor.getY(), z, level.getFluidState(floor.below()).isEmpty() ? SoundEvents.POINTED_DRIPSTONE_DRIP_WATER : SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON,
                SoundSource.BLOCKS, 0.35F + fall * 0.05F, 1.15F - fall * 0.035F + random.nextFloat() * 0.1F, false);
    }
}
