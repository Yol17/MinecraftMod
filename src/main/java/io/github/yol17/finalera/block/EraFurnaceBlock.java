package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.EraFurnaceBlockEntity;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Hornos mejorados: el de turba cocina el doble de rápido; el volcánico, además, no gasta combustible. */
public class EraFurnaceBlock extends AbstractFurnaceBlock {
    private final MapCodec<EraFurnaceBlock> codec;
    /** Siempre prendido. */
    public final boolean eternal;

    public EraFurnaceBlock(Properties properties, boolean eternal) {
        super(properties);
        this.eternal = eternal;
        this.codec = simpleCodec(any -> new EraFurnaceBlock(any, eternal));
    }

    @Override
    protected MapCodec<? extends AbstractFurnaceBlock> codec() {
        return codec;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(LIT, eternal);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EraFurnaceBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ERA_FURNACE.get(), EraFurnaceBlockEntity::cook);
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof MenuProvider oven) {
            player.openMenu(oven);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 0.8F, false);
        }
        double x = pos.getX() + 0.5 + state.getValue(FACING).getStepX() * 0.54 + (random.nextDouble() - 0.5) * 0.4 * Math.abs(state.getValue(FACING).getStepZ());
        double z = pos.getZ() + 0.5 + state.getValue(FACING).getStepZ() * 0.54 + (random.nextDouble() - 0.5) * 0.4 * Math.abs(state.getValue(FACING).getStepX());
        level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.3 + random.nextDouble() * 0.3, z, 0.0, 0.0, 0.0);
        if (eternal && random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 0.3, z, 0.0, 0.01, 0.0);
        }
    }
}
