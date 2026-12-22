package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.item.FossilItem;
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
    public static final DeferredItem<Item> GASPARINISAURA_DNA = ITEMS.registerSimpleItem("gasparinisaura_dna");
    public static final DeferredItem<Item> GASPARINISAURA_EGG = ITEMS.registerSimpleItem("gasparinisaura_egg",
            new Item.Properties().stacksTo(16));
    /** Para creativo: aparece un ejemplar salvaje. */
    public static final DeferredItem<DeferredSpawnEggItem> GASPARINISAURA_SPAWN_EGG = ITEMS.registerItem("gasparinisaura_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.GASPARINISAURA, 0x687A3E, 0xD6C896, properties));

    /** Lo que queda de un hueso arruinado. */
    public static final DeferredItem<Item> BONE_FRAGMENT = ITEMS.registerSimpleItem("bone_fragment");
    /** Guarda adentro qué hueso es y su estado. */
    public static final DeferredItem<FossilItem> PLASTERED_FOSSIL = ITEMS.registerItem("plastered_fossil", FossilItem::new,
            new Item.Properties().stacksTo(16));

    public static final Map<FossilBone, DeferredItem<FossilItem>> GASPARINISAURA_BONES = new EnumMap<>(FossilBone.class);

    static {
        for (FossilBone bone : FossilBone.values()) {
            GASPARINISAURA_BONES.put(bone, ITEMS.registerItem("gasparinisaura_" + bone.getSerializedName(), FossilItem::new));
        }
    }

    public static ItemStack bone(FossilBone bone, BoneCondition condition) {
        if (condition == BoneCondition.BROKEN) {
            return new ItemStack(BONE_FRAGMENT.get());
        }
        ItemStack stack = new ItemStack(GASPARINISAURA_BONES.get(bone).get());
        // El estado intacto se sobreentiende, así los huesos sanos se apilan entre sí.
        if (condition != BoneCondition.INTACT) {
            stack.set(ModDataComponents.CONDITION.get(), condition);
        }
        return stack;
    }

    public static ItemStack plastered(FossilBone bone, BoneCondition condition) {
        ItemStack stack = new ItemStack(PLASTERED_FOSSIL.get());
        stack.set(ModDataComponents.BONE.get(), bone);
        if (condition != BoneCondition.INTACT) {
            stack.set(ModDataComponents.CONDITION.get(), condition);
        }
        return stack;
    }

    private ModItems() {
    }
}
