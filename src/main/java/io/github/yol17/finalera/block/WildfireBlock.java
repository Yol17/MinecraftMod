package io.github.yol17.finalera.block;

import io.github.yol17.finalera.fire.Climate;
import io.github.yol17.finalera.fire.Wildfires;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Fuego que avanza por la vegetación. Quema, ilumina y se apaga como el común; cómo se propaga está en {@link Wildfires}. */
public class WildfireBlock extends FireBlock {
    public WildfireBlock(Properties properties) {
        super(properties);
    }

    /** La forma que toma en ese lugar, según a qué se agarre. */
    public BlockState at(BlockGetter level, BlockPos pos) {
        return getStateForPlacement(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? at(level, pos).setValue(AGE, state.getValue(AGE)) : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (level instanceof ServerLevel server && !old.is(this)) {
            rest(server, pos, server.random);
        }
    }

    private void rest(ServerLevel level, BlockPos pos, RandomSource random) {
        Climate climate = Climate.of(level);
        level.scheduleTick(pos, this, climate.delay() + random.nextInt(climate.jitter()));
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        rest(level, pos, random);
        if (!Wildfires.isAllowed(level)) {
            return;
        }
        if (!state.canSurvive(level, pos)) {
            level.removeBlock(pos, false);
            return;
        }
        int age = Math.min(15, state.getValue(AGE) + 1);
        if (age != state.getValue(AGE)) {
            // La edad no se ve: no hace falta redibujar.
            level.setBlock(pos, state.setValue(AGE, age), Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
        }
        Wildfires.burn(level, pos, age, isNearRain(level, pos));
    }
}
