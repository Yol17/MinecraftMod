package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FinalEra.MOD_ID);

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber");
    public static final DeferredItem<BlockItem> SEDIMENT = ITEMS.registerSimpleBlockItem(ModBlocks.SEDIMENT);

    /** Lo que queda de un hueso cuando se rompe el bloque en vez de limpiarlo. */
    public static final DeferredItem<Item> BONE_FRAGMENT = ITEMS.registerSimpleItem("bone_fragment");

    public static final DeferredItem<Item> GASPARINISAURA_SKULL = ITEMS.registerSimpleItem("gasparinisaura_skull");
    public static final DeferredItem<Item> GASPARINISAURA_SPINE = ITEMS.registerSimpleItem("gasparinisaura_spine");
    public static final DeferredItem<Item> GASPARINISAURA_RIBS = ITEMS.registerSimpleItem("gasparinisaura_ribs");
    public static final DeferredItem<Item> GASPARINISAURA_LEG = ITEMS.registerSimpleItem("gasparinisaura_leg");
    public static final DeferredItem<Item> GASPARINISAURA_TAIL = ITEMS.registerSimpleItem("gasparinisaura_tail");

    private ModItems() {
    }
}
