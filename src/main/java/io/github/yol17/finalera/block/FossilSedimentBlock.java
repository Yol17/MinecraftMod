package io.github.yol17.finalera.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Sedimento que se limpia con el pincel. A diferencia de la arena sospechosa, no se cae. */
public class FossilSedimentBlock extends BrushableBlock {
    public FossilSedimentBlock(Block turnsInto, SoundEvent brushSound, SoundEvent completedSound, Properties properties) {
        super(turnsInto, brushSound, completedSound, properties);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushableBlockEntity brushable) {
            brushable.checkReset();
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // Sin partículas de caída.
    }
}
