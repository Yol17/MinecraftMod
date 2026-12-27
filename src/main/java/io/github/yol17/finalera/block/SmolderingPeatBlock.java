package io.github.yol17.finalera.block;

import io.github.yol17.finalera.fire.Embers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Turba al rojo: arde sin llama durante minutos, larga humo y cada tanto vuelve a sacar fuego. */
public class SmolderingPeatBlock extends Block {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
    private static final int STEP = 300;

    public SmolderingPeatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, STEP + level.random.nextInt(100));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, STEP + random.nextInt(100));
        Embers.glow(level, pos, state, random);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!level.isEmptyBlock(pos.above())) {
            return;
        }
        double x = pos.getX() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x, pos.getY() + 1.05, z, 0.0, 0.05, 0.0);
        } else {
            level.addParticle(ParticleTypes.LARGE_SMOKE, x, pos.getY() + 1.02, z, 0.0, 0.01, 0.0);
        }
        if (random.nextInt(20) == 0) {
            level.playLocalSound(x, pos.getY() + 1.0, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.4F, 0.6F, false);
        }
    }
}
