package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FinalEra.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.finalera"))
                    .icon(() -> ModItems.AMBER.get().getDefaultInstance())
                    // El título lo escribe CreativeMenu: cambia con la sección elegida.
                    .hideTitle()
                    .backgroundTexture(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/creative_menu.png"))
                    .displayItems((parameters, output) -> sorted().forEach(output::accept))
                    .build());

    /** Todo lo del mod, ordenado por sección. Ver CreativeSection. */
    public static List<ItemStack> sorted() {
        List<ItemStack> all = new ArrayList<>();
        ModItems.ITEMS.getEntries().forEach(item -> {
            // El enyesado solo tiene sentido con un hueso adentro.
            all.add(item.get() == ModItems.PLASTERED_FOSSIL.get() ? ModItems.plastered(Species.GASPARINISAURA, FossilBone.SKULL, BoneCondition.INTACT) : new ItemStack(item.get()));
        });
        // Con ADN completo, para probar monturas y crías sin viajar al pasado.
        for (Species species : Species.values()) {
            all.add(ModItems.egg(species, 100));
        }
        all.sort(Comparator.<ItemStack, CreativeSection>comparing(stack -> CreativeSection.of(stack.getItem())).thenComparing(stack -> CreativeSection.of(stack.getItem()).place(stack.getItem())));
        return all;
    }

    private ModCreativeTabs() {
    }
}
