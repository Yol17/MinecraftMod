package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(FinalEra.MOD_ID);

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber");

    private ModItems() {
    }
}
