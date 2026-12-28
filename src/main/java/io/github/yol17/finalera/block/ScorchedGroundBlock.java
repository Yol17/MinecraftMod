package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Suelo negro y caliente: abajo arde una veta. Descalzo quema. Por las grietas sale una columna de humo que se ve de lejos. */
public class ScorchedGroundBlock extends Block {
    public static final BooleanProperty VENT = BooleanProperty.create("vent");

    public ScorchedGroundBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(VENT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(VENT);
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (!level.isClientSide && level.getGameTime() % 30 == 0 && entity instanceof Player player && !player.isSteppingCarefully() && player.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
            player.hurt(level.damageSources().hotFloor(), 1.0F);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockState(pos.above()).blocksMotion()) {
            return;
        }
        double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
        double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
        if (state.getValue(VENT)) {
            for (int i = 0; i < 2; i++) {
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, x, pos.getY() + 1.0 + i * 0.6, z, 0.0, 0.07, 0.0);
            }
        } else if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.02, z, 0.0, 0.01, 0.0);
        }
    }
}
