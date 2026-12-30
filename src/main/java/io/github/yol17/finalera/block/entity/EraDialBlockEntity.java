package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Está solo para que se pueda dibujar la época elegida. Lo que marca lo guarda el núcleo. */
public class EraDialBlockEntity extends BlockEntity {
    public EraDialBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ERA_DIAL.get(), pos, state);
    }
}
