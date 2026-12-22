package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.block.PreparationTableBlock;
import io.github.yol17.finalera.block.SedimentBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(FinalEra.MOD_ID);

    public static final DeferredBlock<SedimentBlock> SEDIMENT = BLOCKS.registerBlock("sediment", SedimentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6F).sound(SoundType.GRAVEL));

    public static final DeferredBlock<FossilBlock> GASPARINISAURA_FOSSIL = BLOCKS.registerBlock("gasparinisaura_fossil",
            FossilBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8F)
                    .sound(SoundType.SUSPICIOUS_GRAVEL).pushReaction(PushReaction.BLOCK));

    public static final DeferredBlock<PreparationTableBlock> PREPARATION_TABLE = BLOCKS.registerBlock("preparation_table",
            PreparationTableBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F)
                    .sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    private ModBlocks() {
    }
}
