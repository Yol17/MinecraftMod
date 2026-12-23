package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, FinalEra.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.finalera"))
                    .icon(() -> ModItems.AMBER.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                            ModItems.ITEMS.getEntries().forEach(item -> {
                                // El enyesado solo tiene sentido con un hueso adentro.
                                if (item.get() == ModItems.PLASTERED_FOSSIL.get()) {
                                    output.accept(ModItems.plastered(Species.GASPARINISAURA, FossilBone.SKULL, BoneCondition.INTACT));
                                } else {
                                    output.accept(item.get());
                                }
                            });
                            // Con ADN completo, para probar monturas y crías sin viajar al pasado.
                            for (Species species : Species.values()) {
                                output.accept(ModItems.egg(species, 100));
                            }
                        })
                    .build());

    private ModCreativeTabs() {
    }
}
