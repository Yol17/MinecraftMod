package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.DnaExtractorBlock;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.block.IncubatorBlock;
import io.github.yol17.finalera.block.LooseSedimentBlock;
import io.github.yol17.finalera.block.PreparationTableBlock;
import io.github.yol17.finalera.block.PrehistoricPlantBlock;
import io.github.yol17.finalera.block.RiftBlock;
import io.github.yol17.finalera.block.SedimentBlock;
import io.github.yol17.finalera.entity.Species;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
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

    public static final DeferredBlock<LooseSedimentBlock> LOOSE_SEDIMENT = BLOCKS.registerBlock("loose_sediment", LooseSedimentBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.GRAVEL));

    public static final Map<Species, DeferredBlock<FossilBlock>> FOSSILS = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.values()) {
            FOSSILS.put(species, BLOCKS.registerBlock(species.getSerializedName() + "_fossil", properties -> new FossilBlock(species, properties),
                    BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.8F)
                            .sound(SoundType.SUSPICIOUS_GRAVEL).pushReaction(PushReaction.BLOCK)));
        }
    }

    public static final DeferredBlock<PreparationTableBlock> PREPARATION_TABLE = BLOCKS.registerBlock("preparation_table",
            PreparationTableBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F)
                    .sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    public static final DeferredBlock<DnaExtractorBlock> DNA_EXTRACTOR = BLOCKS.registerBlock("dna_extractor",
            DnaExtractorBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0F)
                    .sound(SoundType.METAL).noOcclusion().lightLevel(state -> state.getValue(DnaExtractorBlock.LIT) ? 9 : 0));

    public static final DeferredBlock<IncubatorBlock> INCUBATOR = BLOCKS.registerBlock("incubator",
            IncubatorBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(2.5F)
                    .sound(SoundType.STONE).noOcclusion());

    public static final DeferredBlock<RotatedPillarBlock> ARAUCARIA_LOG = BLOCKS.registerBlock("araucaria_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.0F).sound(SoundType.WOOD).ignitedByLava());
    public static final DeferredBlock<Block> ARAUCARIA_PLANKS = BLOCKS.registerSimpleBlock("araucaria_planks",
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava());
    public static final DeferredBlock<LeavesBlock> ARAUCARIA_LEAVES = BLOCKS.registerBlock("araucaria_leaves", LeavesBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PrehistoricPlantBlock> CYCAD = BLOCKS.registerBlock("cycad", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<PrehistoricPlantBlock> HORSETAIL = BLOCKS.registerBlock("horsetail", PrehistoricPlantBlock::new, plant());

    public static final DeferredBlock<RiftBlock> RIFT = BLOCKS.registerBlock("rift", RiftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).noCollission().noLootTable()
                    .lightLevel(state -> 12).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK));

    private static BlockBehaviour.Properties plant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                .ignitedByLava().pushReaction(PushReaction.DESTROY);
    }

    private ModBlocks() {
    }
}
