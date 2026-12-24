package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import io.github.yol17.finalera.registry.ModFluids;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/** Brea: uno se hunde y queda pegado. Se sale trepando despacio, manteniendo el salto. */
public class TarBlock extends LiquidBlock {
    /** Casi no deja avanzar. Lo vertical compensa que en un líquido se cae mucho más lento. */
    private static final Vec3 STICKY = new Vec3(0.3, 2.0, 0.3);

    public TarBlock(Properties properties) {
        super(ModFluids.TAR.get(), properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, STICKY);
    }

    /** Los animales la esquivan al caminar; igual pueden caer si los empujan o los persiguen. */
    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, Mob mob) {
        return PathType.POWDER_SNOW;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(24) == 0 && level.isEmptyBlock(pos.above())) {
            double x = pos.getX() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.02, z, 0.0, 0.01, 0.0);
            level.playLocalSound(x, pos.getY() + 1.0, z, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.25F, 0.4F + random.nextFloat() * 0.2F, false);
        }
    }
}
