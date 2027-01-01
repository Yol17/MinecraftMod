package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.item.GeneticItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.BushBlock;

/**
 * Las secciones del menú creativo.
 *
 * <p>Para ordenar algo nuevo alcanza con sumar su nombre a la lista de su sección; se muestra en ese orden. Lo que no está en ninguna lista se
 * acomoda solo si se puede (huevos, huesos, armaduras, herramientas, maderas, plantas) y si no, aparece en UNSORTED, que solo se ve cuando tiene algo.
 */
public enum CreativeSection {
    GEAR(() -> ModItems.CHITIN_PICKAXE,
            "chitin_spear", "black_chitin_spear", "chitin_pickaxe", "black_chitin_pickaxe", "volcanic_axe", "scale_shield",
            "chitin_helmet", "chitin_chestplate", "chitin_leggings", "chitin_boots", "black_chitin_helmet", "black_chitin_chestplate", "black_chitin_leggings", "black_chitin_boots",
            "volcanic_helmet", "volcanic_chestplate", "volcanic_leggings", "volcanic_boots", "fern_cape", "moss_mask", "diver_helmet", "mud_boots",
            "glider", "hook", "bolas", "tar_bomb", "bait", "bone_whistle", "gas_bottle", "tar_bucket", "field_notebook"),
    MATERIALS(() -> ModItems.CHITIN,
            "chitin", "black_chitin", "millipede_spine", "hard_scale", "nacre_shell", "arthropleura_plate", "pholiderpeton_hide", "meganeura_wing",
            "amber", "rift_amber", "resin", "tar", "siderite", "roasted_siderite", "steel_ingot", "rusted_iron", "pyrite", "anthracite", "gastrolith", "burnt_torch", "raw_meat", "cooked_meat"),
    FOSSILS(() -> ModItems.PERFECT_FOSSIL,
            "chisel", "plaster", "bone_fragment", "plastered_fossil", "perfect_fossil", "sediment", "fossil_nodule", "preparation_table", "footprints", "brachiopods",
            "dunkleosteus_fossil", "bothriolepis_fossil", "hynerpeton_fossil", "eurypterus_fossil", "americaspis_fossil"),
    CLONING(() -> ModItems.ANCIENT_DNA,
            "dna_dart", "blood_dart", "amphibian_eggs", "ancient_dna", "growth_serum", "dna_extractor", "gene_table", "incubator", "specimen_jar", "nest"),
    CREATURES(() -> ModItems.MEGANEURA_SPAWN_EGG),
    BASE(() -> ModItems.AMBER_LANTERN,
            "time_machine", "rift_cell", "rift_forge", "peat_furnace", "volcanic_furnace", "hot_stone_oven", "chitin_chest", "bone_chest", "sequoia_chest", "amber_lantern", "copper_pipe", "copper_hoop", "planter", "straw", "exuvia",
            "ammonite_shell", "ammonite_rib", "iridescent_shell", "dull_nacre", "shell_seam", "shell_hollow", "old_shell", "weathered_shell", "old_rib", "worn_rib", "mossy_old_shell", "mossy_old_rib",
            "fossil_shell", "dark_fossil_shell", "fossil_seam", "fossil_rib", "mossy_fossil_shell", "mossy_fossil_rib",
            "glowing_seam_amber", "glowing_rib_amber", "rift_glow_amber", "glowing_seam_ember", "glowing_rib_ember", "rift_glow_ember", "glowing_seam_storm", "glowing_rib_storm", "rift_glow_storm"),
    TREES(() -> ModItems.LEPIDODENDRON_LOG,
            "lepidodendron_log", "lepidodendron_wood", "lepidodendron_planks", "lepidodendron_leaves", "sigillaria_log", "sigillaria_wood", "sigillaria_planks", "sigillaria_leaves",
            "cordaites_log", "cordaites_wood", "cordaites_planks", "cordaites_leaves", "psaronius_trunk", "psaronius_crown", "walchia_log", "walchia_wood", "walchia_planks", "walchia_leaves",
            "dicroidium_log", "dicroidium_wood", "dicroidium_planks", "dicroidium_leaves", "araucaria_log", "resin_log", "araucaria_wood", "araucaria_planks", "araucaria_leaves",
            "cheirolepis_log", "cheirolepis_wood", "cheirolepis_planks", "cheirolepis_leaves", "podocarp_log", "podocarp_wood", "podocarp_planks", "podocarp_leaves",
            "sequoia_log", "sequoia_wood", "sequoia_planks", "sequoia_leaves", "ginkgo_log", "ginkgo_wood", "ginkgo_planks", "ginkgo_leaves", "nothofagus_log", "nothofagus_wood", "nothofagus_planks", "nothofagus_leaves",
            "palm_log", "palm_planks", "palm_leaves", "palm_crown", "hollow_log", "charred_log", "resin_scar", "cast_log", "petrified_log", "dead_boughs", "stigmaria_root"),
    PLANTS(() -> ModItems.TREE_FERN,
            "calamites", "tree_fern", "dry_fern", "mariopteris", "sphenophyllum", "clubmoss", "medullosa", "horsetail", "cycad", "bennettite", "clathropteris", "gunnera", "cattail", "crushed_reeds", "lotus", "azolla"),
    SEA(() -> ModItems.CRINOID,
            "crinoid", "phylloid_algae", "horn_coral", "bryozoan", "sea_urchin", "chaetetid", "syringopora", "glass_sponge", "seaweed_wrack", "nacre_bed", "petrified_seabed", "coquina", "fusulinid_limestone", "rippled_sand"),
    GROUND(() -> ModItems.PEAT,
            "peat", "peat_layer", "mud_layer", "dry_mud_layer", "cracked_mud", "bubbling_mud", "litter_layer", "sand_layer", "ash_layer", "ash", "rooted_clay", "scorched_ground",
            "black_shale", "fern_shale", "rippled_sandstone", "red_mudstone", "cracked_rock", "loose_rocks", "lungfish_burrow"),
    CAVES(() -> ModItems.VIVIANITE,
            "siderite_nodule", "roasted_siderite_nodule", "pyrite_ore", "pyrite_sun", "anthracite_ore", "iridescent_anthracite", "vivianite", "clinker", "coal_embers", "gypsum", "gypsum_flower", "sulfur", "sulfur_crust",
            "sal_ammoniac", "vein_quartz", "milky_quartz", "stalactite", "cave_column", "stone_curtain", "cave_pearls", "fulgurite", "seep", "rust_stain"),
    UNSORTED(() -> ModItems.BONE_FRAGMENT);

