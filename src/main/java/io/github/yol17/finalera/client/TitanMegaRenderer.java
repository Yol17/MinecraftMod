package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.titan.TitanMeganeura;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** La Meganeura titán: se inclina al doblar, y tiembla y corcovea, mientras no tenga sus propias animaciones. */
public class TitanMegaRenderer extends GeoEntityRenderer<TitanMeganeura> {
    public TitanMegaRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 1.6F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(TitanMeganeura titan) {
        return 0.0F;
    }

    @Override
    public int getPackedOverlay(TitanMeganeura titan, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(titan.hurtTime > 0 && !titan.isDeadOrDying()));
    }

    private static class Model extends DefaultedEntityGeoModel<TitanMeganeura> {
        Model() {
            super(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "titan_meganeura"));
        }

        @Override
        public void setCustomAnimations(TitanMeganeura titan, long instanceId, AnimationState<TitanMeganeura> state) {
            pose(titan, state.getPartialTick());
            getAnimationProcessor().getRegisteredBones().forEach(GeoBone::resetStateChanges);
        }

        private void pose(TitanMeganeura titan, float partial) {
            if (titan.isDeadOrDying()) {
                return;
            }
            float time = titan.tickCount + partial;
            float shake = titan.shake();
            float buck = titan.bucking(partial);
            GeoBone body = getAnimationProcessor().getBone("body");
            body.setRotX(body.getRotX() + titan.pitch(partial) + buck * 0.35F);
            body.setRotZ(body.getRotZ() - titan.bank(partial) + Mth.sin(time * 3.1F) * 0.08F * shake + buck * 0.25F);
            for (int i = 1; i <= 8; i++) {
                GeoBone link = getAnimationProcessor().getBone("b" + i);
                link.setRotY(link.getRotY() - titan.motion().bend(i, partial) * Mth.DEG_TO_RAD * 0.5F);
                link.setRotX(link.getRotX() - titan.pitch(partial) * 0.05F - buck * 0.06F);
            }
        }
    }
}
