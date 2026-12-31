package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.menu.DepotMenu;
import io.github.yol17.finalera.menu.FoundryMenu;
import io.github.yol17.finalera.menu.OvenMenu;
import io.github.yol17.finalera.menu.WideChestMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> TYPES = DeferredRegister.create(Registries.MENU, FinalEra.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<WideChestMenu>> WIDE_CHEST = TYPES.register("wide_chest",
            () -> new MenuType<>(WideChestMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<OvenMenu>> OVEN = TYPES.register("oven",
            () -> new MenuType<>(OvenMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<DepotMenu>> DEPOT = TYPES.register("depot",
            () -> new MenuType<>(DepotMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final DeferredHolder<MenuType<?>, MenuType<FoundryMenu>> FOUNDRY = TYPES.register("foundry",
            () -> new MenuType<>(FoundryMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private ModMenus() {
    }
}
