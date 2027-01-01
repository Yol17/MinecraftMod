package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.block.FoundryMouthBlock;
import io.github.yol17.finalera.block.NoticeBlock;
import io.github.yol17.finalera.block.LabMachineBlock;
import io.github.yol17.finalera.block.ShowcaseBlock;
import io.github.yol17.finalera.block.CollectionBoardBlock;
import io.github.yol17.finalera.block.SeabedBlock;
import io.github.yol17.finalera.block.AnthraciteBlock;
import io.github.yol17.finalera.block.ColumnBlock;
import io.github.yol17.finalera.block.CrinoidBlock;
import io.github.yol17.finalera.block.CurtainBlock;
import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.SpikeBlock;
import io.github.yol17.finalera.block.VivianiteBlock;
import io.github.yol17.finalera.block.LianaBlock;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.block.DecorBlock;
import io.github.yol17.finalera.block.StationBlock;
import io.github.yol17.finalera.block.ChargeLightBlock;
import io.github.yol17.finalera.block.RiftCellBlock;
import io.github.yol17.finalera.block.RiftTearBlock;
import io.github.yol17.finalera.block.BridgeBlock;
import io.github.yol17.finalera.block.CoreRiftBlock;
import io.github.yol17.finalera.block.CellDockBlock;
import io.github.yol17.finalera.block.CabinChestBlock;
import io.github.yol17.finalera.block.DepotMouthBlock;
import io.github.yol17.finalera.block.NacreDrawerBlock;
import io.github.yol17.finalera.block.LogDeskBlock;
import io.github.yol17.finalera.block.EraDialBlock;
import net.minecraft.world.level.block.TransparentBlock;
import io.github.yol17.finalera.block.EraChestBlock;
import io.github.yol17.finalera.block.HotStoneOvenBlock;
import io.github.yol17.finalera.block.EraFurnaceBlock;
import io.github.yol17.finalera.block.RoomConsoleBlock;
import io.github.yol17.finalera.block.ShellDoorBlock;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.DnaExtractorBlock;
import io.github.yol17.finalera.block.FloatingPlantBlock;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.block.IncubatorBlock;
import io.github.yol17.finalera.block.LooseSedimentBlock;
import io.github.yol17.finalera.block.NestBlock;
import io.github.yol17.finalera.block.PalmCrownBlock;
import io.github.yol17.finalera.block.PalmTrunkBlock;
import io.github.yol17.finalera.block.PreparationTableBlock;
import io.github.yol17.finalera.block.PrehistoricPlantBlock;
import io.github.yol17.finalera.block.ResinLogBlock;
import io.github.yol17.finalera.block.RiftBlock;
import io.github.yol17.finalera.block.SedimentBlock;
import io.github.yol17.finalera.block.GastrolithBlock;
import io.github.yol17.finalera.block.SulfurBlock;
import io.github.yol17.finalera.block.TarBlock;
import io.github.yol17.finalera.block.AncientFossilBlock;
import io.github.yol17.finalera.block.AshBlock;
import io.github.yol17.finalera.block.SmolderingPeatBlock;
import io.github.yol17.finalera.block.WildfireBlock;
import io.github.yol17.finalera.block.BurningTorchBlock;
import io.github.yol17.finalera.block.BurningWallTorchBlock;
import io.github.yol17.finalera.block.BurntTorchBlock;
import io.github.yol17.finalera.block.BurntWallTorchBlock;
import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.block.FloodMudBlock;
import io.github.yol17.finalera.block.SwampMudBlock;
import io.github.yol17.finalera.block.TitanFireBlock;
import io.github.yol17.finalera.block.TitanRiftBlock;
import io.github.yol17.finalera.entity.Species;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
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
    public static final DeferredBlock<LeavesBlock> ARAUCARIA_LEAVES = BLOCKS.registerBlock("araucaria_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<PrehistoricPlantBlock> CYCAD = BLOCKS.registerBlock("cycad", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<PrehistoricPlantBlock> HORSETAIL = BLOCKS.registerBlock("horsetail", properties -> new PrehistoricPlantBlock(properties, true), plant());

    /** Herida con resina endurecida: guarda ámbar. */
    public static final DeferredBlock<ResinLogBlock> RESIN_LOG = BLOCKS.registerBlock("resin_log", ResinLogBlock::new, wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<RotatedPillarBlock> CHEIROLEPIS_LOG = BLOCKS.registerBlock("cheirolepis_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<Block> CHEIROLEPIS_PLANKS = BLOCKS.registerSimpleBlock("cheirolepis_planks", wood(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<LeavesBlock> CHEIROLEPIS_LEAVES = BLOCKS.registerBlock("cheirolepis_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> PALM_LOG = BLOCKS.registerBlock("palm_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> PALM_PLANKS = BLOCKS.registerSimpleBlock("palm_planks", wood(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<LeavesBlock> PALM_LEAVES = BLOCKS.registerBlock("palm_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<PrehistoricPlantBlock> DRY_FERN = BLOCKS.registerBlock("dry_fern", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<PrehistoricPlantBlock> TREE_FERN = BLOCKS.registerBlock("tree_fern", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<PrehistoricPlantBlock> CATTAIL = BLOCKS.registerBlock("cattail", properties -> new PrehistoricPlantBlock(properties, true), plant());
    public static final DeferredBlock<RotatedPillarBlock> NOTHOFAGUS_LOG = BLOCKS.registerBlock("nothofagus_log", RotatedPillarBlock::new, wood(MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<Block> NOTHOFAGUS_PLANKS = BLOCKS.registerSimpleBlock("nothofagus_planks", wood(MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<LeavesBlock> NOTHOFAGUS_LEAVES = BLOCKS.registerBlock("nothofagus_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> GINKGO_LOG = BLOCKS.registerBlock("ginkgo_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<Block> GINKGO_PLANKS = BLOCKS.registerSimpleBlock("ginkgo_planks", wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<LeavesBlock> GINKGO_LEAVES = BLOCKS.registerBlock("ginkgo_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<PrehistoricPlantBlock> GUNNERA = BLOCKS.registerBlock("gunnera", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<PrehistoricPlantBlock> BENNETTITE = BLOCKS.registerBlock("bennettite", PrehistoricPlantBlock::new, plant());
    /** Lirio de mar. */
    public static final DeferredBlock<CrinoidBlock> CRINOID = BLOCKS.registerBlock("crinoid", CrinoidBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).noCollission().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SeabedBlock> PHYLLOID_ALGAE = BLOCKS.registerBlock("phylloid_algae", properties -> new SeabedBlock(properties, 13, 13, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SeabedBlock> HORN_CORAL = BLOCKS.registerBlock("horn_coral", properties -> new SeabedBlock(properties, 12, 11, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).noCollission().instabreak().sound(SoundType.CORAL_BLOCK).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SeabedBlock> BRYOZOAN = BLOCKS.registerBlock("bryozoan", properties -> new SeabedBlock(properties, 13, 13, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().instabreak().sound(SoundType.CORAL_BLOCK).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SeabedBlock> BRACHIOPODS = BLOCKS.registerBlock("brachiopods", properties -> new SeabedBlock(properties, 12, 5, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).noCollission().instabreak().sound(SoundType.CORAL_BLOCK).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SeabedBlock> SEA_URCHIN = BLOCKS.registerBlock("sea_urchin", properties -> new SeabedBlock(properties, 12, 9, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_PURPLE).noCollission().instabreak().sound(SoundType.CORAL_BLOCK).pushReaction(PushReaction.DESTROY));
    /** Coral de tubos, como un órgano. */
    public static final DeferredBlock<SeabedBlock> SYRINGOPORA = BLOCKS.registerBlock("syringopora", properties -> new SeabedBlock(properties, 13, 12, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).noCollission().instabreak().sound(SoundType.CORAL_BLOCK).pushReaction(PushReaction.DESTROY));
    /** De las pocas cosas que viven donde no llega la luz. */
    public static final DeferredBlock<SeabedBlock> GLASS_SPONGE = BLOCKS.registerBlock("glass_sponge", properties -> new SeabedBlock(properties, 10, 15, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).noCollission().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));
    /** Barro del fondo sin oxígeno, hecho piedra. */
    public static final DeferredBlock<Block> BLACK_SHALE = BLOCKS.registerSimpleBlock("black_shale",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.2F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_TILES));
    /** Bocha de carbonato de hierro: el hierro del Carbonífero. A veces guarda un animal entero. */
    public static final DeferredBlock<Block> SIDERITE_NODULE = BLOCKS.registerSimpleBlock("siderite_nodule",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.5F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.TUFF));
    public static final DeferredBlock<Block> PYRITE_ORE = BLOCKS.registerSimpleBlock("pyrite_ore",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 3.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    public static final DeferredBlock<AnthraciteBlock> ANTHRACITE_ORE = BLOCKS.registerBlock("anthracite_ore", AnthraciteBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(5.0F, 6.0F).sound(SoundType.DEEPSLATE));
    /** La misma, con una película de óxido finita que separa los colores, como el aceite en el agua. */
    public static final DeferredBlock<AnthraciteBlock> IRIDESCENT_ANTHRACITE = BLOCKS.registerBlock("iridescent_anthracite", AnthraciteBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(5.0F, 6.0F).sound(SoundType.DEEPSLATE));
    /** Lutita cocida por una veta que ardió abajo. */
    public static final DeferredBlock<Block> CLINKER = BLOCKS.registerSimpleBlock("clinker",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_RED).strength(1.6F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.NETHER_BRICKS));
    public static final DeferredBlock<VivianiteBlock> VIVIANITE = BLOCKS.registerBlock("vivianite", VivianiteBlock::new, formation(MapColor.COLOR_BLUE, SoundType.AMETHYST_CLUSTER));
    public static final DeferredBlock<FormationBlock> PYRITE_SUN = BLOCKS.registerBlock("pyrite_sun", properties -> new FormationBlock(properties, 14, 2, false), formation(MapColor.GOLD, SoundType.METAL));
    public static final DeferredBlock<FormationBlock> CAVE_PEARLS = BLOCKS.registerBlock("cave_pearls", properties -> new FormationBlock(properties, 12, 4, true), formation(MapColor.QUARTZ, SoundType.CALCITE));
    public static final DeferredBlock<FormationBlock> SULFUR_CRUST = BLOCKS.registerBlock("sulfur_crust", properties -> new FormationBlock(properties, 14, 4, false), formation(MapColor.COLOR_YELLOW, SoundType.CALCITE));
    public static final DeferredBlock<FormationBlock> SAL_AMMONIAC = BLOCKS.registerBlock("sal_ammoniac", properties -> new FormationBlock(properties, 12, 9, false), formation(MapColor.SNOW, SoundType.AMETHYST_CLUSTER));
    public static final DeferredBlock<FormationBlock> VEIN_QUARTZ = BLOCKS.registerBlock("vein_quartz", properties -> new FormationBlock(properties, 12, 12, false), formation(MapColor.QUARTZ, SoundType.AMETHYST_CLUSTER));
    public static final DeferredBlock<FormationBlock> GYPSUM_FLOWER = BLOCKS.registerBlock("gypsum_flower", properties -> new FormationBlock(properties, 12, 9, false), formation(MapColor.SNOW, SoundType.CALCITE));
    public static final DeferredBlock<SpikeBlock> STALACTITE = BLOCKS.registerBlock("stalactite", SpikeBlock::new, formation(MapColor.TERRACOTTA_WHITE, SoundType.POINTED_DRIPSTONE));
    public static final DeferredBlock<ColumnBlock> CAVE_COLUMN = BLOCKS.registerBlock("cave_column", ColumnBlock::new, formation(MapColor.TERRACOTTA_WHITE, SoundType.DRIPSTONE_BLOCK).strength(1.0F));
    public static final DeferredBlock<CurtainBlock> STONE_CURTAIN = BLOCKS.registerBlock("stone_curtain", CurtainBlock::new, formation(MapColor.TERRACOTTA_WHITE, SoundType.DRIPSTONE_BLOCK));
    /** Esponja con esqueleto de piedra, de las que levantaban arrecifes. */
    public static final DeferredBlock<Block> CHAETETID = BLOCKS.registerSimpleBlock("chaetetid",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.2F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.CORAL_BLOCK));
    /** Caliza hecha casi toda de fusulínidos. */
    public static final DeferredBlock<Block> FUSULINID_LIMESTONE = BLOCKS.registerSimpleBlock("fusulinid_limestone",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.4F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.CALCITE));
    public static final DeferredBlock<PrehistoricPlantBlock> CLUBMOSS = BLOCKS.registerBlock("clubmoss", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<FloatingPlantBlock> LOTUS = BLOCKS.registerBlock("lotus", FloatingPlantBlock::new, fixedPlant());
    public static final DeferredBlock<FloatingPlantBlock> AZOLLA = BLOCKS.registerBlock("azolla", FloatingPlantBlock::new, fixedPlant());
    public static final DeferredBlock<RotatedPillarBlock> ARAUCARIA_WOOD = BLOCKS.registerBlock("araucaria_wood", RotatedPillarBlock::new, wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<RotatedPillarBlock> CHEIROLEPIS_WOOD = BLOCKS.registerBlock("cheirolepis_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<RotatedPillarBlock> NOTHOFAGUS_WOOD = BLOCKS.registerBlock("nothofagus_wood", RotatedPillarBlock::new, wood(MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<RotatedPillarBlock> GINKGO_WOOD = BLOCKS.registerBlock("ginkgo_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<RotatedPillarBlock> LEPIDODENDRON_LOG = BLOCKS.registerBlock("lepidodendron_log", RotatedPillarBlock::new, wood(MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> LEPIDODENDRON_PLANKS = BLOCKS.registerSimpleBlock("lepidodendron_planks", wood(MapColor.COLOR_GRAY));
    public static final DeferredBlock<LeavesBlock> LEPIDODENDRON_LEAVES = BLOCKS.registerBlock("lepidodendron_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> LEPIDODENDRON_WOOD = BLOCKS.registerBlock("lepidodendron_wood", RotatedPillarBlock::new, wood(MapColor.COLOR_GRAY));
    public static final DeferredBlock<RotatedPillarBlock> SIGILLARIA_LOG = BLOCKS.registerBlock("sigillaria_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_GREEN));
    public static final DeferredBlock<Block> SIGILLARIA_PLANKS = BLOCKS.registerSimpleBlock("sigillaria_planks", wood(MapColor.TERRACOTTA_GREEN));
    public static final DeferredBlock<LeavesBlock> SIGILLARIA_LEAVES = BLOCKS.registerBlock("sigillaria_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> SIGILLARIA_WOOD = BLOCKS.registerBlock("sigillaria_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_GREEN));
    /** Tronco de cordaites podrido por dentro: el agujero se ve de punta a punta, y ahí vive el Archaeothyris. */
    public static final DeferredBlock<RotatedPillarBlock> HOLLOW_LOG = BLOCKS.registerBlock("hollow_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_BROWN).noOcclusion());
    public static final DeferredBlock<RotatedPillarBlock> CORDAITES_LOG = BLOCKS.registerBlock("cordaites_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> CORDAITES_PLANKS = BLOCKS.registerSimpleBlock("cordaites_planks", wood(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<LeavesBlock> CORDAITES_LEAVES = BLOCKS.registerBlock("cordaites_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> CORDAITES_WOOD = BLOCKS.registerBlock("cordaites_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_BROWN));
    /** Helecho del alto de un árbol: el tronco es una maraña de raíces. */
    public static final DeferredBlock<PalmTrunkBlock> PSARONIUS_TRUNK = BLOCKS.registerBlock("psaronius_trunk", PalmTrunkBlock::new, wood(MapColor.COLOR_BROWN).noOcclusion());
    public static final DeferredBlock<PalmCrownBlock> PSARONIUS_CROWN = BLOCKS.registerBlock("psaronius_crown", PalmCrownBlock::new, fixedPlant());
    /** Rastrera, con las hojas en ruedas. */
    public static final DeferredBlock<PrehistoricPlantBlock> SPHENOPHYLLUM = BLOCKS.registerBlock("sphenophyllum", PrehistoricPlantBlock::new, plant());
    /** Helecho con semillas que trepaba por los troncos. */
    public static final DeferredBlock<LianaBlock> MARIOPTERIS = BLOCKS.registerBlock("mariopteris", LianaBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().noCollission().strength(0.2F).sound(SoundType.VINE).ignitedByLava().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PrehistoricPlantBlock> MEDULLOSA = BLOCKS.registerBlock("medullosa", PrehistoricPlantBlock::new, plant());
    public static final DeferredBlock<RotatedPillarBlock> WALCHIA_LOG = BLOCKS.registerBlock("walchia_log", RotatedPillarBlock::new, wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> WALCHIA_PLANKS = BLOCKS.registerSimpleBlock("walchia_planks", wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<LeavesBlock> WALCHIA_LEAVES = BLOCKS.registerBlock("walchia_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> WALCHIA_WOOD = BLOCKS.registerBlock("walchia_wood", RotatedPillarBlock::new, wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<RotatedPillarBlock> DICROIDIUM_LOG = BLOCKS.registerBlock("dicroidium_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<Block> DICROIDIUM_PLANKS = BLOCKS.registerSimpleBlock("dicroidium_planks", wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<LeavesBlock> DICROIDIUM_LEAVES = BLOCKS.registerBlock("dicroidium_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> DICROIDIUM_WOOD = BLOCKS.registerBlock("dicroidium_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<RotatedPillarBlock> PODOCARP_LOG = BLOCKS.registerBlock("podocarp_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> PODOCARP_PLANKS = BLOCKS.registerSimpleBlock("podocarp_planks", wood(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<LeavesBlock> PODOCARP_LEAVES = BLOCKS.registerBlock("podocarp_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> PODOCARP_WOOD = BLOCKS.registerBlock("podocarp_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<RotatedPillarBlock> SEQUOIA_LOG = BLOCKS.registerBlock("sequoia_log", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<Block> SEQUOIA_PLANKS = BLOCKS.registerSimpleBlock("sequoia_planks", wood(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<LeavesBlock> SEQUOIA_LEAVES = BLOCKS.registerBlock("sequoia_leaves", LeavesBlock::new, leaves());
    public static final DeferredBlock<RotatedPillarBlock> SEQUOIA_WOOD = BLOCKS.registerBlock("sequoia_wood", RotatedPillarBlock::new, wood(MapColor.TERRACOTTA_ORANGE));
    /** Tronco quemado de los incendios del final del Carbonífero. */
    public static final DeferredBlock<RotatedPillarBlock> CHARRED_LOG = BLOCKS.registerBlock("charred_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.2F, 2.0F).sound(SoundType.NETHER_WOOD));
    /** De un volcán o de un incendio. Las plantas crecen bien encima. */
    public static final DeferredBlock<AshBlock> ASH = BLOCKS.registerBlock("ash", AshBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.4F).sound(SoundType.SAND));
    /** Lo que queda cuando se seca una laguna salada. */
    public static final DeferredBlock<Block> GYPSUM = BLOCKS.registerSimpleBlock("gypsum",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.0F, 3.0F).sound(SoundType.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<SulfurBlock> SULFUR = BLOCKS.registerBlock("sulfur", SulfurBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8F, 2.0F).sound(SoundType.TUFF).requiresCorrectToolForDrops());
    public static final DeferredBlock<GastrolithBlock> GASTROLITH = BLOCKS.registerBlock("gastrolith", GastrolithBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).noCollission().instabreak().sound(SoundType.STONE).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY));
    /** Helecho con hojas como paraguas. */
    public static final DeferredBlock<PrehistoricPlantBlock> CLATHROPTERIS = BLOCKS.registerBlock("clathropteris", PrehistoricPlantBlock::new, plant());
    /** Cola de caballo gigante. Un bloque por cada nudo del tallo. */
    public static final DeferredBlock<PalmTrunkBlock> CALAMITES = BLOCKS.registerBlock("calamites", PalmTrunkBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.6F).sound(SoundType.BAMBOO).noOcclusion().ignitedByLava());
    /** Plantas a medio pudrir. En el horno se vuelve carbón, que es lo que pasó de verdad, pero con más apuro. */
    public static final DeferredBlock<Block> PEAT = BLOCKS.registerSimpleBlock("peat",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(SoundType.MUD));
    /** De lo que está hecha la máquina después de la caída. */
    public static final DeferredBlock<Block> AMMONITE_SHELL = BLOCKS.registerSimpleBlock("ammonite_shell", shell(MapColor.SAND));
    public static final DeferredBlock<Block> AMMONITE_RIB = BLOCKS.registerSimpleBlock("ammonite_rib", shell(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<PalmTrunkBlock> PALM_TRUNK = BLOCKS.registerBlock("palm_trunk", PalmTrunkBlock::new,
            wood(MapColor.TERRACOTTA_LIGHT_GRAY).noOcclusion());
    public static final DeferredBlock<PalmCrownBlock> PALM_CROWN = BLOCKS.registerBlock("palm_crown", PalmCrownBlock::new, fixedPlant());
    public static final DeferredBlock<TarBlock> TAR = BLOCKS.registerBlock("tar", TarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(100.0F).noCollission().replaceable().liquid().noLootTable()
                    .sound(SoundType.EMPTY).pushReaction(PushReaction.DESTROY));
    /** Madera hecha piedra, del desierto de Kokorkom. */
    public static final DeferredBlock<RotatedPillarBlock> PETRIFIED_LOG = BLOCKS.registerBlock("petrified_log", RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).strength(1.8F, 6.0F).sound(SoundType.BASALT).requiresCorrectToolForDrops());
    /** Roca de conchillas, de las playas de Kawas. */
    public static final DeferredBlock<Block> COQUINA = BLOCKS.registerSimpleBlock("coquina",
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.9F, 2.0F).sound(SoundType.CALCITE).requiresCorrectToolForDrops());
    public static final DeferredBlock<NestBlock> NEST = BLOCKS.registerBlock("nest", NestBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.8F).sound(SoundType.GRASS).noOcclusion().randomTicks());

    public static final DeferredBlock<TimeMachineBlock> TIME_MACHINE = BLOCKS.registerBlock("time_machine", TimeMachineBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 1200.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(state -> state.getValue(TimeMachineBlock.LIT) ? 9 : 0)
                    .pushReaction(PushReaction.BLOCK));
    // El interior de la máquina: no se rompe, porque detrás no hay nada.
    public static final DeferredBlock<Block> NACRE = BLOCKS.registerSimpleBlock("nacre", inner(MapColor.QUARTZ));
    public static final DeferredBlock<Block> NACRE_RIB = BLOCKS.registerSimpleBlock("nacre_rib", inner(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<Block> NACRE_FLOOR = BLOCKS.registerSimpleBlock("nacre_floor", inner(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> NACRE_LAMP = BLOCKS.registerSimpleBlock("nacre_lamp", inner(MapColor.COLOR_ORANGE).lightLevel(state -> 15));
    /** Siempre caliente: una incubadora encima ya funciona. */
    public static final DeferredBlock<Block> WARM_FLOOR = BLOCKS.registerSimpleBlock("warm_floor", inner(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<TransparentBlock> NACRE_GLASS = BLOCKS.registerBlock("nacre_glass", TransparentBlock::new,
            inner(MapColor.NONE).sound(SoundType.GLASS).noOcclusion().isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    public static final DeferredBlock<ShellDoorBlock> SHELL_DOOR = BLOCKS.registerBlock("shell_door", ShellDoorBlock::new,
            inner(MapColor.COLOR_PINK).noCollission().noOcclusion().lightLevel(state -> 10).sound(SoundType.AMETHYST));
    /** La concha por fuera, viva y hecha piedra. Las formas y las texturas salen de tools/amonite.py. */
    public static final DeferredBlock<Block> OLD_SHELL = BLOCKS.registerSimpleBlock("old_shell", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> WEATHERED_SHELL = BLOCKS.registerSimpleBlock("weathered_shell", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> SHELL_SEAM = BLOCKS.registerSimpleBlock("shell_seam", shell(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> OLD_RIB = BLOCKS.registerSimpleBlock("old_rib", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> WORN_RIB = BLOCKS.registerSimpleBlock("worn_rib", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> MOSSY_OLD_SHELL = BLOCKS.registerSimpleBlock("mossy_old_shell", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> MOSSY_OLD_RIB = BLOCKS.registerSimpleBlock("mossy_old_rib", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> IRIDESCENT_SHELL = BLOCKS.registerSimpleBlock("iridescent_shell", shell(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> DULL_NACRE = BLOCKS.registerSimpleBlock("dull_nacre", shell(MapColor.QUARTZ));
    public static final DeferredBlock<Block> SHELL_HOLLOW = BLOCKS.registerSimpleBlock("shell_hollow", shell(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> COPPER_HOOP = BLOCKS.registerSimpleBlock("copper_hoop", shell(MapColor.COLOR_ORANGE).sound(SoundType.COPPER));
    public static final DeferredBlock<Block> GLOWING_SEAM_AMBER = BLOCKS.registerSimpleBlock("glowing_seam_amber", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> GLOWING_RIB_AMBER = BLOCKS.registerSimpleBlock("glowing_rib_amber", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> RIFT_GLOW_AMBER = BLOCKS.registerSimpleBlock("rift_glow_amber", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 13));
    public static final DeferredBlock<Block> GLOWING_SEAM_EMBER = BLOCKS.registerSimpleBlock("glowing_seam_ember", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> GLOWING_RIB_EMBER = BLOCKS.registerSimpleBlock("glowing_rib_ember", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> RIFT_GLOW_EMBER = BLOCKS.registerSimpleBlock("rift_glow_ember", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 13));
    public static final DeferredBlock<Block> GLOWING_SEAM_STORM = BLOCKS.registerSimpleBlock("glowing_seam_storm", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> GLOWING_RIB_STORM = BLOCKS.registerSimpleBlock("glowing_rib_storm", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 7));
    public static final DeferredBlock<Block> RIFT_GLOW_STORM = BLOCKS.registerSimpleBlock("rift_glow_storm", shell(MapColor.COLOR_ORANGE).lightLevel(state -> 13));
    public static final DeferredBlock<Block> FOSSIL_SHELL = BLOCKS.registerSimpleBlock("fossil_shell", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> DARK_FOSSIL_SHELL = BLOCKS.registerSimpleBlock("dark_fossil_shell", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> FOSSIL_SEAM = BLOCKS.registerSimpleBlock("fossil_seam", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> FOSSIL_RIB = BLOCKS.registerSimpleBlock("fossil_rib", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> MOSSY_FOSSIL_SHELL = BLOCKS.registerSimpleBlock("mossy_fossil_shell", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> MOSSY_FOSSIL_RIB = BLOCKS.registerSimpleBlock("mossy_fossil_rib", shell(MapColor.STONE).sound(SoundType.STONE).requiresCorrectToolForDrops());
    /** El lobby: escalón de la rampa, baranda, mandos del puente y las tres grietas. */
    public static final DeferredBlock<SlabBlock> NACRE_STEP = BLOCKS.registerBlock("nacre_step", SlabBlock::new, inner(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<IronBarsBlock> SHELL_RAIL = BLOCKS.registerBlock("shell_rail", properties -> new IronBarsBlock(properties) {
    }, inner(MapColor.COLOR_ORANGE).noOcclusion().sound(SoundType.COPPER));
    public static final DeferredBlock<EraDialBlock> ERA_DIAL = BLOCKS.registerBlock("era_dial", EraDialBlock::new, inner(MapColor.QUARTZ).noOcclusion().lightLevel(state -> 7).sound(SoundType.COPPER));
    public static final DeferredBlock<BridgeBlock> TRAVEL_LEVER = BLOCKS.registerBlock("travel_lever", properties -> new BridgeBlock(properties, true), inner(MapColor.COLOR_ORANGE).noOcclusion().sound(SoundType.COPPER));
    public static final DeferredBlock<BridgeBlock> CHART_TABLE = BLOCKS.registerBlock("chart_table", properties -> new BridgeBlock(properties, false), inner(MapColor.COLOR_ORANGE).noOcclusion().lightLevel(state -> 5).sound(SoundType.COPPER));
    public static final DeferredBlock<CellDockBlock> CELL_DOCK = BLOCKS.registerBlock("cell_dock", CellDockBlock::new, inner(MapColor.COLOR_ORANGE).noOcclusion().lightLevel(state -> 5).sound(SoundType.COPPER));
    // El taller.
    public static final DeferredBlock<Block> FOUNDRY_BRICK = BLOCKS.registerSimpleBlock("foundry_brick", inner(MapColor.TERRACOTTA_RED).sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<Block> FOUNDRY_BASALT = BLOCKS.registerSimpleBlock("foundry_basalt", inner(MapColor.COLOR_BLACK).sound(SoundType.BASALT));
    public static final DeferredBlock<Block> FOUNDRY_BAND = BLOCKS.registerSimpleBlock("foundry_band", inner(MapColor.COLOR_ORANGE).sound(SoundType.COPPER));
    public static final DeferredBlock<FoundryMouthBlock> FOUNDRY_MOUTH = BLOCKS.registerBlock("foundry_mouth", FoundryMouthBlock::new,
            inner(MapColor.COLOR_BLACK).sound(SoundType.DEEPSLATE_BRICKS).lightLevel(state -> state.getValue(FoundryMouthBlock.LIT) ? 15 : 0));
    // El laboratorio.
    public static final DeferredBlock<Block> LAB_SHELF = BLOCKS.registerSimpleBlock("lab_shelf", inner(MapColor.QUARTZ).sound(SoundType.GLASS).lightLevel(state -> 4));
    public static final DeferredBlock<Block> AMBER_PANEL = BLOCKS.registerSimpleBlock("amber_panel", inner(MapColor.COLOR_ORANGE).sound(SoundType.GLASS).lightLevel(state -> 13));
    public static final DeferredBlock<TransparentBlock> AMBER_GLASS = BLOCKS.registerBlock("amber_glass", TransparentBlock::new, inner(MapColor.COLOR_ORANGE).sound(SoundType.GLASS).noOcclusion().lightLevel(state -> 10)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    public static final DeferredBlock<NoticeBlock> TITAN_HATCH = BLOCKS.registerBlock("titan_hatch", properties -> new NoticeBlock(properties, "message.finalera.hatch_sealed"),
            inner(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).lightLevel(state -> 5));
    public static final DeferredBlock<LabMachineBlock> LAB_COMPUTER = BLOCKS.registerBlock("lab_computer", LabMachineBlock::new, inner(MapColor.QUARTZ).noOcclusion().sound(SoundType.COPPER).lightLevel(state -> 8));
    public static final DeferredBlock<LabMachineBlock> EMBRYO_TUBE = BLOCKS.registerBlock("embryo_tube", LabMachineBlock::new, inner(MapColor.COLOR_ORANGE).noOcclusion().sound(SoundType.GLASS).lightLevel(state -> 11));
    public static final DeferredBlock<LabMachineBlock> CENTRIFUGE = BLOCKS.registerBlock("centrifuge", LabMachineBlock::new, inner(MapColor.METAL).noOcclusion().sound(SoundType.COPPER).lightLevel(state -> 5));
    // La galería.
    public static final DeferredBlock<ShowcaseBlock> SHOWCASE = BLOCKS.registerBlock("showcase", ShowcaseBlock::new, inner(MapColor.QUARTZ).noOcclusion().sound(SoundType.GLASS).lightLevel(state -> 9)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    public static final DeferredBlock<CollectionBoardBlock> COLLECTION_BOARD = BLOCKS.registerBlock("collection_board", CollectionBoardBlock::new, inner(MapColor.WOOD).noOcclusion().sound(SoundType.WOOD).lightLevel(state -> 7));
    public static final DeferredBlock<DepotMouthBlock> DEPOT_MOUTH = BLOCKS.registerBlock("depot_mouth", DepotMouthBlock::new, inner(MapColor.COLOR_PINK).lightLevel(state -> 10).sound(SoundType.AMETHYST));
    public static final DeferredBlock<NacreDrawerBlock> NACRE_DRAWER = BLOCKS.registerBlock("nacre_drawer", NacreDrawerBlock::new,
            inner(MapColor.QUARTZ).lightLevel(state -> state.getValue(NacreDrawerBlock.FILL) > 1 ? 3 + state.getValue(NacreDrawerBlock.FILL) : 0));
    public static final DeferredBlock<CabinChestBlock> CABIN_CHEST = BLOCKS.registerBlock("cabin_chest", CabinChestBlock::new, inner(MapColor.WOOD).noOcclusion().sound(SoundType.WOOD));
    public static final DeferredBlock<LogDeskBlock> LOG_DESK = BLOCKS.registerBlock("log_desk", LogDeskBlock::new, inner(MapColor.WOOD).noOcclusion().lightLevel(state -> 9).sound(SoundType.WOOD));
    public static final DeferredBlock<CoreRiftBlock> CORE_RIFT = BLOCKS.registerBlock("core_rift", CoreRiftBlock::new,
            inner(MapColor.COLOR_ORANGE).noOcclusion().lightLevel(state -> state.getValue(CoreRiftBlock.LIT) ? 13 : 0).sound(SoundType.COPPER));
    public static final DeferredBlock<RiftTearBlock> RIFT_TEAR = BLOCKS.registerBlock("rift_tear", RiftTearBlock::new,
            inner(MapColor.COLOR_ORANGE).noCollission().noOcclusion().lightLevel(state -> 11).sound(SoundType.AMETHYST));
    public static final DeferredBlock<RoomConsoleBlock> ROOM_CONSOLE = BLOCKS.registerBlock("room_console", RoomConsoleBlock::new, inner(MapColor.COLOR_ORANGE).lightLevel(state -> 6).sound(SoundType.COPPER));

    public static final DeferredBlock<EraFurnaceBlock> PEAT_FURNACE = BLOCKS.registerBlock("peat_furnace", properties -> new EraFurnaceBlock(properties, false),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5F).sound(SoundType.STONE).lightLevel(state -> state.getValue(EraFurnaceBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<EraFurnaceBlock> VOLCANIC_FURNACE = BLOCKS.registerBlock("volcanic_furnace", properties -> new EraFurnaceBlock(properties, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(3.5F, 1200.0F).sound(SoundType.TUFF).lightLevel(state -> state.getValue(EraFurnaceBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<HotStoneOvenBlock> HOT_STONE_OVEN = BLOCKS.registerBlock("hot_stone_oven", HotStoneOvenBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5F, 1200.0F).sound(SoundType.BASALT).lightLevel(state -> 13));
    public static final DeferredBlock<EraChestBlock> CHITIN_CHEST = BLOCKS.registerBlock("chitin_chest", properties -> new EraChestBlock(properties, 54, false), chest(MapColor.COLOR_BROWN, SoundType.WOOD));
    public static final DeferredBlock<EraChestBlock> BONE_CHEST = BLOCKS.registerBlock("bone_chest", properties -> new EraChestBlock(properties, 108, false), chest(MapColor.SAND, SoundType.BONE_BLOCK));
    public static final DeferredBlock<EraChestBlock> SEQUOIA_CHEST = BLOCKS.registerBlock("sequoia_chest", properties -> new EraChestBlock(properties, 108, true), chest(MapColor.TERRACOTTA_ORANGE, SoundType.WOOD));
    /** La muda de una Arthropleura: el caparazón que dejó al crecer. */
    public static final DeferredBlock<io.github.yol17.finalera.block.DeadBoughsBlock> DEAD_BOUGHS = BLOCKS.registerBlock("dead_boughs", io.github.yol17.finalera.block.DeadBoughsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.MANGROVE_ROOTS).noOcclusion().ignitedByLava().isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    public static final DeferredBlock<io.github.yol17.finalera.block.CrushedReedsBlock> CRUSHED_REEDS = BLOCKS.registerBlock("crushed_reeds", io.github.yol17.finalera.block.CrushedReedsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().strength(0.3F).sound(SoundType.BAMBOO).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PrehistoricPlantBlock> EXUVIA = BLOCKS.registerBlock("exuvia", PrehistoricPlantBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).noCollission().instabreak().sound(SoundType.NETHER_WART).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<RiftCellBlock> RIFT_CELL = BLOCKS.registerBlock("rift_cell", RiftCellBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.8F, 1200.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(state -> state.getValue(RiftCellBlock.FILL) * 3));
    /** Una de las diez luces que rodean el núcleo. */
    public static final DeferredBlock<ChargeLightBlock> CHARGE_LIGHT = BLOCKS.registerBlock("charge_light", ChargeLightBlock::new, inner(MapColor.COLOR_ORANGE).lightLevel(state -> state.getValue(ChargeLightBlock.LIT) ? 10 : 0));
    public static final DeferredBlock<RiftBlock> RIFT = BLOCKS.registerBlock("rift", RiftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).noCollission().noLootTable()
                    .lightLevel(state -> 12).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK));

    /** El barro de la laguna del Pholiderpeton, y el que se suma cuando crece. */
    public static final DeferredBlock<SwampMudBlock> SWAMP_MUD = BLOCKS.registerBlock("swamp_mud", SwampMudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(100.0F).noCollission().replaceable().liquid().noLootTable().sound(SoundType.EMPTY).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<FloodMudBlock> FLOOD_MUD = BLOCKS.registerBlock("flood_mud", FloodMudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(100.0F).noCollission().replaceable().liquid().noLootTable().sound(SoundType.EMPTY).pushReaction(PushReaction.DESTROY));
    /** Lo que deja prendido un titán, y la grieta que deja al morir. */
    public static final DeferredBlock<io.github.yol17.finalera.block.TarPuddleBlock> TAR_PUDDLE = BLOCKS.registerBlock("tar_puddle", io.github.yol17.finalera.block.TarPuddleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).noCollission().strength(0.4F).noLootTable().noOcclusion().sound(SoundType.SLIME_BLOCK).pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(io.github.yol17.finalera.block.TarPuddleBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<TitanFireBlock> TITAN_FIRE = BLOCKS.registerBlock("titan_fire", TitanFireBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).noCollission().replaceable().instabreak().noLootTable().lightLevel(state -> state.getValue(TitanFireBlock.TALL) ? 13 : 7)
                    .sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<TitanRiftBlock> TITAN_RIFT = BLOCKS.registerBlock("titan_rift", TitanRiftBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(-1.0F, 3600000.0F).noCollission().noLootTable()
                    .lightLevel(state -> 14).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK));

    // Lo propio de cada sala.
    public static final DeferredBlock<StationBlock> RIFT_FORGE = BLOCKS.registerBlock("rift_forge", properties -> new StationBlock(properties, Room.WORKSHOP),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).noOcclusion().lightLevel(state -> 12));
    public static final DeferredBlock<StationBlock> GENE_TABLE = BLOCKS.registerBlock("gene_table", properties -> new StationBlock(properties, Room.LABORATORY),
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.0F, 1200.0F).sound(SoundType.COPPER).noOcclusion().lightLevel(state -> 10));
    /** Fósiles y herramientas en las paredes de adentro. */
    public static final DeferredBlock<Block> FOSSIL_WALL = BLOCKS.registerSimpleBlock("fossil_wall", inner(MapColor.QUARTZ));
    public static final DeferredBlock<Block> TOOL_WALL = BLOCKS.registerSimpleBlock("tool_wall", inner(MapColor.QUARTZ));
    public static final DeferredBlock<DecorBlock> SPECIMEN_JAR = BLOCKS.registerBlock("specimen_jar", properties -> new DecorBlock(properties, Block.box(3, 0, 3, 13, 16, 13)), decor(SoundType.GLASS).lightLevel(state -> 7));
    public static final DeferredBlock<DecorBlock> PLANTER = BLOCKS.registerBlock("planter", properties -> new DecorBlock(properties, Block.box(3, 0, 3, 13, 9, 13)), decor(SoundType.COPPER));
    public static final DeferredBlock<DecorBlock> AMBER_LANTERN = BLOCKS.registerBlock("amber_lantern", properties -> new DecorBlock(properties, Block.box(4, 2, 4, 12, 16, 12)), decor(SoundType.LANTERN).lightLevel(state -> 15));
    public static final DeferredBlock<DecorBlock> STRAW = BLOCKS.registerBlock("straw", properties -> new DecorBlock(properties, Block.box(0, 0, 0, 16, 1, 16)), decor(SoundType.GRASS));
    public static final DeferredBlock<DecorBlock> COPPER_PIPE = BLOCKS.registerBlock("copper_pipe", properties -> new DecorBlock(properties, Block.box(4, 0, 4, 12, 16, 12)), decor(SoundType.COPPER));

    // Lo propio de cada cueva.
    /** La raíz de los árboles escama, colgando del techo. Se trepa. */
    public static final DeferredBlock<io.github.yol17.finalera.block.RootBlock> STIGMARIA_ROOT = BLOCKS.registerBlock("stigmaria_root", io.github.yol17.finalera.block.RootBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.4F).noCollission().noOcclusion().sound(SoundType.ROOTS).ignitedByLava().pushReaction(PushReaction.DESTROY));
    /** Una bocha partida por el agua, con el fósil a la vista. */
    public static final DeferredBlock<Block> FOSSIL_NODULE = BLOCKS.registerSimpleBlock("fossil_nodule",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(2.5F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<io.github.yol17.finalera.block.BubblingMudBlock> BUBBLING_MUD = BLOCKS.registerBlock("bubbling_mud", io.github.yol17.finalera.block.BubblingMudBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).strength(0.5F).sound(SoundType.MUD));
    public static final DeferredBlock<io.github.yol17.finalera.block.SwampGasBlock> SWAMP_GAS = BLOCKS.registerBlock("swamp_gas", io.github.yol17.finalera.block.SwampGasBlock::new,
            BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().noLootTable().strength(-1.0F, 0.0F).pushReaction(PushReaction.DESTROY)
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    /** Conchas de goniatites y nautiloideos en el fondo, con el nácar todavía. */
    public static final DeferredBlock<FormationBlock> NACRE_BED = BLOCKS.registerBlock("nacre_bed", properties -> new FormationBlock(properties, 14, 5, true),
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(0.6F).noOcclusion().sound(SoundType.CALCITE).pushReaction(PushReaction.DESTROY));

    // Las dos cuevas difíciles.
    public static final DeferredBlock<io.github.yol17.finalera.block.CrackedRockBlock> CRACKED_ROCK = BLOCKS.registerBlock("cracked_rock", io.github.yol17.finalera.block.CrackedRockBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.8F, 2.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<io.github.yol17.finalera.block.CoalEmbersBlock> COAL_EMBERS = BLOCKS.registerBlock("coal_embers", io.github.yol17.finalera.block.CoalEmbersBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).strength(1.0F).requiresCorrectToolForDrops().lightLevel(state -> 9).sound(SoundType.NETHERRACK));
    public static final DeferredBlock<io.github.yol17.finalera.block.CoalSmokeBlock> COAL_SMOKE = BLOCKS.registerBlock("coal_smoke", io.github.yol17.finalera.block.CoalSmokeBlock::new,
            BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().noLootTable().strength(-1.0F, 0.0F).pushReaction(PushReaction.DESTROY)
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false));
    public static final DeferredBlock<io.github.yol17.finalera.block.ScorchedGroundBlock> SCORCHED_GROUND = BLOCKS.registerBlock("scorched_ground", io.github.yol17.finalera.block.ScorchedGroundBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(SoundType.GRAVEL));
    /** Siderita que se tostó al lado del fuego: perdió el gas y le quedó el hierro. */
    public static final DeferredBlock<Block> ROASTED_SIDERITE_NODULE = BLOCKS.registerSimpleBlock("roasted_siderite_nodule",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(3.0F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));

    // El mar petrificado.
    public static final DeferredBlock<AncientFossilBlock> DUNKLEOSTEUS_FOSSIL = BLOCKS.registerBlock("dunkleosteus_fossil", properties -> new AncientFossilBlock(properties, 3, 2), ancientFossil());
    public static final DeferredBlock<AncientFossilBlock> BOTHRIOLEPIS_FOSSIL = BLOCKS.registerBlock("bothriolepis_fossil", properties -> new AncientFossilBlock(properties, 2, 1), ancientFossil());
    public static final DeferredBlock<AncientFossilBlock> HYNERPETON_FOSSIL = BLOCKS.registerBlock("hynerpeton_fossil", properties -> new AncientFossilBlock(properties, 3, 2), ancientFossil());
    public static final DeferredBlock<AncientFossilBlock> EURYPTERUS_FOSSIL = BLOCKS.registerBlock("eurypterus_fossil", properties -> new AncientFossilBlock(properties, 2, 2), ancientFossil());
    public static final DeferredBlock<AncientFossilBlock> AMERICASPIS_FOSSIL = BLOCKS.registerBlock("americaspis_fossil", properties -> new AncientFossilBlock(properties, 1, 1), ancientFossil());
    public static final DeferredBlock<Block> RED_MUDSTONE = BLOCKS.registerSimpleBlock("red_mudstone",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.0F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> PETRIFIED_SEABED = BLOCKS.registerSimpleBlock("petrified_seabed",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).strength(2.0F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));

    private static BlockBehaviour.Properties ancientFossil() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.0F, 1200.0F).pushReaction(PushReaction.BLOCK).sound(SoundType.DEEPSLATE);
    }

    // Lo común de todas las cuevas.
    public static final DeferredBlock<io.github.yol17.finalera.block.RubbleBlock> LOOSE_ROCKS = BLOCKS.registerBlock("loose_rocks", io.github.yol17.finalera.block.RubbleBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.3F).noCollission().noOcclusion().sound(SoundType.GRAVEL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<io.github.yol17.finalera.block.SeepBlock> SEEP = BLOCKS.registerBlock("seep", io.github.yol17.finalera.block.SeepBlock::new, stain(MapColor.WATER));
    public static final DeferredBlock<FormationBlock> RUST_STAIN = BLOCKS.registerBlock("rust_stain", properties -> new FormationBlock(properties, 16, 1, false), stain(MapColor.COLOR_ORANGE));
    /** Fondo de río, con las ondas que dejó la corriente. */
    public static final DeferredBlock<Block> RIPPLED_SANDSTONE = BLOCKS.registerSimpleBlock("rippled_sandstone", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.SANDSTONE));
    /** Las ondas que deja el agua playa en la arena. */
    public static final DeferredBlock<Block> RIPPLED_SAND = BLOCKS.registerSimpleBlock("rippled_sand", BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.SAND));
    /** Barro que se secó al sol y se rajó. */
    public static final DeferredBlock<Block> CRACKED_MUD = BLOCKS.registerSimpleBlock("cracked_mud", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.PACKED_MUD));
    /** Algas que trajo la marea. */
    public static final DeferredBlock<net.minecraft.world.level.block.CarpetBlock> SEAWEED_WRACK = BLOCKS.registerBlock("seaweed_wrack", net.minecraft.world.level.block.CarpetBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().replaceable().instabreak().sound(SoundType.WET_GRASS).pushReaction(PushReaction.DESTROY));
    /** Capas finas para los desniveles de un bloque. */
    public static final DeferredBlock<GroundLayerBlock> PEAT_LAYER = layer("peat_layer", MapColor.COLOR_BLACK, SoundType.MUD);
    public static final DeferredBlock<GroundLayerBlock> MUD_LAYER = layer("mud_layer", MapColor.TERRACOTTA_CYAN, SoundType.MUD);
    public static final DeferredBlock<GroundLayerBlock> DRY_MUD_LAYER = layer("dry_mud_layer", MapColor.DIRT, SoundType.PACKED_MUD);
    public static final DeferredBlock<GroundLayerBlock> LITTER_LAYER = layer("litter_layer", MapColor.PODZOL, SoundType.AZALEA_LEAVES);
    public static final DeferredBlock<GroundLayerBlock> SAND_LAYER = layer("sand_layer", MapColor.SAND, SoundType.SAND);
    public static final DeferredBlock<GroundLayerBlock> ASH_LAYER = layer("ash_layer", MapColor.COLOR_LIGHT_GRAY, SoundType.SAND);
    /** El suelo donde crecían los árboles del carbón, atravesado por sus raicillas. */
    public static final DeferredBlock<Block> ROOTED_CLAY = BLOCKS.registerSimpleBlock("rooted_clay", BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CLAY));
    public static final DeferredBlock<Block> FERN_SHALE = BLOCKS.registerSimpleBlock("fern_shale",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.2F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE));
    /** Un tronco relleno de arena que se volvió piedra. */
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> CAST_LOG = BLOCKS.registerBlock("cast_log", net.minecraft.world.level.block.RotatedPillarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.0F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.STONE));
    public static final DeferredBlock<Block> MILKY_QUARTZ = BLOCKS.registerSimpleBlock("milky_quartz",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.CALCITE));
    public static final DeferredBlock<io.github.yol17.finalera.block.TrackBlock> FOOTPRINTS = BLOCKS.registerBlock("footprints", io.github.yol17.finalera.block.TrackBlock::new, stain(MapColor.COLOR_BLACK));

    private static BlockBehaviour.Properties stain(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.2F).noCollission().noOcclusion().sound(SoundType.STONE).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties formation(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.4F).noOcclusion().sound(sound).pushReaction(PushReaction.DESTROY);
    }

    /** El fuego que avanza por la vegetación del mod. No tiene objeto: aparece al prender algo. */
    // Los eventos del mundo: ver el paquete event.
    public static final DeferredBlock<io.github.yol17.finalera.block.FloodWaterBlock> FLOOD_WATER = BLOCKS.registerBlock("flood_water", io.github.yol17.finalera.block.FloodWaterBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WATER).replaceable().noCollission().strength(100.0F).randomTicks().pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
    public static final DeferredBlock<io.github.yol17.finalera.block.FloodFindBlock> FLOOD_FIND = BLOCKS.registerBlock("flood_find", io.github.yol17.finalera.block.FloodFindBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_CYAN).noCollission().strength(0.3F).randomTicks().sound(SoundType.MUD).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<io.github.yol17.finalera.block.ResinScarBlock> RESIN_SCAR = BLOCKS.registerBlock("resin_scar", io.github.yol17.finalera.block.ResinScarBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.2F, 2.0F).sound(SoundType.NETHER_WOOD).lightLevel(state -> 6));
    public static final DeferredBlock<io.github.yol17.finalera.block.AmphibianEggsBlock> AMPHIBIAN_EGGS = BLOCKS.registerBlock("amphibian_eggs", io.github.yol17.finalera.block.AmphibianEggsBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WATER).noCollission().instabreak().noOcclusion().randomTicks().sound(SoundType.FROGSPAWN).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<WildfireBlock> WILDFIRE = BLOCKS.registerBlock("wildfire", WildfireBlock::new, BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FIRE));
    public static final DeferredBlock<SmolderingPeatBlock> SMOLDERING_PEAT = BLOCKS.registerBlock("smoldering_peat", SmolderingPeatBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.6F).sound(SoundType.MUD).lightLevel(state -> 5));
    /** La antorcha común, puesta en el Carbonífero: se consume. No tiene objeto propio. */
    public static final DeferredBlock<BurningTorchBlock> BURNING_TORCH = BLOCKS.registerBlock("burning_torch", BurningTorchBlock::new, torch().lightLevel(BurningTorchBlock::light));
    public static final DeferredBlock<BurningWallTorchBlock> BURNING_WALL_TORCH = BLOCKS.registerBlock("burning_wall_torch", BurningWallTorchBlock::new, torch().lightLevel(BurningTorchBlock::light));
    public static final DeferredBlock<BurntTorchBlock> BURNT_TORCH = BLOCKS.registerBlock("burnt_torch", BurntTorchBlock::new, torch());
    public static final DeferredBlock<BurntWallTorchBlock> BURNT_WALL_TORCH = BLOCKS.registerBlock("burnt_wall_torch", BurntWallTorchBlock::new, torch());

    private static BlockBehaviour.Properties torch() {
        return BlockBehaviour.Properties.of().noCollission().instabreak().sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY);
    }

    private static BlockBehaviour.Properties decor(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(sound).noOcclusion();
    }

    private static BlockBehaviour.Properties inner(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.CALCITE).pushReaction(PushReaction.BLOCK);
    }

    private static BlockBehaviour.Properties chest(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.5F).sound(sound);
    }

    private static BlockBehaviour.Properties shell(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5F, 6.0F).sound(SoundType.CALCITE);
    }

    private static BlockBehaviour.Properties wood(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties leaves() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                .ignitedByLava().pushReaction(PushReaction.DESTROY);
    }

    /** Cada mata queda un poco corrida del centro del bloque, como el pasto. */
    private static BlockBehaviour.Properties plant() {
        return fixedPlant().offsetType(BlockBehaviour.OffsetType.XZ);
    }

    private static BlockBehaviour.Properties fixedPlant() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                .ignitedByLava().pushReaction(PushReaction.DESTROY);
    }

    private ModBlocks() {
    }

    private static DeferredBlock<GroundLayerBlock> layer(String name, MapColor color, SoundType sound) {
        return BLOCKS.registerBlock(name, GroundLayerBlock::new, BlockBehaviour.Properties.of().mapColor(color).strength(0.2F).sound(sound).replaceable().pushReaction(PushReaction.DESTROY).isValidSpawn((state, level, pos, type) -> true));
    }
}
