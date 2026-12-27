package io.github.yol17.finalera.registry;

import com.google.common.collect.ImmutableSet;
import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Bloques que el juego lleva anotados, para encontrarlos sin recorrer el mundo. */
public final class ModPois {
    public static final DeferredRegister<PoiType> TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, FinalEra.MOD_ID);

    public static final DeferredHolder<PoiType, PoiType> AMBER_LANTERN = TYPES.register("amber_lantern",
            () -> new PoiType(ImmutableSet.copyOf(ModBlocks.AMBER_LANTERN.get().getStateDefinition().getPossibleStates()), 0, 1));

    private ModPois() {
    }
}
