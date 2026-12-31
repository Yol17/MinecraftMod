package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.regex.Pattern;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;

/** Las pestañas del depósito. Cada cosa va en una sola. */
public enum DepotKind {
    ALL("all", Items.COMPASS),
    BLOCKS("blocks", Items.BRICKS),
    MINERALS("minerals", Items.RAW_COPPER),
    FOSSILS("fossils", ModBlocks.FOSSIL_NODULE),
    FOOD("food", Items.BREAD),
    /** Y lo que no entra en ninguna otra: palos, hilo, quitina. */
    GEAR("gear", Items.IRON_PICKAXE);

    private static final Pattern FOSSIL = Pattern.compile(".*(fossil|bone|dna|gastrolith|petrified|_egg|serum|amber|exuvia).*");
    private static final Pattern MINERAL = Pattern.compile(".*(siderite|pyrite|anthracite|vivianite|sulfur|gypsum|quartz|sal_ammoniac|cave_pearls|_ore|clinker|peat|steel_ingot|rusted_iron)");
    public final String id;
    private final ItemLike icon;

    DepotKind(String id, ItemLike icon) {
        this.id = id;
        this.icon = icon;
    }

    public ItemStack icon() {
        return new ItemStack(icon);
    }

    public static DepotKind of(ItemStack stack) {
        if (stack.has(DataComponents.FOOD)) {
            return FOOD;
        }
        if (stack.isDamageableItem() || stack.is(ItemTags.TRIMMABLE_ARMOR) || stack.is(ModItems.RIFT_CELL.get()) || stack.getItem() instanceof SpawnEggItem) {
            return GEAR;
        }
        ResourceLocation name = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean ours = name.getNamespace().equals(FinalEra.MOD_ID);
        String path = name.getPath();
        if (stack.is(Items.BONE) || stack.is(Items.BONE_MEAL) || ours && !path.endsWith("_lantern") && !path.endsWith("_chest") && !path.contains("shell") && !path.contains("_rib")
                && (FOSSIL.matcher(path).matches() || java.util.Arrays.stream(Species.values()).anyMatch(species -> path.startsWith(species.getSerializedName())))) {
            return FOSSILS;
        }
        if (stack.is(Tags.Items.ORES) || stack.is(Tags.Items.INGOTS) || stack.is(Tags.Items.RAW_MATERIALS) || stack.is(Tags.Items.GEMS) || stack.is(Tags.Items.NUGGETS)
                || stack.is(Tags.Items.DUSTS) || stack.is(ItemTags.COALS) || stack.is(Items.FLINT) || ours && MINERAL.matcher(path).matches()) {
            return MINERALS;
        }
        return stack.getItem() instanceof BlockItem ? BLOCKS : GEAR;
    }

    public boolean holds(ItemStack stack) {
        return this == ALL || of(stack) == this;
    }
}
