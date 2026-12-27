package io.github.yol17.finalera.fire;

import io.github.yol17.finalera.block.AshBlock;
import io.github.yol17.finalera.block.SmolderingPeatBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** La turba al rojo. */
public final class Embers {
    /** Un paso de los ocho que dura: se corre a la turba de al lado, saca una llama, se moja o se hace ceniza. */
    public static void glow(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (!Wildfires.isAllowed(level)) {
            return;
        }
        Climate climate = Climate.of(level);
        boolean wet = level.isRainingAt(pos.above()) && random.nextFloat() < climate.rainOut() * 0.6F;
        for (Direction side : Direction.values()) {
            wet |= level.getFluidState(pos.relative(side)).is(FluidTags.WATER) && random.nextInt(3) == 0;
        }
        if (wet) {
            level.setBlock(pos, ModBlocks.PEAT.get().defaultBlockState(), Block.UPDATE_ALL);
            return;
        }
        Wildfires.Incident fire = Wildfires.at(level, pos);
        if (random.nextInt(4) == 0) {
            Wildfires.smolder(level, fire, pos.relative(Direction.getRandom(random)));
        }
        BlockPos above = pos.above();
        if (random.nextInt(5) == 0 && level.isEmptyBlock(above) && !level.isRainingAt(above)) {
            Wildfires.grow(level, fire, above);
        }
        int age = state.getValue(SmolderingPeatBlock.AGE);
        level.setBlock(pos, age == 7 ? ModBlocks.ASH.get().defaultBlockState().setValue(AshBlock.FRESH, true) : state.setValue(SmolderingPeatBlock.AGE, age + 1), Block.UPDATE_ALL);
    }

    private Embers() {
    }
}
