package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.AmargasaurusMesh;
import io.github.yol17.finalera.client.model.AmargasaurusModel;
import io.github.yol17.finalera.client.model.AncientAnimalModel;
import io.github.yol17.finalera.client.model.BuitreraptorMesh;
import io.github.yol17.finalera.client.model.CarnotaurusMesh;
import io.github.yol17.finalera.client.model.CarnotaurusModel;
import io.github.yol17.finalera.client.model.GasparinisauraMesh;
import io.github.yol17.finalera.client.model.GasparinisauraModel;
import io.github.yol17.finalera.client.model.PatagoniaemysMesh;
import io.github.yol17.finalera.client.model.PatagopeltaMesh;
import io.github.yol17.finalera.client.model.PatagopeltaModel;
import io.github.yol17.finalera.client.model.PatagotitanMesh;
import io.github.yol17.finalera.client.model.VincelestesMesh;
import io.github.yol17.finalera.client.model.YaminuechelysMesh;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = FinalEra.MOD_ID, dist = Dist.CLIENT)
public class FinalEraClient {
    public FinalEraClient(IEventBus modBus) {
        modBus.addListener(FinalEraClient::registerRenderers);
        modBus.addListener(FinalEraClient::registerLayers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.GASPARINISAURA.get(), context -> new DinosaurRenderer<>(context,
                new GasparinisauraModel<>(context.bakeLayer(GasparinisauraModel.LAYER)), Species.GASPARINISAURA, 0.35F));
        event.registerEntityRenderer(ModEntities.AMARGASAURUS.get(), context -> {
            DinosaurRenderer<Amargasaurus, AmargasaurusModel<Amargasaurus>> renderer = new DinosaurRenderer<>(context,
                    new AmargasaurusModel<>(context.bakeLayer(AmargasaurusModel.LAYER)), Species.AMARGASAURUS, 1.1F);
            renderer.addLayer(new AmargasaurusChestLayer(renderer, context.bakeLayer(AmargasaurusChestLayer.LAYER)));
            return renderer;
        });
        event.registerEntityRenderer(ModEntities.CARNOTAURUS.get(), context -> new DinosaurRenderer<>(context,
                new CarnotaurusModel(context.bakeLayer(CarnotaurusModel.LAYER)), Species.CARNOTAURUS, 0.9F));
        event.registerEntityRenderer(ModEntities.PATAGOTITAN.get(), context -> new DinosaurRenderer<>(context,
                new AmargasaurusModel<>(context.bakeLayer(AncientAnimalModel.layer("patagotitan")), 10.0F), Species.PATAGOTITAN, 0.9F));
        event.registerEntityRenderer(ModEntities.BUITRERAPTOR.get(), context -> new DinosaurRenderer<>(context,
                new GasparinisauraModel<>(context.bakeLayer(AncientAnimalModel.layer("buitreraptor"))), Species.BUITRERAPTOR, 0.35F));
        event.registerEntityRenderer(ModEntities.PATAGOPELTA.get(), context -> new DinosaurRenderer<>(context,
                new PatagopeltaModel(context.bakeLayer(AncientAnimalModel.layer("patagopelta"))), Species.PATAGOPELTA, 0.6F));
        event.registerEntityRenderer(ModEntities.VINCELESTES.get(), context -> new AncientAnimalRenderer(context, "vincelestes", 0.6F));
        event.registerEntityRenderer(ModEntities.PATAGONIAEMYS.get(), context -> new AncientAnimalRenderer(context, "patagoniaemys", 1.2F));
        event.registerEntityRenderer(ModEntities.YAMINUECHELYS.get(), context -> new AncientAnimalRenderer(context, "yaminuechelys", 0.75F));
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GasparinisauraModel.LAYER, GasparinisauraMesh::create);
        event.registerLayerDefinition(AmargasaurusModel.LAYER, AmargasaurusMesh::create);
        event.registerLayerDefinition(AmargasaurusChestLayer.LAYER, AmargasaurusModel::createChests);
        event.registerLayerDefinition(CarnotaurusModel.LAYER, CarnotaurusMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagotitan"), PatagotitanMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("buitreraptor"), BuitreraptorMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagopelta"), PatagopeltaMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("vincelestes"), VincelestesMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagoniaemys"), PatagoniaemysMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("yaminuechelys"), YaminuechelysMesh::create);
    }
}
