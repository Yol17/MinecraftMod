package io.github.yol17.finalera;

import com.mojang.logging.LogUtils;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModCreativeTabs;
import io.github.yol17.finalera.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod(FinalEra.MOD_ID)
public class FinalEra {
    /** Queda grabado en cada mundo guardado: no cambiarlo. */
    public static final String MOD_ID = "finalera";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FinalEra(IEventBus modBus) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        modBus.addListener(ModBlocks::addBrushable);
        LOGGER.info("Final Era cargado");
    }
}