    private final Supplier<ItemLike> icon;
    private final List<String> names;

    CreativeSection(Supplier<ItemLike> icon, String... names) {
        this.icon = icon;
        this.names = List.of(names);
    }

    public ItemStack icon() {
        return new ItemStack(icon.get());
    }

    public Component title() {
        return Component.translatable("menu.finalera." + name().toLowerCase(java.util.Locale.ROOT));
    }

    /** El lugar dentro de la sección. Lo que se acomodó solo va al final, en el orden en que se registró. */
    public int place(Item item) {
        int place = names.indexOf(BuiltInRegistries.ITEM.getKey(item).getPath());
        return place < 0 ? names.size() : place;
    }

    public static CreativeSection of(Item item) {
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        for (CreativeSection section : values()) {
            if (section.names.contains(name)) {
                return section;
            }
        }
        if (item instanceof SpawnEggItem) {
            return CREATURES;
        }
        if (item instanceof GeneticItem) {
            return CLONING;
        }
        if (item instanceof FossilItem) {
            return FOSSILS;
        }
        if (item instanceof ArmorItem || item instanceof TieredItem) {
            return GEAR;
        }
        if (name.matches(".*_(log|wood|planks|leaves|trunk|crown)")) {
            return TREES;
        }
        if (item instanceof BlockItem block && block.getBlock() instanceof BushBlock) {
            return PLANTS;
        }
        if (name.endsWith("_ore")) {
            return CAVES;
        }
        return name.endsWith("_layer") || name.endsWith("_mud") ? GROUND : UNSORTED;
    }
}
