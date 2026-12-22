package io.github.yol17.finalera.fossil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Bloque que el pincel desgasta de a una capa. */
public interface LayeredDig {
    /** @return si había una capa para sacar */
    boolean brushLayer(BlockState state, ServerLevel level, BlockPos pos);
}
