package io.github.yol17.finalera.client;

import io.github.yol17.finalera.client.screen.OvenScreen;
import io.github.yol17.finalera.client.screen.WideChestScreen;
import io.github.yol17.finalera.registry.ModMenus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.AmargasaurusMesh;
import io.github.yol17.finalera.client.model.AmargasaurusModel;
import io.github.yol17.finalera.client.model.AncientAnimalModel;
import io.github.yol17.finalera.client.model.BuitreraptorMesh;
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
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModEntities;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.yol17.finalera.registry.ModFluids;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = FinalEra.MOD_ID, dist = Dist.CLIENT)
public class FinalEraClient {
    public FinalEraClient(IEventBus modBus) {
        modBus.addListener(FinalEraClient::registerRenderers);
        modBus.addListener(FinalEraClient::registerLayers);
        modBus.addListener(FinalEraClient::registerFluids);
        modBus.addListener(FinalEraClient::registerScreens);
        TravelEffects.register(modBus, net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WIDE_CHEST.get(), WideChestScreen::new);
        event.register(ModMenus.OVEN.get(), OvenScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOLAS.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.3F, false));
        event.registerBlockEntityRenderer(ModBlockEntities.TIME_MACHINE.get(), context -> new TimeMachineRenderer());
        event.registerEntityRenderer(ModEntities.GASPARINISAURA.get(), context -> new DinosaurRenderer<>(context,
                new GasparinisauraModel<>(context.bakeLayer(GasparinisauraModel.LAYER)), Species.GASPARINISAURA, 0.35F));
        event.registerEntityRenderer(ModEntities.AMARGASAURUS.get(), context -> {
            DinosaurRenderer<Amargasaurus, AmargasaurusModel<Amargasaurus>> renderer = new DinosaurRenderer<>(context,
                    new AmargasaurusModel<>(context.bakeLayer(AmargasaurusModel.LAYER)), Species.AMARGASAURUS, 1.1F);
            renderer.addLayer(new AmargasaurusChestLayer(renderer, context.bakeLayer(AmargasaurusChestLayer.LAYER)));
            return renderer;
        });
        event.registerEntityRenderer(ModEntities.CARNOTAURUS.get(), context -> new GeoDinosaurRenderer<>(context, Species.CARNOTAURUS, 0.9F));
        event.registerEntityRenderer(ModEntities.PATAGOTITAN.get(), context -> new DinosaurRenderer<>(context,
                new AmargasaurusModel<>(context.bakeLayer(AncientAnimalModel.layer("patagotitan")), 10.0F), Species.PATAGOTITAN, 0.9F));
        event.registerEntityRenderer(ModEntities.BUITRERAPTOR.get(), context -> new DinosaurRenderer<>(context,
                new GasparinisauraModel<>(context.bakeLayer(AncientAnimalModel.layer("buitreraptor"))), Species.BUITRERAPTOR, 0.35F));
        event.registerEntityRenderer(ModEntities.PATAGOPELTA.get(), context -> new DinosaurRenderer<>(context,
                new PatagopeltaModel(context.bakeLayer(AncientAnimalModel.layer("patagopelta"))), Species.PATAGOPELTA, 0.6F));
        event.registerEntityRenderer(ModEntities.VINCELESTES.get(), context -> new AncientAnimalRenderer(context, "vincelestes", 0.6F));
        event.registerEntityRenderer(ModEntities.PATAGONIAEMYS.get(), context -> new AncientAnimalRenderer(context, "patagoniaemys", 1.2F));
        event.registerEntityRenderer(ModEntities.YAMINUECHELYS.get(), context -> new AncientAnimalRenderer(context, "yaminuechelys", 0.75F));
        event.registerEntityRenderer(ModEntities.MELANEDAPHODON.get(), context -> new WildlifeRenderer<>(context, "melanedaphodon", 1.0F, 0.45F, 90.0F));
        event.registerEntityRenderer(ModEntities.CARBONODRACO.get(), context -> new WildlifeRenderer<>(context, "carbonodraco", 0.6F, 0.2F, 90.0F));
        event.registerEntityRenderer(ModEntities.ANTHRACODROMEUS.get(), context -> new WildlifeRenderer<>(context, "anthracodromeus", 0.52F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.AMPHIBAMUS.get(), context -> new WildlifeRenderer<>(context, "amphibamus", 0.52F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.PHLEGETHONTIA.get(), context -> new WildlifeRenderer<>(context, "phlegethontia", 0.5F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.ARTHROPLEURA.get(), context -> new WildlifeRenderer<>(context, "arthropleura", 0.8F, 0.6F, 180.0F));
        event.registerEntityRenderer(ModEntities.MAZOTHAIROS.get(), context -> new WildlifeRenderer<>(context, "mazothairos", 0.44F, 0.2F, 180.0F));
        event.registerEntityRenderer(ModEntities.ARTHROLYCOSA.get(), context -> new WildlifeRenderer<>(context, "arthrolycosa", 0.44F, 0.2F, 180.0F));
        event.registerEntityRenderer(ModEntities.EOPHRYNUS.get(), context -> new WildlifeRenderer<>(context, "eophrynus", 0.38F, 0.15F, 180.0F));
        event.registerEntityRenderer(ModEntities.PHOLIDERPETON.get(), context -> new WildlifeRenderer<>(context, "pholiderpeton", 0.72F, 0.6F, 90.0F));
        event.registerEntityRenderer(ModEntities.STREPSODUS.get(), context -> new WildlifeRenderer<>(context, "strepsodus", 0.95F, 0.6F, 90.0F));
        event.registerEntityRenderer(ModEntities.HIBBERTOPTERUS.get(), context -> new WildlifeRenderer<>(context, "hibbertopterus", 0.8F, 0.7F, 180.0F));
        event.registerEntityRenderer(ModEntities.OPHIACODON.get(), context -> new WildlifeRenderer<>(context, "ophiacodon", 0.46F, 0.6F, 90.0F));
        event.registerEntityRenderer(ModEntities.LIMNOSCELIS.get(), context -> new WildlifeRenderer<>(context, "limnoscelis", 0.5F, 0.6F, 90.0F));
        event.registerEntityRenderer(ModEntities.DESMATODON.get(), context -> new WildlifeRenderer<>(context, "desmatodon", 0.62F, 0.7F, 90.0F));
        event.registerEntityRenderer(ModEntities.IANTHASAURUS.get(), context -> new WildlifeRenderer<>(context, "ianthasaurus", 0.42F, 0.25F, 90.0F));
        event.registerEntityRenderer(ModEntities.IANTHODON.get(), context -> new WildlifeRenderer<>(context, "ianthodon", 0.45F, 0.25F, 90.0F));
        event.registerEntityRenderer(ModEntities.PETROLACOSAURUS.get(), context -> new WildlifeRenderer<>(context, "petrolacosaurus", 0.4F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.MEGANEURA.get(), context -> new WildlifeRenderer<>(context, "meganeura", 0.46F, 0.3F, 180.0F));
        event.registerEntityRenderer(ModEntities.STENODICTYA.get(), context -> new WildlifeRenderer<>(context, "stenodictya", 0.44F, 0.25F, 180.0F));
        event.registerEntityRenderer(ModEntities.MEGARACHNE.get(), context -> new WildlifeRenderer<>(context, "megarachne", 0.5F, 0.3F, 180.0F));
        event.registerEntityRenderer(ModEntities.DRACOPRISTIS.get(), context -> new WildlifeRenderer<>(context, "dracopristis", 0.7F, 0.4F, 90.0F));
        event.registerEntityRenderer(ModEntities.INIOPTERYX.get(), context -> new WildlifeRenderer<>(context, "iniopteryx", 0.5F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.EDESTUS.get(), context -> new WildlifeRenderer<>(context, "edestus", 1.35F, 0.9F, 90.0F));
        event.registerEntityRenderer(ModEntities.LISTRACANTHUS.get(), context -> new WildlifeRenderer<>(context, "listracanthus", 0.75F, 0.3F, 90.0F));
        event.registerEntityRenderer(ModEntities.GONIATITE.get(), context -> new WildlifeRenderer<>(context, "goniatite", 0.42F, 0.2F, 90.0F));
        event.registerEntityRenderer(ModEntities.TRILOBITE.get(), context -> new WildlifeRenderer<>(context, "trilobite", 0.5F, 0.2F, 180.0F));
        event.registerEntityRenderer(ModEntities.ORTHOCONE.get(), context -> new WildlifeRenderer<>(context, "orthocone", 0.75F, 0.4F, 90.0F));
        event.registerEntityRenderer(ModEntities.STETHACANTHUS.get(), context -> new WildlifeRenderer<>(context, "stethacanthus", 0.95F, 0.5F, 90.0F));
        event.registerEntityRenderer(ModEntities.AMPHICENTRUM.get(), context -> new WildlifeRenderer<>(context, "amphicentrum", 0.45F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.ORTHACANTHUS.get(), context -> new WildlifeRenderer<>(context, "orthacanthus", 1.0F, 0.4F, 90.0F));
        event.registerEntityRenderer(ModEntities.TULLIMONSTRUM.get(), context -> new WildlifeRenderer<>(context, "tullimonstrum", 0.55F, 0.1F, 90.0F));
        event.registerEntityRenderer(ModEntities.BANDRINGA.get(), context -> new WildlifeRenderer<>(context, "bandringa", 0.65F, 0.15F, 90.0F));
    }

    /** Adentro de la brea no se ve nada. */
    private static void registerFluids(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "block/tar_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "block/tar_flow");
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.05F, 0.045F, 0.055F);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {
                RenderSystem.setShaderFogStart(0.0F);
                RenderSystem.setShaderFogEnd(1.6F);
            }
        }, ModFluids.TAR_TYPE.get());
    }

    private static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GasparinisauraModel.LAYER, GasparinisauraMesh::create);
        event.registerLayerDefinition(AmargasaurusModel.LAYER, AmargasaurusMesh::create);
        event.registerLayerDefinition(AmargasaurusChestLayer.LAYER, AmargasaurusModel::createChests);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagotitan"), PatagotitanMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("buitreraptor"), BuitreraptorMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagopelta"), PatagopeltaMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("vincelestes"), VincelestesMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("patagoniaemys"), PatagoniaemysMesh::create);
        event.registerLayerDefinition(AncientAnimalModel.layer("yaminuechelys"), YaminuechelysMesh::create);
    }
}
