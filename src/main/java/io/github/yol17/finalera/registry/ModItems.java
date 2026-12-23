package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.item.FossilItem;
import io.github.yol17.finalera.item.GeneticItem;
import io.github.yol17.finalera.item.GrowthSerumItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FinalEra.MOD_ID);

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber");
    public static final DeferredItem<Item> PLASTER = ITEMS.registerSimpleItem("plaster");
    public static final DeferredItem<BlockItem> SEDIMENT = ITEMS.registerSimpleBlockItem(ModBlocks.SEDIMENT);
    public static final DeferredItem<BlockItem> PREPARATION_TABLE = ITEMS.registerSimpleBlockItem(ModBlocks.PREPARATION_TABLE);

    public static final DeferredItem<BlockItem> DNA_EXTRACTOR = ITEMS.registerSimpleBlockItem(ModBlocks.DNA_EXTRACTOR);
    public static final DeferredItem<BlockItem> INCUBATOR = ITEMS.registerSimpleBlockItem(ModBlocks.INCUBATOR);
    public static final DeferredItem<GrowthSerumItem> GROWTH_SERUM = ITEMS.registerItem("growth_serum", GrowthSerumItem::new);

    public static final DeferredItem<BlockItem> ARAUCARIA_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_LOG);
    public static final DeferredItem<BlockItem> ARAUCARIA_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_PLANKS);
    public static final DeferredItem<BlockItem> ARAUCARIA_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.ARAUCARIA_LEAVES);
    public static final DeferredItem<BlockItem> CYCAD = ITEMS.registerSimpleBlockItem(ModBlocks.CYCAD);
    public static final DeferredItem<BlockItem> HORSETAIL = ITEMS.registerSimpleBlockItem(ModBlocks.HORSETAIL);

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
