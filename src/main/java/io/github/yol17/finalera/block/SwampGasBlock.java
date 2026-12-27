package io.github.yol17.finalera.block;

import io.github.yol17.finalera.gas.GasPocket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/** Gas de la veta. Se atraviesa como el aire. El de verdad no se ve; acá tiene un velo verdoso para que se lo pueda reconocer. */
public class SwampGasBlock extends Block {
    /** Hay una llama cerca: está por explotar. */
    public static final BooleanProperty WARNED = BooleanProperty.create("warned");
    private static final DustParticleOptions VEIL = new DustParticleOptions(new Vector3f(0.62F, 0.70F, 0.36F), 1.3F);

    public SwampGasBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WARNED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WARNED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(WARNED)) {
            GasPocket.finish(level, pos);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + random.nextDouble();
        double z = pos.getZ() + random.nextDouble();
        if (state.getValue(WARNED)) {
            // Azul, como se ponía la llama de las lámparas de los mineros.
            for (int i = 0; i < 6; i++) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(), 0.0, 0.015, 0.0);
            }
        } else {
            level.addParticle(VEIL, x, y, z, 0.0, 0.0, 0.0);
            level.addParticle(VEIL, z - pos.getZ() + pos.getX(), y, x - pos.getX() + pos.getZ(), 0.0, 0.0, 0.0);
        }
    }
}
