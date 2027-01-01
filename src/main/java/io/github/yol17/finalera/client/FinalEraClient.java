package io.github.yol17.finalera.client;

import io.github.yol17.finalera.client.screen.OvenScreen;
import io.github.yol17.finalera.client.screen.WideChestScreen;
import io.github.yol17.finalera.registry.ModMenus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import io.github.yol17.finalera.FinalEra;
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
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@Mod(value = FinalEra.MOD_ID, dist = Dist.CLIENT)
public class FinalEraClient {
    public FinalEraClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        NeoForge.EVENT_BUS.addListener(HandLight::onTick);
        NeoForge.EVENT_BUS.addListener(io.github.yol17.finalera.item.Rust::onTooltip);
        NeoForge.EVENT_BUS.addListener(io.github.yol17.finalera.client.screen.ClientScreens::onInit);
        modBus.addListener(FinalEraClient::registerRenderers);
        modBus.addListener(FinalEraClient::registerFluids);
        modBus.addListener(FinalEraClient::registerScreens);
        modBus.addListener(FinalEraClient::registerPoses);
        StormCloud.register(NeoForge.EVENT_BUS);
        CellStorm.register(NeoForge.EVENT_BUS);
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) -> event.registerSpriteSet(io.github.yol17.finalera.registry.ModParticles.GNAT.get(), GnatParticle.Provider::new));
        TravelEffects.register(modBus, NeoForge.EVENT_BUS);
    }

    /** El escudo se levanta al usarlo. */
    private static void registerPoses(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(io.github.yol17.finalera.registry.ModItems.SCALE_SHIELD.get(),
                ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "blocking"), (stack, level, holder, seed) -> holder != null && holder.isUsingItem() && holder.getUseItem() == stack ? 1.0F : 0.0F));
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WIDE_CHEST.get(), WideChestScreen::new);
        event.register(ModMenus.OVEN.get(), OvenScreen::new);
        event.register(ModMenus.FOUNDRY.get(), io.github.yol17.finalera.client.screen.FoundryScreen::new);
        event.register(ModMenus.DEPOT.get(), io.github.yol17.finalera.client.screen.DepotScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOLAS.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.3F, false));
        event.registerEntityRenderer(ModEntities.TAR_BOMB.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.0F, false));
        event.registerEntityRenderer(ModEntities.DNA_DART.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 0.8F, false));
        event.registerBlockEntityRenderer(ModBlockEntities.CORE_RIFT.get(), context -> new CoreRiftRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.ERA_DIAL.get(), EraDialRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CELL_DOCK.get(), CellDockRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SHOWCASE.get(), ShowcaseRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.RIFT_TEAR.get(), context -> new RiftTearRenderer());
        event.registerBlockEntityRenderer(ModBlockEntities.TIME_MACHINE.get(), context -> new TimeMachineRenderer());
        event.registerEntityRenderer(ModEntities.GASPARINISAURA.get(), context -> new GeoDinosaurRenderer<>(context, Species.GASPARINISAURA, 1.0F));
        event.registerEntityRenderer(ModEntities.AMARGASAURUS.get(), context -> new GeoDinosaurRenderer<>(context, Species.AMARGASAURUS, 1.6F));
        event.registerEntityRenderer(ModEntities.CARNOTAURUS.get(), context -> new GeoDinosaurRenderer<>(context, Species.CARNOTAURUS, 1.6F));
        event.registerEntityRenderer(ModEntities.PATAGOTITAN.get(), context -> new GeoDinosaurRenderer<>(context, Species.PATAGOTITAN, 1.6F));
        event.registerEntityRenderer(ModEntities.BUITRERAPTOR.get(), context -> new GeoDinosaurRenderer<>(context, Species.BUITRERAPTOR, 0.9F));
        event.registerEntityRenderer(ModEntities.PATAGOPELTA.get(), context -> new GeoDinosaurRenderer<>(context, Species.PATAGOPELTA, 1.4F));
        event.registerEntityRenderer(ModEntities.VINCELESTES.get(), context -> new WildlifeRenderer<>(context, "vincelestes", 0.17F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.PATAGONIAEMYS.get(), context -> new WildlifeRenderer<>(context, "patagoniaemys", 0.4F, 0.4F, 180.0F));
        event.registerEntityRenderer(ModEntities.YAMINUECHELYS.get(), context -> new WildlifeRenderer<>(context, "yaminuechelys", 0.35F, 0.3F, 180.0F));
        event.registerEntityRenderer(ModEntities.MELANEDAPHODON.get(), context -> new WildlifeRenderer<>(context, "melanedaphodon", 0.5F, 0.45F, 90.0F));
        event.registerEntityRenderer(ModEntities.CARBONODRACO.get(), context -> new WildlifeRenderer<>(context, "carbonodraco", 0.22F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.ANTHRACODROMEUS.get(), context -> new WildlifeRenderer<>(context, "anthracodromeus", 0.16F, 0.08F, 90.0F));
        event.registerEntityRenderer(ModEntities.AMPHIBAMUS.get(), context -> new WildlifeRenderer<>(context, "amphibamus", 0.2F, 0.1F, 90.0F));
        event.registerEntityRenderer(ModEntities.PHLEGETHONTIA.get(), context -> new WildlifeRenderer<>(context, "phlegethontia", 0.25F, 0.1F, 90.0F));
        event.registerEntityRenderer(ModEntities.TITAN_ARTHROPLEURA.get(), TitanRenderer::new);
        event.registerEntityRenderer(ModEntities.TITAN_MEGANEURA.get(), TitanMegaRenderer::new);
        event.registerEntityRenderer(ModEntities.TITAN_PHOLIDERPETON.get(), TitanPholiRenderer::new);
        event.registerEntityRenderer(ModEntities.GAS_BOTTLE.get(), context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.0F, false));
        event.registerEntityRenderer(ModEntities.ARTHROPLEURA.get(), context -> new WildlifeRenderer<>(context, "arthropleura", 0.36F, 0.5F, 180.0F));
        event.registerEntityRenderer(ModEntities.MAZOTHAIROS.get(), context -> new WildlifeRenderer<>(context, "mazothairos", 0.3F, 0.2F, 180.0F));
        event.registerEntityRenderer(ModEntities.ACANTHERPESTES.get(), context -> new WildlifeRenderer<>(context, "acantherpestes", 0.16F, 0.2F, 180.0F));
        event.registerEntityRenderer(ModEntities.ARCHAEOTHYRIS.get(), context -> new GeoDinosaurRenderer<>(context, Species.ARCHAEOTHYRIS, 0.8F));
        event.registerEntityRenderer(ModEntities.ELONICHTHYS.get(), context -> new WildlifeRenderer<>(context, "elonichthys", 0.21F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.RHABDODERMA.get(), context -> new WildlifeRenderer<>(context, "rhabdoderma", 0.22F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.MEGALICHTHYS.get(), context -> new WildlifeRenderer<>(context, "megalichthys", 0.4F, 0.5F, 90.0F));
        event.registerEntityRenderer(ModEntities.STRANDED.get(), StrandedRenderer::new);
        event.registerEntityRenderer(ModEntities.FALLING_TREE.get(), FallingTreeRenderer::new);
        event.registerEntityRenderer(ModEntities.GNATHORHIZA.get(), context -> new WildlifeRenderer<>(context, "gnathorhiza", 0.25F, 0.15F, 90.0F));
        event.registerEntityRenderer(ModEntities.EOSCORPIUS.get(), context -> new WildlifeRenderer<>(context, "eoscorpius", 0.16F, 0.25F, 180.0F));
        event.registerEntityRenderer(ModEntities.ARTHROLYCOSA.get(), context -> new WildlifeRenderer<>(context, "arthrolycosa", 0.3F, 0.22F, 180.0F));
        event.registerEntityRenderer(ModEntities.EOPHRYNUS.get(), context -> new WildlifeRenderer<>(context, "eophrynus", 0.26F, 0.15F, 180.0F));
        event.registerEntityRenderer(ModEntities.PHOLIDERPETON.get(), context -> new WildlifeRenderer<>(context, "pholiderpeton", 0.5F, 0.5F, 90.0F));
        event.registerEntityRenderer(ModEntities.STREPSODUS.get(), context -> new WildlifeRenderer<>(context, "strepsodus", 0.5F, 0.5F, 90.0F));
        event.registerEntityRenderer(ModEntities.HIBBERTOPTERUS.get(), context -> new WildlifeRenderer<>(context, "hibbertopterus", 0.42F, 0.6F, 180.0F));
        event.registerEntityRenderer(ModEntities.OPHIACODON.get(), context -> new WildlifeRenderer<>(context, "ophiacodon", 0.58F, 0.75F, 90.0F));
        event.registerEntityRenderer(ModEntities.LIMNOSCELIS.get(), context -> new WildlifeRenderer<>(context, "limnoscelis", 0.48F, 0.6F, 90.0F));
        event.registerEntityRenderer(ModEntities.DESMATODON.get(), context -> new WildlifeRenderer<>(context, "desmatodon", 0.65F, 0.9F, 90.0F));
        event.registerEntityRenderer(ModEntities.IANTHASAURUS.get(), context -> new WildlifeRenderer<>(context, "ianthasaurus", 0.26F, 0.18F, 90.0F));
        event.registerEntityRenderer(ModEntities.IANTHODON.get(), context -> new WildlifeRenderer<>(context, "ianthodon", 0.3F, 0.2F, 90.0F));
        event.registerEntityRenderer(ModEntities.PETROLACOSAURUS.get(), context -> new WildlifeRenderer<>(context, "petrolacosaurus", 0.2F, 0.1F, 90.0F));
        event.registerEntityRenderer(ModEntities.MEGANEURA.get(), context -> new WildlifeRenderer<>(context, "meganeura", 0.3F, 0.3F, 180.0F));
        event.registerEntityRenderer(ModEntities.STENODICTYA.get(), context -> new WildlifeRenderer<>(context, "stenodictya", 0.22F, 0.15F, 180.0F));
        event.registerEntityRenderer(ModEntities.DIPLOCAULUS.get(), context -> new WildlifeRenderer<>(context, "diplocaulus", 0.25F, 0.25F, 90.0F));
        event.registerEntityRenderer(ModEntities.ACTIOBATES.get(), context -> new WildlifeRenderer<>(context, "actiobates", 0.17F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.MEGARACHNE.get(), context -> new WildlifeRenderer<>(context, "megarachne", 0.26F, 0.25F, 180.0F));
        event.registerEntityRenderer(ModEntities.DRACOPRISTIS.get(), context -> new WildlifeRenderer<>(context, "dracopristis", 0.45F, 0.35F, 90.0F));
        event.registerEntityRenderer(ModEntities.INIOPTERYX.get(), context -> new WildlifeRenderer<>(context, "iniopteryx", 0.22F, 0.12F, 90.0F));
        event.registerEntityRenderer(ModEntities.EDESTUS.get(), context -> new WildlifeRenderer<>(context, "edestus", 1.0F, 0.8F, 90.0F));
        event.registerEntityRenderer(ModEntities.LISTRACANTHUS.get(), context -> new WildlifeRenderer<>(context, "listracanthus", 0.45F, 0.25F, 90.0F));
        event.registerEntityRenderer(ModEntities.AMPHICENTRUM.get(), context -> new WildlifeRenderer<>(context, "amphicentrum", 0.2F, 0.08F, 90.0F));
        event.registerEntityRenderer(ModEntities.ORTHACANTHUS.get(), context -> new WildlifeRenderer<>(context, "orthacanthus", 0.5F, 0.35F, 90.0F));
        event.registerEntityRenderer(ModEntities.TULLIMONSTRUM.get(), context -> new WildlifeRenderer<>(context, "tullimonstrum", 0.2F, 0.08F, 90.0F));
        event.registerEntityRenderer(ModEntities.BANDRINGA.get(), context -> new WildlifeRenderer<>(context, "bandringa", 0.22F, 0.1F, 90.0F));
        event.registerEntityRenderer(ModEntities.GONIATITE.get(), context -> new WildlifeRenderer<>(context, "goniatite", 0.2F, 0.18F, 90.0F));
        event.registerEntityRenderer(ModEntities.TRILOBITE.get(), context -> new WildlifeRenderer<>(context, "trilobite", 0.2F, 0.18F, 180.0F));
        event.registerEntityRenderer(ModEntities.ORTHOCONE.get(), context -> new WildlifeRenderer<>(context, "orthocone", 0.4F, 0.4F, 90.0F));
        event.registerEntityRenderer(ModEntities.STETHACANTHUS.get(), context -> new WildlifeRenderer<>(context, "stethacanthus", 0.45F, 0.5F, 90.0F));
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
        // En el barro se ve apenas a un par de bloques.
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "block/swamp_mud_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "block/swamp_mud_still");
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.20F, 0.14F, 0.09F);
            }

            @Override
            public void modifyFogRender(Camera camera, FogRenderer.FogMode mode, float renderDistance, float partialTick, float nearDistance, float farDistance, FogShape shape) {
                RenderSystem.setShaderFogStart(0.0F);
                RenderSystem.setShaderFogEnd(5.0F);
            }
        }, ModFluids.MUD_TYPE.get());
    }
}
