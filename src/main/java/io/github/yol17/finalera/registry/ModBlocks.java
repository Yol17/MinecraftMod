package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilSedimentBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FinalEra.MOD_ID);

    public static final DeferredBlock<Block> SEDIMENT = BLOCKS.registerSimpleBlock("sediment",
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.6F).sound(SoundType.GRAVEL));

    public static final DeferredBlock<FossilSedimentBlock> FOSSIL_SEDIMENT = BLOCKS.register("fossil_sediment",
            () -> new FossilSedimentBlock(SEDIMENT.get(), SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED,
                    BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.6F)
                            .sound(SoundType.SUSPICIOUS_GRAVEL).pushReaction(PushReaction.DESTROY)));

    /** Reutiliza la entidad de bloque de la arena sospechosa, que ya sabe guardar y mostrar el hallazgo. */
    public static void addBrushable(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityType.BRUSHABLE_BLOCK, FOSSIL_SEDIMENT.get());
    }

    private ModBlocks() {
    }
}
