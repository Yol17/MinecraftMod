package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** El Pholiderpeton titán: pierde las costras y la cola sigue al cuerpo cuando dobla. */
public class TitanPholiRenderer extends GeoEntityRenderer<TitanPholiderpeton> {
    public TitanPholiRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 1.6F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        addRenderLayer(new TitanGlowLayer<>(this, "_glowmask", Titan::flash));
    }

    @Override
    protected float getDeathMaxRotation(TitanPholiderpeton titan) {
        return 0.0F;
    }

    @Override
    public int getPackedOverlay(TitanPholiderpeton titan, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(titan.hurtTime > 0 && !titan.isDeadOrDying()));
    }

    private static class Model extends DefaultedEntityGeoModel<TitanPholiderpeton> {
        Model() {
            super(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "titan_pholiderpeton"));
        }

        @Override
        public void setCustomAnimations(TitanPholiderpeton titan, long instanceId, AnimationState<TitanPholiderpeton> state) {
            pose(titan, state.getPartialTick());
            getAnimationProcessor().getRegisteredBones().forEach(GeoBone::resetStateChanges);
        }

        private void pose(TitanPholiderpeton titan, float partial) {
            for (int i = 0; i < TitanPholiderpeton.CRUST_BONES.length; i++) {
                bone("costra_" + TitanPholiderpeton.CRUST_BONES[i]).setHidden((titan.crustMask() & 1 << i) == 0);
            }
            if (titan.isDeadOrDying()) {
                return;
            }
            // En el remolino la medialuna ya la hace la animación.
            float roll = Math.max(titan.roll(partial), titan.whirl(partial));
            for (int i = 1; i <= 8; i++) {
                GeoBone link = bone("b" + i);
                link.setRotY(link.getRotY() - titan.motion().bend(i, partial) * Mth.DEG_TO_RAD * (1.0F - roll));
            }
        }

        private GeoBone bone(String name) {
            return getAnimationProcessor().getBone(name);
        }
    }
}
