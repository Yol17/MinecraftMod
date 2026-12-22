package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.GasparinisauraMesh;
import io.github.yol17.finalera.client.model.GasparinisauraModel;
import io.github.yol17.finalera.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = FinalEra.MOD_ID, dist = Dist.CLIENT)
public class FinalEraClient {
    public FinalEraClient(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerEntityRenderer(ModEntities.GASPARINISAURA.get(), GasparinisauraRenderer::new));
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class,
                event -> event.registerLayerDefinition(GasparinisauraModel.LAYER, GasparinisauraMesh::create));
    }
}
