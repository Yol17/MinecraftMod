package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.yol17.finalera.titan.Titan;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/** Suma luz arriba del titán, más o menos según lo que esté haciendo: así se ve de lejos dónde pegarle. */
class TitanGlowLayer<T extends Titan> extends GeoRenderLayer<T> {
    /** Cuánta luz, de 0 a 1. */
    interface Strength<T> {
        float at(T titan, float partialTick);
    }

    private final String suffix;
    private final Strength<Titan> strength;

    TitanGlowLayer(GeoRenderer<T> renderer, String suffix, Strength<Titan> strength) {
        super(renderer);
        this.suffix = suffix;
        this.strength = strength;
    }

    @Override
    public void render(PoseStack pose, T titan, BakedGeoModel model, RenderType renderType, MultiBufferSource buffers, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        int light = (int) (255.0F * strength.at(titan, partialTick));
        if (light <= 2 || titan.isInvisible()) {
            return;
        }
        ResourceLocation texture = getTextureResource(titan).withPath(path -> path.replace(".png", suffix + ".png"));
        RenderType glow = RenderType.eyes(texture);
        getRenderer().reRender(model, pose, buffers, titan, glow, buffers.getBuffer(glow), partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0xFF000000 | light << 16 | light << 8 | light);
    }
}
