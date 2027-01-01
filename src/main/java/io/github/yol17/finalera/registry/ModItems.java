package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.item.AncientDnaItem;
import io.github.yol17.finalera.item.PerfectFossilItem;
import net.minecraft.world.item.component.Tool;
import net.minecraft.core.component.DataComponents;
import io.github.yol17.finalera.item.DiverHelmetItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ArmorItem;
import io.github.yol17.finalera.item.BaitItem;
import io.github.yol17.finalera.item.BloodDartItem;
import io.github.yol17.finalera.item.BoneWhistleItem;
import io.github.yol17.finalera.item.FernCapeItem;
import io.github.yol17.finalera.item.MossMaskItem;
import io.github.yol17.finalera.item.TarBombItem;
import io.github.yol17.finalera.item.BolasItem;
import io.github.yol17.finalera.item.DnaDartItem;
import io.github.yol17.finalera.item.ScaleShieldItem;
import io.github.yol17.finalera.item.HookItem;
import io.github.yol17.finalera.item.VolcanicAxeItem;
import io.github.yol17.finalera.item.GliderItem;
import io.github.yol17.finalera.item.MudBootsItem;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.item.RiftCellItem;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.item.FieldNotebookItem;
import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.item.GeneticItem;
import io.github.yol17.finalera.item.GrowthSerumItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FinalEra.MOD_ID);

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber");
    /** Ámbar con una grieta atrapada: el corazón de la máquina del tiempo. */
    public static final DeferredItem<Item> RIFT_AMBER = ITEMS.registerSimpleItem("rift_amber", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> PLASTER = ITEMS.registerSimpleItem("plaster");
    public static final DeferredItem<BlockItem> SEDIMENT = ITEMS.registerSimpleBlockItem(ModBlocks.SEDIMENT);
    public static final DeferredItem<BlockItem> PREPARATION_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.PREPARATION_TABLE);

    public static final DeferredItem<BlockItem> DNA_EXTRACTOR = ITEMS.registerSimpleBlockItem(ModBlocks.DNA_EXTRACTOR);
    public static final DeferredItem<BlockItem> INCUBATOR = ITEMS.registerSimpleBlockItem(ModBlocks.INCUBATOR);
    public static final DeferredItem<FieldNotebookItem> FIELD_NOTEBOOK = ITEMS.registerItem("field_notebook", FieldNotebookItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> TIME_MACHINE = ITEMS.registerSimpleBlockItem(ModBlocks.TIME_MACHINE);
    public static final DeferredItem<GrowthSerumItem> GROWTH_SERUM = ITEMS.registerItem("growth_serum", GrowthSerumItem::new);

    public static final DeferredItem<BlockItem> ARAUCARIA_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_LOG);
    public static final DeferredItem<BlockItem> ARAUCARIA_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_PLANKS);
    public static final DeferredItem<BlockItem> ARAUCARIA_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_LEAVES);
    public static final DeferredItem<BlockItem> CYCAD = ITEMS.registerSimpleBlockItem(ModBlocks.CYCAD);
    public static final DeferredItem<BlockItem> HORSETAIL = ITEMS.registerSimpleBlockItem(ModBlocks.HORSETAIL);
    public static final DeferredItem<BlockItem> RESIN_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.RESIN_LOG);
    public static final DeferredItem<BlockItem> CHEIROLEPIS_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.CHEIROLEPIS_LOG);
    public static final DeferredItem<BlockItem> CHEIROLEPIS_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.CHEIROLEPIS_PLANKS);
    public static final DeferredItem<BlockItem> CHEIROLEPIS_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.CHEIROLEPIS_LEAVES);
    public static final DeferredItem<BlockItem> PALM_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.PALM_LOG);
    public static final DeferredItem<BlockItem> PALM_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.PALM_PLANKS);
    public static final DeferredItem<BlockItem> PALM_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.PALM_LEAVES);
    public static final DeferredItem<BlockItem> LEPIDODENDRON_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.LEPIDODENDRON_LOG);
    public static final DeferredItem<BlockItem> LEPIDODENDRON_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.LEPIDODENDRON_PLANKS);
    public static final DeferredItem<BlockItem> LEPIDODENDRON_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.LEPIDODENDRON_LEAVES);
    public static final DeferredItem<BlockItem> LEPIDODENDRON_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.LEPIDODENDRON_WOOD);
    public static final DeferredItem<BlockItem> CALAMITES = ITEMS.registerSimpleBlockItem(ModBlocks.CALAMITES);
    public static final DeferredItem<BlockItem> PEAT = ITEMS.registerSimpleBlockItem(ModBlocks.PEAT);
    public static final DeferredItem<BlockItem> AMMONITE_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.AMMONITE_SHELL);
    public static final DeferredItem<BlockItem> AMMONITE_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.AMMONITE_RIB);
    public static final DeferredItem<BlockItem> OLD_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.OLD_SHELL);
    public static final DeferredItem<BlockItem> WEATHERED_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.WEATHERED_SHELL);
    public static final DeferredItem<BlockItem> SHELL_SEAM = ITEMS.registerSimpleBlockItem(ModBlocks.SHELL_SEAM);
    public static final DeferredItem<BlockItem> OLD_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.OLD_RIB);
    public static final DeferredItem<BlockItem> WORN_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.WORN_RIB);
    public static final DeferredItem<BlockItem> MOSSY_OLD_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_OLD_SHELL);
    public static final DeferredItem<BlockItem> MOSSY_OLD_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_OLD_RIB);
    public static final DeferredItem<BlockItem> IRIDESCENT_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.IRIDESCENT_SHELL);
    public static final DeferredItem<BlockItem> DULL_NACRE = ITEMS.registerSimpleBlockItem(ModBlocks.DULL_NACRE);
    public static final DeferredItem<BlockItem> SHELL_HOLLOW = ITEMS.registerSimpleBlockItem(ModBlocks.SHELL_HOLLOW);
    public static final DeferredItem<BlockItem> COPPER_HOOP = ITEMS.registerSimpleBlockItem(ModBlocks.COPPER_HOOP);
    public static final DeferredItem<BlockItem> GLOWING_SEAM_AMBER = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_SEAM_AMBER);
    public static final DeferredItem<BlockItem> GLOWING_RIB_AMBER = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_RIB_AMBER);
    public static final DeferredItem<BlockItem> RIFT_GLOW_AMBER = ITEMS.registerSimpleBlockItem(ModBlocks.RIFT_GLOW_AMBER);
    public static final DeferredItem<BlockItem> GLOWING_SEAM_EMBER = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_SEAM_EMBER);
    public static final DeferredItem<BlockItem> GLOWING_RIB_EMBER = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_RIB_EMBER);
    public static final DeferredItem<BlockItem> RIFT_GLOW_EMBER = ITEMS.registerSimpleBlockItem(ModBlocks.RIFT_GLOW_EMBER);
    public static final DeferredItem<BlockItem> GLOWING_SEAM_STORM = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_SEAM_STORM);
    public static final DeferredItem<BlockItem> GLOWING_RIB_STORM = ITEMS.registerSimpleBlockItem(ModBlocks.GLOWING_RIB_STORM);
    public static final DeferredItem<BlockItem> RIFT_GLOW_STORM = ITEMS.registerSimpleBlockItem(ModBlocks.RIFT_GLOW_STORM);
    public static final DeferredItem<BlockItem> FOSSIL_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.FOSSIL_SHELL);
    public static final DeferredItem<BlockItem> DARK_FOSSIL_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.DARK_FOSSIL_SHELL);
    public static final DeferredItem<BlockItem> FOSSIL_SEAM = ITEMS.registerSimpleBlockItem(ModBlocks.FOSSIL_SEAM);
    public static final DeferredItem<BlockItem> FOSSIL_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.FOSSIL_RIB);
    public static final DeferredItem<BlockItem> MOSSY_FOSSIL_SHELL = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_FOSSIL_SHELL);
    public static final DeferredItem<BlockItem> MOSSY_FOSSIL_RIB = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_FOSSIL_RIB);
    public static final DeferredItem<BlockItem> PEAT_FURNACE = ITEMS.registerSimpleBlockItem(ModBlocks.PEAT_FURNACE);
    public static final DeferredItem<BlockItem> VOLCANIC_FURNACE = ITEMS.registerSimpleBlockItem(ModBlocks.VOLCANIC_FURNACE);
    public static final DeferredItem<BlockItem> HOT_STONE_OVEN = ITEMS.registerSimpleBlockItem(ModBlocks.HOT_STONE_OVEN);
    public static final DeferredItem<BlockItem> CHITIN_CHEST = ITEMS.registerSimpleBlockItem(ModBlocks.CHITIN_CHEST);
    public static final DeferredItem<BlockItem> BONE_CHEST = ITEMS.registerSimpleBlockItem(ModBlocks.BONE_CHEST);
    public static final DeferredItem<BlockItem> SEQUOIA_CHEST = ITEMS.registerSimpleBlockItem(ModBlocks.SEQUOIA_CHEST);
    public static final DeferredItem<BlockItem> EXUVIA = ITEMS.registerSimpleBlockItem(ModBlocks.EXUVIA);
    public static final DeferredItem<RiftCellItem> RIFT_CELL = ITEMS.registerItem("rift_cell", properties -> new RiftCellItem(ModBlocks.RIFT_CELL.get(), properties), new Item.Properties().stacksTo(1));
    public static final DeferredItem<BlockItem> RIFT_FORGE = ITEMS.registerSimpleBlockItem(ModBlocks.RIFT_FORGE);
    public static final DeferredItem<BlockItem> GENE_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.GENE_TABLE);
    public static final DeferredItem<BlockItem> SPECIMEN_JAR = ITEMS.registerSimpleBlockItem(ModBlocks.SPECIMEN_JAR);
    public static final DeferredItem<BlockItem> PLANTER = ITEMS.registerSimpleBlockItem(ModBlocks.PLANTER);
    public static final DeferredItem<BlockItem> AMBER_LANTERN = ITEMS.registerSimpleBlockItem(ModBlocks.AMBER_LANTERN);
    public static final DeferredItem<BlockItem> STRAW = ITEMS.registerSimpleBlockItem(ModBlocks.STRAW);
    public static final DeferredItem<BlockItem> COPPER_PIPE = ITEMS.registerSimpleBlockItem(ModBlocks.COPPER_PIPE);
    public static final DeferredItem<SetArmorItem> CHITIN_HELMET = ITEMS.registerItem("chitin_helmet", properties -> new SetArmorItem(ModArmor.CHITIN, ArmorItem.Type.HELMET, properties, "chitin"),
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(18)));
    public static final DeferredItem<SetArmorItem> CHITIN_CHESTPLATE = ITEMS.registerItem("chitin_chestplate", properties -> new SetArmorItem(ModArmor.CHITIN, ArmorItem.Type.CHESTPLATE, properties, "chitin"),
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(18)));
    public static final DeferredItem<SetArmorItem> CHITIN_LEGGINGS = ITEMS.registerItem("chitin_leggings", properties -> new SetArmorItem(ModArmor.CHITIN, ArmorItem.Type.LEGGINGS, properties, "chitin"),
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(18)));
    public static final DeferredItem<SetArmorItem> CHITIN_BOOTS = ITEMS.registerItem("chitin_boots", properties -> new SetArmorItem(ModArmor.CHITIN, ArmorItem.Type.BOOTS, properties, "chitin"),
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(18)));
    /** Un ala de la Meganeura titán: deja cuatro. */
    public static final DeferredItem<Item> MEGANEURA_WING = ITEMS.registerSimpleItem("meganeura_wing", new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<GliderItem> GLIDER = ITEMS.registerItem("glider", GliderItem::new, new Item.Properties().durability(600).rarity(Rarity.RARE));
    /** El premio del Pholiderpeton titán: las de quitina, mejoradas con su cuero. */
    public static final DeferredItem<MudBootsItem> MUD_BOOTS = ITEMS.registerItem("mud_boots", MudBootsItem::new, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(30)).rarity(Rarity.RARE));
    public static final DeferredItem<SetArmorItem> VOLCANIC_HELMET = ITEMS.registerItem("volcanic_helmet", properties -> new SetArmorItem(ModArmor.VOLCANIC, ArmorItem.Type.HELMET, properties, "volcanic"),
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(30)));
    public static final DeferredItem<SetArmorItem> VOLCANIC_CHESTPLATE = ITEMS.registerItem("volcanic_chestplate", properties -> new SetArmorItem(ModArmor.VOLCANIC, ArmorItem.Type.CHESTPLATE, properties, "volcanic"),
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(30)));
    public static final DeferredItem<SetArmorItem> VOLCANIC_LEGGINGS = ITEMS.registerItem("volcanic_leggings", properties -> new SetArmorItem(ModArmor.VOLCANIC, ArmorItem.Type.LEGGINGS, properties, "volcanic"),
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(30)));
    public static final DeferredItem<SetArmorItem> VOLCANIC_BOOTS = ITEMS.registerItem("volcanic_boots", properties -> new SetArmorItem(ModArmor.VOLCANIC, ArmorItem.Type.BOOTS, properties, "volcanic"),
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(30)));
    public static final DeferredItem<SwordItem> CHITIN_SPEAR = ITEMS.registerItem("chitin_spear", properties -> new SwordItem(ModArmor.CHITIN_TIER, properties),
            new Item.Properties().attributes(SwordItem.createAttributes(ModArmor.CHITIN_TIER, 3, -2.6F).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "spear_reach"), 1.75, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    public static final DeferredItem<VolcanicAxeItem> VOLCANIC_AXE = ITEMS.registerItem("volcanic_axe", properties -> new VolcanicAxeItem(ModArmor.OBSIDIAN_TIER, properties),
            new Item.Properties().attributes(AxeItem.createAttributes(ModArmor.OBSIDIAN_TIER, 5.0F, -3.0F)).fireResistant());
    public static final DeferredItem<HookItem> HOOK = ITEMS.registerItem("hook", HookItem::new, new Item.Properties().durability(400));
    public static final DeferredItem<BolasItem> BOLAS = ITEMS.registerItem("bolas", BolasItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<SwordItem> BLACK_CHITIN_SPEAR = ITEMS.registerItem("black_chitin_spear", properties -> new SwordItem(ModArmor.BLACK_CHITIN_TIER, properties),
            new Item.Properties().attributes(SwordItem.createAttributes(ModArmor.BLACK_CHITIN_TIER, 3, -2.5F).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "spear_reach"), 1.75, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    /** Los únicos que sacan la antracita. */
    public static final DeferredItem<net.minecraft.world.item.PickaxeItem> CHITIN_PICKAXE = ITEMS.registerItem("chitin_pickaxe", properties -> new net.minecraft.world.item.PickaxeItem(ModArmor.CHITIN_TIER, properties),
            new Item.Properties().attributes(net.minecraft.world.item.PickaxeItem.createAttributes(ModArmor.CHITIN_TIER, 1.0F, -2.8F)));
    public static final DeferredItem<net.minecraft.world.item.PickaxeItem> BLACK_CHITIN_PICKAXE = ITEMS.registerItem("black_chitin_pickaxe", properties -> new net.minecraft.world.item.PickaxeItem(ModArmor.BLACK_CHITIN_TIER, properties),
            new Item.Properties().attributes(net.minecraft.world.item.PickaxeItem.createAttributes(ModArmor.BLACK_CHITIN_TIER, 1.0F, -2.8F)));
    public static final DeferredItem<Item> BLACK_CHITIN = ITEMS.registerSimpleItem("black_chitin");
    public static final DeferredItem<Item> STEEL_INGOT = ITEMS.registerSimpleItem("steel_ingot");
    public static final DeferredItem<io.github.yol17.finalera.item.RustedIronItem> RUSTED_IRON = ITEMS.registerItem("rusted_iron", io.github.yol17.finalera.item.RustedIronItem::new, new Item.Properties());
    public static final DeferredItem<Item> CHITIN = ITEMS.registerSimpleItem("chitin");
    /** El cuero del Pholiderpeton titán: grueso y resbaloso. El premio se hace con esto. */
    public static final DeferredItem<Item> PHOLIDERPETON_HIDE = ITEMS.registerSimpleItem("pholiderpeton_hide", new Item.Properties().rarity(Rarity.RARE).fireResistant());
    /** Una placa del Arthropleura titán: deja cuatro, una por pieza de la armadura de quitina negra. */
    public static final DeferredItem<Item> ARTHROPLEURA_PLATE = ITEMS.registerSimpleItem("arthropleura_plate", new Item.Properties().rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<SetArmorItem> BLACK_CHITIN_HELMET = ITEMS.registerItem("black_chitin_helmet", properties -> new SetArmorItem(ModArmor.BLACK_CHITIN, ArmorItem.Type.HELMET, properties, "black_chitin"),
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(28)).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<SetArmorItem> BLACK_CHITIN_CHESTPLATE = ITEMS.registerItem("black_chitin_chestplate", properties -> new SetArmorItem(ModArmor.BLACK_CHITIN, ArmorItem.Type.CHESTPLATE, properties, "black_chitin"),
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(28)).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<SetArmorItem> BLACK_CHITIN_LEGGINGS = ITEMS.registerItem("black_chitin_leggings", properties -> new SetArmorItem(ModArmor.BLACK_CHITIN, ArmorItem.Type.LEGGINGS, properties, "black_chitin"),
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(28)).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<SetArmorItem> BLACK_CHITIN_BOOTS = ITEMS.registerItem("black_chitin_boots", properties -> new SetArmorItem(ModArmor.BLACK_CHITIN, ArmorItem.Type.BOOTS, properties, "black_chitin"),
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(28)).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<ScaleShieldItem> SCALE_SHIELD = ITEMS.registerItem("scale_shield", ScaleShieldItem::new, new Item.Properties().durability(480));
    /** Tronco herido por un rayo, con resina a la vista. */
    public static final DeferredItem<BlockItem> RESIN_SCAR = ITEMS.registerSimpleBlockItem(ModBlocks.RESIN_SCAR);
    public static final DeferredItem<DnaDartItem> DNA_DART = ITEMS.registerItem("dna_dart", DnaDartItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BloodDartItem> BLOOD_DART = ITEMS.registerItem("blood_dart", BloodDartItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<FernCapeItem> FERN_CAPE = ITEMS.registerItem("fern_cape", properties -> new FernCapeItem(ModArmor.FERN, properties), new Item.Properties().durability(160));
    public static final DeferredItem<MossMaskItem> MOSS_MASK = ITEMS.registerItem("moss_mask", properties -> new MossMaskItem(ModArmor.MOSS, properties), new Item.Properties().durability(150));
    public static final DeferredItem<BaitItem> BAIT = ITEMS.registerItem("bait", BaitItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BoneWhistleItem> BONE_WHISTLE = ITEMS.registerItem("bone_whistle", BoneWhistleItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<TarBombItem> TAR_BOMB = ITEMS.registerItem("tar_bomb", TarBombItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> MILLIPEDE_SPINE = ITEMS.registerSimpleItem("millipede_spine");
    /** Escama en rombo del Megalichthys, dura como un hueso. */
    public static final DeferredItem<Item> HARD_SCALE = ITEMS.registerSimpleItem("hard_scale");
    public static final DeferredItem<Item> NACRE_SHELL = ITEMS.registerSimpleItem("nacre_shell");
    public static final DeferredItem<DiverHelmetItem> DIVER_HELMET = ITEMS.registerItem("diver_helmet", properties -> new DiverHelmetItem(ModArmor.NACRE, properties),
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(20)));
    public static final DeferredItem<BlockItem> DRY_FERN = ITEMS.registerSimpleBlockItem(ModBlocks.DRY_FERN);
    public static final DeferredItem<BlockItem> TREE_FERN = ITEMS.registerSimpleBlockItem(ModBlocks.TREE_FERN);
    public static final DeferredItem<BlockItem> CATTAIL = ITEMS.registerSimpleBlockItem(ModBlocks.CATTAIL);
    public static final DeferredItem<BlockItem> NEST = ITEMS.registerSimpleBlockItem(ModBlocks.NEST);
    public static final DeferredItem<BlockItem> NOTHOFAGUS_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.NOTHOFAGUS_LOG);
    public static final DeferredItem<BlockItem> NOTHOFAGUS_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.NOTHOFAGUS_PLANKS);
    public static final DeferredItem<BlockItem> NOTHOFAGUS_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.NOTHOFAGUS_LEAVES);
    public static final DeferredItem<BlockItem> GINKGO_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.GINKGO_LOG);
    public static final DeferredItem<BlockItem> GINKGO_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.GINKGO_PLANKS);
    public static final DeferredItem<BlockItem> GINKGO_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.GINKGO_LEAVES);
    public static final DeferredItem<BlockItem> GUNNERA = ITEMS.registerSimpleBlockItem(ModBlocks.GUNNERA);
    public static final DeferredItem<BlockItem> BENNETTITE = ITEMS.registerSimpleBlockItem(ModBlocks.BENNETTITE);
    public static final DeferredItem<BlockItem> CRINOID = ITEMS.registerSimpleBlockItem(ModBlocks.CRINOID);
    public static final DeferredItem<BlockItem> PHYLLOID_ALGAE = ITEMS.registerSimpleBlockItem(ModBlocks.PHYLLOID_ALGAE);
    public static final DeferredItem<BlockItem> HORN_CORAL = ITEMS.registerSimpleBlockItem(ModBlocks.HORN_CORAL);
    public static final DeferredItem<BlockItem> BRYOZOAN = ITEMS.registerSimpleBlockItem(ModBlocks.BRYOZOAN);
    public static final DeferredItem<BlockItem> SEA_URCHIN = ITEMS.registerSimpleBlockItem(ModBlocks.SEA_URCHIN);
    public static final DeferredItem<BlockItem> CHAETETID = ITEMS.registerSimpleBlockItem(ModBlocks.CHAETETID);
    public static final DeferredItem<BlockItem> SYRINGOPORA = ITEMS.registerSimpleBlockItem(ModBlocks.SYRINGOPORA);
    public static final DeferredItem<BlockItem> GLASS_SPONGE = ITEMS.registerSimpleBlockItem(ModBlocks.GLASS_SPONGE);
    public static final DeferredItem<BlockItem> BLACK_SHALE = ITEMS.registerSimpleBlockItem(ModBlocks.BLACK_SHALE);
    public static final DeferredItem<BlockItem> SIDERITE_NODULE = ITEMS.registerSimpleBlockItem(ModBlocks.SIDERITE_NODULE);
    public static final DeferredItem<BlockItem> PYRITE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.PYRITE_ORE);
    public static final DeferredItem<BlockItem> ANTHRACITE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.ANTHRACITE_ORE);
    public static final DeferredItem<BlockItem> IRIDESCENT_ANTHRACITE = ITEMS.registerSimpleBlockItem(ModBlocks.IRIDESCENT_ANTHRACITE);
    public static final DeferredItem<BlockItem> CLINKER = ITEMS.registerSimpleBlockItem(ModBlocks.CLINKER);
    public static final DeferredItem<BlockItem> VIVIANITE = ITEMS.registerSimpleBlockItem(ModBlocks.VIVIANITE);
    public static final DeferredItem<BlockItem> PYRITE_SUN = ITEMS.registerSimpleBlockItem(ModBlocks.PYRITE_SUN);
    public static final DeferredItem<BlockItem> CAVE_PEARLS = ITEMS.registerSimpleBlockItem(ModBlocks.CAVE_PEARLS);
    public static final DeferredItem<BlockItem> DEAD_BOUGHS = ITEMS.registerSimpleBlockItem(ModBlocks.DEAD_BOUGHS);
    public static final DeferredItem<BlockItem> RIPPLED_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.RIPPLED_SAND);
    public static final DeferredItem<BlockItem> CRACKED_MUD = ITEMS.registerSimpleBlockItem(ModBlocks.CRACKED_MUD);
    public static final DeferredItem<BlockItem> SEAWEED_WRACK = ITEMS.registerSimpleBlockItem(ModBlocks.SEAWEED_WRACK);
    public static final DeferredItem<BlockItem> PEAT_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.PEAT_LAYER);
    public static final DeferredItem<BlockItem> MUD_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.MUD_LAYER);
    public static final DeferredItem<BlockItem> DRY_MUD_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.DRY_MUD_LAYER);
    public static final DeferredItem<BlockItem> LITTER_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.LITTER_LAYER);
    public static final DeferredItem<BlockItem> SAND_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.SAND_LAYER);
    public static final DeferredItem<BlockItem> ASH_LAYER = ITEMS.registerSimpleBlockItem(ModBlocks.ASH_LAYER);
    public static final DeferredItem<BlockItem> CRUSHED_REEDS = ITEMS.registerSimpleBlockItem(ModBlocks.CRUSHED_REEDS);
    public static final DeferredItem<BlockItem> SULFUR_CRUST = ITEMS.registerSimpleBlockItem(ModBlocks.SULFUR_CRUST);
    public static final DeferredItem<BlockItem> SAL_AMMONIAC = ITEMS.registerSimpleBlockItem(ModBlocks.SAL_AMMONIAC);
    public static final DeferredItem<BlockItem> VEIN_QUARTZ = ITEMS.registerSimpleBlockItem(ModBlocks.VEIN_QUARTZ);
    public static final DeferredItem<BlockItem> GYPSUM_FLOWER = ITEMS.registerSimpleBlockItem(ModBlocks.GYPSUM_FLOWER);
    public static final DeferredItem<BlockItem> STALACTITE = ITEMS.registerSimpleBlockItem(ModBlocks.STALACTITE);
    public static final DeferredItem<BlockItem> CAVE_COLUMN = ITEMS.registerSimpleBlockItem(ModBlocks.CAVE_COLUMN);
    public static final DeferredItem<BlockItem> STONE_CURTAIN = ITEMS.registerSimpleBlockItem(ModBlocks.STONE_CURTAIN);
    public static final DeferredItem<Item> SIDERITE = ITEMS.registerSimpleItem("siderite");
    public static final DeferredItem<Item> PYRITE = ITEMS.registerSimpleItem("pyrite");
    public static final DeferredItem<Item> ANTHRACITE = ITEMS.registerSimpleItem("anthracite");
    public static final DeferredItem<PerfectFossilItem> PERFECT_FOSSIL = ITEMS.registerItem("perfect_fossil", PerfectFossilItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<AncientDnaItem> ANCIENT_DNA = ITEMS.registerItem("ancient_dna", AncientDnaItem::new, new Item.Properties().stacksTo(16));
    /** Con él las formaciones de las cuevas salen enteras. Se gasta de a un golpe. */
    public static final DeferredItem<BlockItem> LOOSE_ROCKS = ITEMS.registerSimpleBlockItem(ModBlocks.LOOSE_ROCKS);
    public static final DeferredItem<BlockItem> SEEP = ITEMS.registerSimpleBlockItem(ModBlocks.SEEP);
    public static final DeferredItem<BlockItem> RUST_STAIN = ITEMS.registerSimpleBlockItem(ModBlocks.RUST_STAIN);
    public static final DeferredItem<BlockItem> RIPPLED_SANDSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.RIPPLED_SANDSTONE);
    public static final DeferredItem<BlockItem> ROOTED_CLAY = ITEMS.registerSimpleBlockItem(ModBlocks.ROOTED_CLAY);
    public static final DeferredItem<BlockItem> FERN_SHALE = ITEMS.registerSimpleBlockItem(ModBlocks.FERN_SHALE);
    public static final DeferredItem<BlockItem> CAST_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.CAST_LOG);
    public static final DeferredItem<BlockItem> MILKY_QUARTZ = ITEMS.registerSimpleBlockItem(ModBlocks.MILKY_QUARTZ);
    public static final DeferredItem<BlockItem> FOOTPRINTS = ITEMS.registerSimpleBlockItem(ModBlocks.FOOTPRINTS);
    public static final DeferredItem<BlockItem> CRACKED_ROCK = ITEMS.registerSimpleBlockItem(ModBlocks.CRACKED_ROCK);
    public static final DeferredItem<BlockItem> COAL_EMBERS = ITEMS.registerSimpleBlockItem(ModBlocks.COAL_EMBERS);
    public static final DeferredItem<BlockItem> SCORCHED_GROUND = ITEMS.registerSimpleBlockItem(ModBlocks.SCORCHED_GROUND);
    public static final DeferredItem<BlockItem> ROASTED_SIDERITE_NODULE = ITEMS.registerSimpleBlockItem(ModBlocks.ROASTED_SIDERITE_NODULE);
    public static final DeferredItem<BlockItem> DUNKLEOSTEUS_FOSSIL = ITEMS.registerSimpleBlockItem(ModBlocks.DUNKLEOSTEUS_FOSSIL);
    public static final DeferredItem<BlockItem> BOTHRIOLEPIS_FOSSIL = ITEMS.registerSimpleBlockItem(ModBlocks.BOTHRIOLEPIS_FOSSIL);
    public static final DeferredItem<BlockItem> HYNERPETON_FOSSIL = ITEMS.registerSimpleBlockItem(ModBlocks.HYNERPETON_FOSSIL);
    public static final DeferredItem<BlockItem> EURYPTERUS_FOSSIL = ITEMS.registerSimpleBlockItem(ModBlocks.EURYPTERUS_FOSSIL);
    public static final DeferredItem<BlockItem> AMERICASPIS_FOSSIL = ITEMS.registerSimpleBlockItem(ModBlocks.AMERICASPIS_FOSSIL);
    public static final DeferredItem<BlockItem> RED_MUDSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.RED_MUDSTONE);
    public static final DeferredItem<BlockItem> PETRIFIED_SEABED = ITEMS.registerSimpleBlockItem(ModBlocks.PETRIFIED_SEABED);
    public static final DeferredItem<Item> ROASTED_SIDERITE = ITEMS.registerSimpleItem("roasted_siderite");
    public static final DeferredItem<BlockItem> STIGMARIA_ROOT = ITEMS.registerSimpleBlockItem(ModBlocks.STIGMARIA_ROOT);
    public static final DeferredItem<BlockItem> FOSSIL_NODULE = ITEMS.registerSimpleBlockItem(ModBlocks.FOSSIL_NODULE);
    public static final DeferredItem<BlockItem> BUBBLING_MUD = ITEMS.registerSimpleBlockItem(ModBlocks.BUBBLING_MUD);
    public static final DeferredItem<BlockItem> NACRE_BED = ITEMS.registerSimpleBlockItem(ModBlocks.NACRE_BED);
    public static final DeferredItem<io.github.yol17.finalera.item.GasBottleItem> GAS_BOTTLE = ITEMS.registerItem("gas_bottle", io.github.yol17.finalera.item.GasBottleItem::new,
            new Item.Properties().stacksTo(16).craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE));
    public static final DeferredItem<Item> CHISEL = ITEMS.registerSimpleItem("chisel", new Item.Properties().durability(160).component(DataComponents.TOOL,
            new Tool(java.util.List.of(Tool.Rule.minesAndDrops(ModTags.FORMATIONS, 8.0F)), 1.0F, 1)));
    public static final DeferredItem<BlockItem> SPHENOPHYLLUM = ITEMS.registerSimpleBlockItem(ModBlocks.SPHENOPHYLLUM);
    public static final DeferredItem<BlockItem> MARIOPTERIS = ITEMS.registerSimpleBlockItem(ModBlocks.MARIOPTERIS);
    public static final DeferredItem<BlockItem> FUSULINID_LIMESTONE = ITEMS.registerSimpleBlockItem(ModBlocks.FUSULINID_LIMESTONE);
    /** Se come, como cualquier marisco. */
    public static final DeferredItem<BlockItem> BRACHIOPODS = ITEMS.registerItem("brachiopods", properties -> new BlockItem(ModBlocks.BRACHIOPODS.get(), properties),
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<BlockItem> CLUBMOSS = ITEMS.registerSimpleBlockItem(ModBlocks.CLUBMOSS);
    public static final DeferredItem<BlockItem> ARAUCARIA_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_WOOD);
    public static final DeferredItem<BlockItem> CHEIROLEPIS_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.CHEIROLEPIS_WOOD);
    public static final DeferredItem<BlockItem> NOTHOFAGUS_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.NOTHOFAGUS_WOOD);
    public static final DeferredItem<BlockItem> GINKGO_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.GINKGO_WOOD);
    public static final DeferredItem<BlockItem> PALM_CROWN = ITEMS.registerSimpleBlockItem(ModBlocks.PALM_CROWN);
    public static final DeferredItem<BlockItem> PETRIFIED_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.PETRIFIED_LOG);
    public static final DeferredItem<BlockItem> COQUINA = ITEMS.registerSimpleBlockItem(ModBlocks.COQUINA);
    public static final DeferredItem<BlockItem> WALCHIA_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.WALCHIA_LOG);
    public static final DeferredItem<BlockItem> WALCHIA_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.WALCHIA_PLANKS);
    public static final DeferredItem<BlockItem> WALCHIA_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.WALCHIA_LEAVES);
    public static final DeferredItem<BlockItem> WALCHIA_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.WALCHIA_WOOD);
    public static final DeferredItem<BlockItem> DICROIDIUM_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.DICROIDIUM_LOG);
    public static final DeferredItem<BlockItem> DICROIDIUM_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.DICROIDIUM_PLANKS);
    public static final DeferredItem<BlockItem> DICROIDIUM_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.DICROIDIUM_LEAVES);
    public static final DeferredItem<BlockItem> DICROIDIUM_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.DICROIDIUM_WOOD);
    public static final DeferredItem<BlockItem> PODOCARP_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.PODOCARP_LOG);
    public static final DeferredItem<BlockItem> PODOCARP_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.PODOCARP_PLANKS);
    public static final DeferredItem<BlockItem> PODOCARP_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.PODOCARP_LEAVES);
    public static final DeferredItem<BlockItem> PODOCARP_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.PODOCARP_WOOD);
    public static final DeferredItem<BlockItem> SEQUOIA_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.SEQUOIA_LOG);
    public static final DeferredItem<BlockItem> SEQUOIA_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.SEQUOIA_PLANKS);
    public static final DeferredItem<BlockItem> SEQUOIA_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.SEQUOIA_LEAVES);
    public static final DeferredItem<BlockItem> SEQUOIA_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.SEQUOIA_WOOD);
    public static final DeferredItem<BlockItem> CHARRED_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.CHARRED_LOG);
    public static final DeferredItem<BlockItem> ASH = ITEMS.registerSimpleBlockItem(ModBlocks.ASH);
    public static final DeferredItem<BlockItem> GYPSUM = ITEMS.registerSimpleBlockItem(ModBlocks.GYPSUM);
    public static final DeferredItem<BlockItem> SULFUR = ITEMS.registerSimpleBlockItem(ModBlocks.SULFUR);
    public static final DeferredItem<BlockItem> GASTROLITH = ITEMS.registerSimpleBlockItem(ModBlocks.GASTROLITH);
    public static final DeferredItem<BlockItem> CLATHROPTERIS = ITEMS.registerSimpleBlockItem(ModBlocks.CLATHROPTERIS);
    /** El bloque es líquido: esto es un pedazo, que sale de un balde. */
    /** De los troncos de Cordaites y Walchia, los primeros árboles que la daban. */
    /** De la noche de los anfibios. Por ahora no tienen uso: son para la clonación. */
    public static final DeferredItem<Item> AMPHIBIAN_EGGS = ITEMS.registerSimpleItem("amphibian_eggs", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> RESIN = ITEMS.registerSimpleItem("resin");
    public static final DeferredItem<StandingAndWallBlockItem> BURNT_TORCH = ITEMS.registerItem("burnt_torch",
            properties -> new StandingAndWallBlockItem(ModBlocks.BURNT_TORCH.get(), ModBlocks.BURNT_WALL_TORCH.get(), properties, Direction.DOWN));
    public static final DeferredItem<Item> TAR = ITEMS.registerSimpleItem("tar");
    public static final DeferredItem<BucketItem> TAR_BUCKET = ITEMS.registerItem("tar_bucket", properties -> new BucketItem(ModFluids.TAR.get(), properties),
            new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1));
    public static final DeferredItem<BlockItem> SIGILLARIA_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.SIGILLARIA_LOG);
    public static final DeferredItem<BlockItem> SIGILLARIA_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.SIGILLARIA_PLANKS);
    public static final DeferredItem<BlockItem> SIGILLARIA_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.SIGILLARIA_LEAVES);
    public static final DeferredItem<BlockItem> SIGILLARIA_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.SIGILLARIA_WOOD);
    public static final DeferredItem<BlockItem> HOLLOW_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.HOLLOW_LOG);
    public static final DeferredItem<BlockItem> CORDAITES_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.CORDAITES_LOG);
    public static final DeferredItem<BlockItem> CORDAITES_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.CORDAITES_PLANKS);
    public static final DeferredItem<BlockItem> CORDAITES_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.CORDAITES_LEAVES);
    public static final DeferredItem<BlockItem> CORDAITES_WOOD = ITEMS.registerSimpleBlockItem(ModBlocks.CORDAITES_WOOD);
    public static final DeferredItem<BlockItem> PSARONIUS_TRUNK = ITEMS.registerSimpleBlockItem(ModBlocks.PSARONIUS_TRUNK);
    public static final DeferredItem<BlockItem> PSARONIUS_CROWN = ITEMS.registerSimpleBlockItem(ModBlocks.PSARONIUS_CROWN);
    public static final DeferredItem<BlockItem> MEDULLOSA = ITEMS.registerSimpleBlockItem(ModBlocks.MEDULLOSA);
    public static final DeferredItem<PlaceOnWaterBlockItem> LOTUS = ITEMS.registerItem("lotus",
            properties -> new PlaceOnWaterBlockItem(ModBlocks.LOTUS.get(), properties));
    public static final DeferredItem<PlaceOnWaterBlockItem> AZOLLA = ITEMS.registerItem("azolla",
            properties -> new PlaceOnWaterBlockItem(ModBlocks.AZOLLA.get(), properties));
    public static final DeferredItem<DeferredSpawnEggItem> VINCELESTES_SPAWN_EGG = ITEMS.registerItem("vincelestes_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.VINCELESTES, 0x6E5A44, 0xC9B08A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> PATAGONIAEMYS_SPAWN_EGG = ITEMS.registerItem("patagoniaemys_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.PATAGONIAEMYS, 0x6B5B3A, 0xA89A62, properties));
    public static final DeferredItem<DeferredSpawnEggItem> YAMINUECHELYS_SPAWN_EGG = ITEMS.registerItem("yaminuechelys_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.YAMINUECHELYS, 0x3F5A46, 0xB7B06A, properties));

    public static final DeferredItem<DeferredSpawnEggItem> MELANEDAPHODON_SPAWN_EGG = ITEMS.registerItem("melanedaphodon_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.MELANEDAPHODON, 0x6C5C3A, 0xC6AC76, properties));
    public static final DeferredItem<DeferredSpawnEggItem> CARBONODRACO_SPAWN_EGG = ITEMS.registerItem("carbonodraco_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.CARBONODRACO, 0x4A583C, 0xBE9234, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ANTHRACODROMEUS_SPAWN_EGG = ITEMS.registerItem("anthracodromeus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ANTHRACODROMEUS, 0x7A6C4E, 0x4C4230, properties));
    public static final DeferredItem<DeferredSpawnEggItem> AMPHIBAMUS_SPAWN_EGG = ITEMS.registerItem("amphibamus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.AMPHIBAMUS, 0x56703E, 0xE2D69E, properties));
    public static final DeferredItem<DeferredSpawnEggItem> PHLEGETHONTIA_SPAWN_EGG = ITEMS.registerItem("phlegethontia_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.PHLEGETHONTIA, 0x36323A, 0xD4AC4A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ARTHROPLEURA_SPAWN_EGG = ITEMS.registerItem("arthropleura_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ARTHROPLEURA, 0x743A22, 0xCE964A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> MAZOTHAIROS_SPAWN_EGG = ITEMS.registerItem("mazothairos_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.MAZOTHAIROS, 0x8E5828, 0xEED8A4, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ACANTHERPESTES_SPAWN_EGG = ITEMS.registerItem("acantherpestes_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ACANTHERPESTES, 0x5C2C28, 0xF0D696, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ELONICHTHYS_SPAWN_EGG = ITEMS.registerItem("elonichthys_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ELONICHTHYS, 0x969E80, 0xC48E52, properties));
    public static final DeferredItem<DeferredSpawnEggItem> RHABDODERMA_SPAWN_EGG = ITEMS.registerItem("rhabdoderma_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.RHABDODERMA, 0x46687A, 0xE8E0C4, properties));
    public static final DeferredItem<DeferredSpawnEggItem> MEGALICHTHYS_SPAWN_EGG = ITEMS.registerItem("megalichthys_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.MEGALICHTHYS, 0x3E483E, 0x7E8868, properties));
    public static final DeferredItem<DeferredSpawnEggItem> GNATHORHIZA_SPAWN_EGG = ITEMS.registerItem("gnathorhiza_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.GNATHORHIZA, 0x7C6242, 0xD4B460, properties));
    public static final DeferredItem<DeferredSpawnEggItem> EOSCORPIUS_SPAWN_EGG = ITEMS.registerItem("eoscorpius_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.EOSCORPIUS, 0x704224, 0xCE9448, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ARTHROLYCOSA_SPAWN_EGG = ITEMS.registerItem("arthrolycosa_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ARTHROLYCOSA, 0x5C4632, 0x967650, properties));
    public static final DeferredItem<DeferredSpawnEggItem> EOPHRYNUS_SPAWN_EGG = ITEMS.registerItem("eophrynus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.EOPHRYNUS, 0x464040, 0x967E64, properties));
    public static final DeferredItem<DeferredSpawnEggItem> PHOLIDERPETON_SPAWN_EGG = ITEMS.registerItem("pholiderpeton_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.PHOLIDERPETON, 0x3E462E, 0xDEA828, properties));
    public static final DeferredItem<DeferredSpawnEggItem> STREPSODUS_SPAWN_EGG = ITEMS.registerItem("strepsodus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.STREPSODUS, 0x604E34, 0xC43C22, properties));
    public static final DeferredItem<DeferredSpawnEggItem> HIBBERTOPTERUS_SPAWN_EGG = ITEMS.registerItem("hibbertopterus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.HIBBERTOPTERUS, 0x6C4A2C, 0x12100F, properties));
    public static final DeferredItem<DeferredSpawnEggItem> OPHIACODON_SPAWN_EGG = ITEMS.registerItem("ophiacodon_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.OPHIACODON, 0x80482C, 0xD2AC74, properties));
    public static final DeferredItem<DeferredSpawnEggItem> LIMNOSCELIS_SPAWN_EGG = ITEMS.registerItem("limnoscelis_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.LIMNOSCELIS, 0x4E545C, 0xBCB6A4, properties));
    public static final DeferredItem<DeferredSpawnEggItem> DESMATODON_SPAWN_EGG = ITEMS.registerItem("desmatodon_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.DESMATODON, 0x767046, 0xCCBE8E, properties));
    public static final DeferredItem<DeferredSpawnEggItem> IANTHASAURUS_SPAWN_EGG = ITEMS.registerItem("ianthasaurus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.IANTHASAURUS, 0x546858, 0xC65C30, properties));
    public static final DeferredItem<DeferredSpawnEggItem> IANTHODON_SPAWN_EGG = ITEMS.registerItem("ianthodon_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.IANTHODON, 0xA87C42, 0x5C3A24, properties));
    public static final DeferredItem<DeferredSpawnEggItem> PETROLACOSAURUS_SPAWN_EGG = ITEMS.registerItem("petrolacosaurus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.PETROLACOSAURUS, 0x948252, 0x46685C, properties));
    public static final DeferredItem<DeferredSpawnEggItem> MEGANEURA_SPAWN_EGG = ITEMS.registerItem("meganeura_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.MEGANEURA, 0x34604A, 0x5C2822, properties));
    public static final DeferredItem<DeferredSpawnEggItem> STENODICTYA_SPAWN_EGG = ITEMS.registerItem("stenodictya_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.STENODICTYA, 0x463A46, 0xAC7668, properties));
    public static final DeferredItem<DeferredSpawnEggItem> MEGARACHNE_SPAWN_EGG = ITEMS.registerItem("megarachne_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.MEGARACHNE, 0x7A583E, 0x946E4A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> DIPLOCAULUS_SPAWN_EGG = ITEMS.registerItem("diplocaulus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.DIPLOCAULUS, 0x70643E, 0xCEA84E, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ACTIOBATES_SPAWN_EGG = ITEMS.registerItem("actiobates_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ACTIOBATES, 0x926848, 0xD6763A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> DRACOPRISTIS_SPAWN_EGG = ITEMS.registerItem("dracopristis_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.DRACOPRISTIS, 0x4A5260, 0xE2D6B4, properties));
    public static final DeferredItem<DeferredSpawnEggItem> INIOPTERYX_SPAWN_EGG = ITEMS.registerItem("iniopteryx_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.INIOPTERYX, 0xB08C5C, 0xC47042, properties));
    public static final DeferredItem<DeferredSpawnEggItem> EDESTUS_SPAWN_EGG = ITEMS.registerItem("edestus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.EDESTUS, 0x465668, 0xF0ECDC, properties));
    public static final DeferredItem<DeferredSpawnEggItem> LISTRACANTHUS_SPAWN_EGG = ITEMS.registerItem("listracanthus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.LISTRACANTHUS, 0x604A56, 0xE4CEA4, properties));
    public static final DeferredItem<DeferredSpawnEggItem> GONIATITE_SPAWN_EGG = ITEMS.registerItem("goniatite_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.GONIATITE, 0xD6B280, 0x96583A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> TRILOBITE_SPAWN_EGG = ITEMS.registerItem("trilobite_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.TRILOBITE, 0x7E6852, 0xB0845C, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ORTHOCONE_SPAWN_EGG = ITEMS.registerItem("orthocone_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ORTHOCONE, 0xE2D0AC, 0x9C5C3E, properties));
    public static final DeferredItem<DeferredSpawnEggItem> STETHACANTHUS_SPAWN_EGG = ITEMS.registerItem("stethacanthus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.STETHACANTHUS, 0x5C6870, 0xDECEAC, properties));
    public static final DeferredItem<DeferredSpawnEggItem> AMPHICENTRUM_SPAWN_EGG = ITEMS.registerItem("amphicentrum_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.AMPHICENTRUM, 0xBAA054, 0x96603A, properties));
    public static final DeferredItem<DeferredSpawnEggItem> ORTHACANTHUS_SPAWN_EGG = ITEMS.registerItem("orthacanthus_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ORTHACANTHUS, 0x524E3A, 0xC4B892, properties));
    public static final DeferredItem<DeferredSpawnEggItem> TULLIMONSTRUM_SPAWN_EGG = ITEMS.registerItem("tullimonstrum_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.TULLIMONSTRUM, 0x7C565C, 0xDEBA96, properties));
    public static final DeferredItem<DeferredSpawnEggItem> BANDRINGA_SPAWN_EGG = ITEMS.registerItem("bandringa_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.BANDRINGA, 0x687674, 0xDCDCC8, properties));
    /** La carne de cualquier animal salvaje del pasado. */
    public static final DeferredItem<Item> RAW_MEAT = ITEMS.registerSimpleItem("raw_meat", new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_MEAT = ITEMS.registerSimpleItem("cooked_meat", new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build()));

    /** Lo que queda de un hueso arruinado. */
    public static final DeferredItem<FossilItem> BONE_FRAGMENT = ITEMS.registerItem("bone_fragment", FossilItem::new);
    /** Guarda adentro qué hueso es y su estado. */
    public static final DeferredItem<FossilItem> PLASTERED_FOSSIL = ITEMS.registerItem("plastered_fossil", FossilItem::new,
            new Item.Properties().stacksTo(16));

    private static final Map<Species, Map<FossilBone, DeferredItem<FossilItem>>> BONES = new EnumMap<>(Species.class);
    private static final Map<Species, DeferredItem<GeneticItem>> DNA = new EnumMap<>(Species.class);
    private static final Map<Species, DeferredItem<GeneticItem>> EGGS = new EnumMap<>(Species.class);

    static {
        for (Species species : Species.values()) {
            String id = species.getSerializedName();
            Map<FossilBone, DeferredItem<FossilItem>> bones = new EnumMap<>(FossilBone.class);
            for (FossilBone bone : FossilBone.values()) {
                bones.put(bone, ITEMS.registerItem(id + "_" + bone.getSerializedName(),
                        properties -> new FossilItem(species, bone, properties)));
            }
            BONES.put(species, bones);
            DNA.put(species, ITEMS.registerItem(id + "_dna", properties -> new GeneticItem(species, properties)));
            EGGS.put(species, ITEMS.registerItem(id + "_egg", properties -> new GeneticItem(species, properties),
                    new Item.Properties().stacksTo(16)));
            // Para creativo: aparece un ejemplar salvaje.
            ITEMS.registerItem(id + "_spawn_egg", properties ->
                    new DeferredSpawnEggItem(species::type, species.eggColor, species.spotColor, properties));
        }
    }

    public static Item boneItem(Species species, FossilBone bone) {
        return BONES.get(species).get(bone).get();
    }

    public static Item dna(Species species) {
        return DNA.get(species).get();
    }

    public static ItemStack egg(Species species, int genome) {
        ItemStack stack = new ItemStack(EGGS.get(species).get());
        if (genome > 0) {
            stack.set(ModDataComponents.GENOME.get(), genome);
        }
        return stack;
    }

    public static ItemStack bone(Species species, FossilBone bone, BoneCondition condition) {
        if (condition == BoneCondition.BROKEN) {
            ItemStack fragment = new ItemStack(BONE_FRAGMENT.get());
            fragment.set(ModDataComponents.SPECIES.get(), species);
            return fragment;
        }
        ItemStack stack = new ItemStack(boneItem(species, bone));
        // El estado intacto se sobreentiende, así los huesos sanos se apilan entre sí.
        if (condition != BoneCondition.INTACT) {
            stack.set(ModDataComponents.CONDITION.get(), condition);
        }
        return stack;
    }

    public static ItemStack plastered(Species species, FossilBone bone, BoneCondition condition) {
        ItemStack stack = new ItemStack(PLASTERED_FOSSIL.get());
        stack.set(ModDataComponents.SPECIES.get(), species);
        stack.set(ModDataComponents.BONE.get(), bone);
        if (condition != BoneCondition.INTACT) {
            stack.set(ModDataComponents.CONDITION.get(), condition);
        }
        return stack;
    }

    private ModItems() {
    }
}
