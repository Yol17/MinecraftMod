package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Ramas secas enredadas: ceden al caer encima, y del golpe queda muy poco. */
public class DeadBoughsBlock extends Block {
    private static final float LEFT = 0.12F;

    public DeadBoughsBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, LEFT, level.damageSources().fall());
    }
}
