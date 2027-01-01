package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Está solo para que se pueda dibujar la rajadura. */
public class CoreRiftBlockEntity extends BlockEntity {
    public CoreRiftBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CORE_RIFT.get(), pos, state);
    }
}
