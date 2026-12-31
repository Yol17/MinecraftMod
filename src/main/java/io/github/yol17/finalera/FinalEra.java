package io.github.yol17.finalera;

import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.world.EraTerrain;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.network.CraftPayload;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.fire.FleeFireGoal;
import io.github.yol17.finalera.fire.Fuel;
import io.github.yol17.finalera.fire.Wildfires;
import io.github.yol17.finalera.light.TorchFire;
import io.github.yol17.finalera.registry.ModMenus;
import io.github.yol17.finalera.registry.ModPois;
import com.mojang.logging.LogUtils;
import io.github.yol17.finalera.fossil.BrushHandler;
import io.github.yol17.finalera.network.TravelPayload;
import io.github.yol17.finalera.notebook.Observer;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModCreativeTabs;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModFeatures;
import io.github.yol17.finalera.registry.ModFluids;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.world.EraWeather;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.rift.RiftTravel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(FinalEra.MOD_ID)
public class FinalEra {
    /** Queda grabado en cada mundo guardado: no cambiarlo. */
    public static final String MOD_ID = "finalera";
    public static final Logger LOGGER = LogUtils.getLogger();

    public FinalEra(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, TitanConfig.SPEC, "finalera-titanes-v2.toml");
        ModDataComponents.COMPONENTS.register(modBus);
        ModFluids.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModPois.TYPES.register(modBus);
        ModBlockEntities.TYPES.register(modBus);
        ModEntities.ENTITIES.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
        ModItems.ITEMS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModMenus.TYPES.register(modBus);
        ModArmor.MATERIALS.register(modBus);
        modBus.addListener(CraftPayload::register);
        modBus.addListener(io.github.yol17.finalera.network.ArenaMoodPayload::register);
        modBus.addListener(io.github.yol17.finalera.network.ReliefPayload::register);
        NeoForge.EVENT_BUS.addListener(SetArmorItem::onDamage);
        NeoForge.EVENT_BUS.addListener(Interior::onBreak);
        ModFeatures.FEATURES.register(modBus);
        ModSounds.SOUNDS.register(modBus);
        ModAttachments.TYPES.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        modBus.addListener(ModEntities::registerSpawns);
        modBus.addListener(TravelPayload::register);
        NeoForge.EVENT_BUS.addListener(Observer::onTick);
        NeoForge.EVENT_BUS.addListener(TorchFire::onPlace);
        modBus.addListener(Fuel::onSetup);
        NeoForge.EVENT_BUS.addListener(Wildfires::onFire);
        NeoForge.EVENT_BUS.addListener(FleeFireGoal::onJoin);
        NeoForge.EVENT_BUS.addListener(TorchFire::onTick);
        NeoForge.EVENT_BUS.addListener(BrushHandler::onUseTick);
        NeoForge.EVENT_BUS.addListener(RiftTravel::registerCommands);
        NeoForge.EVENT_BUS.addListener(RiftTravel::onSetSpawn);
        NeoForge.EVENT_BUS.addListener(RiftTravel::onRespawn);
        NeoForge.EVENT_BUS.addListener(Shell::onBreak);
        NeoForge.EVENT_BUS.addListener(Shell::onExplosion);
        NeoForge.EVENT_BUS.addListener(Interior::onServerTick);
        NeoForge.EVENT_BUS.addListener(Sources::onServerTick);
        NeoForge.EVENT_BUS.addListener(Interior::onSpawns);
        NeoForge.EVENT_BUS.addListener(Interior::onJoin);
        NeoForge.EVENT_BUS.addListener(EraWeather::onLoad);
        NeoForge.EVENT_BUS.addListener(EraTerrain::onLoad);
        NeoForge.EVENT_BUS.addListener(EraTerrain::onLevelTick);
        NeoForge.EVENT_BUS.addListener(EraWeather::onWake);
        NeoForge.EVENT_BUS.addListener(EraWeather::onJoin);
        LOGGER.info("Final Era cargado");
    }
}
