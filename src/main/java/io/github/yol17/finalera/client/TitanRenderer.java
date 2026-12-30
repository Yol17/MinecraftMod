package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.titan.TitanArthropleura;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** El Arthropleura titán: esconde las costras que perdió, y arma la rueda y la panza al aire mientras no tengan su propia animación. */
public class TitanRenderer extends GeoEntityRenderer<TitanArthropleura> {
    public TitanRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        shadowRadius = 2.2F;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    protected float getDeathMaxRotation(TitanArthropleura titan) {
        return 0.0F;
    }

    /** Rojo solo cuando el golpe entra: al morir, no. */
    @Override
    public int getPackedOverlay(TitanArthropleura titan, float u, float partialTick) {
        return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(titan.hurtTime > 0 && !titan.isDeadOrDying()));
    }

    private static class Model extends DefaultedEntityGeoModel<TitanArthropleura> {
        /** Grados que dobla cada tramo para cerrar el círculo. */
        private static final float LINK = 0.46F;
        /** Del centro de la rueda al lomo, en píxeles. */
        private static final float SPINE = 44.0F;
        /** Lo que levanta cada tramo de adelante; el último es la cabeza, que vuelve a mirar al frente. */
        private static final float[] LIFT = {0.2F, 0.34F, 0.34F, 0.22F, -0.14F, -0.5F};

        Model() {
            super(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "titan_arthropleura"));
        }

        @Override
        public void setCustomAnimations(TitanArthropleura titan, long instanceId, AnimationState<TitanArthropleura> state) {
            pose(titan, state.getPartialTick());
            // Lo mismo que en WildlifeRenderer: sin esto, lo que se suma acá se acumula cuadro a cuadro.
            getAnimationProcessor().getRegisteredBones().forEach(GeoBone::resetStateChanges);
        }

        private void pose(TitanArthropleura titan, float partial) {
            for (int i = 0; i < TitanArthropleura.CRUST_BONES.length; i++) {
                bone("costra_" + TitanArthropleura.CRUST_BONES[i]).setHidden((titan.crustMask() & 1 << i) == 0);
            }
            if (titan.isDeadOrDying()) {
                return;
            }
            float curl = ease(titan.curl(partial));
            float open = ease(titan.open(partial)) * (1.0F - curl);
            for (int i = 1; i <= 8; i++) {
                GeoBone link = bone("b" + i);
                link.setRotY(link.getRotY() - titan.motion().bend(i, partial) * Mth.DEG_TO_RAD * (1.0F - curl));
                link.setRotX(link.getRotX() + LINK * curl);
            }
            for (int i = 1; i <= 5; i++) {
                GeoBone link = bone("f" + i);
                link.setRotX(link.getRotX() - LINK * curl + LIFT[i - 1] * open);
            }
            GeoBone head = bone("head");
            head.setRotX(head.getRotX() - 0.7F * curl + LIFT[5] * open);
            for (int side = -1; side <= 1; side += 2) {
                GeoBone jaw = bone(side > 0 ? "r_jaw" : "l_jaw");
                jaw.setRotY(jaw.getRotY() + side * 0.5F * open);
            }
            // La rueda gira alrededor de su centro, que va siempre a la misma altura.
            GeoBone body = bone("body");
            float spin = -titan.turn(partial);
            body.setRotX(body.getRotX() + spin);
            body.setPosY(body.getPosY() + (TitanArthropleura.WHEEL * 16.0F + SPINE * Mth.cos(spin) - 28.0F) * curl);
            body.setPosZ(body.getPosZ() + (SPINE * Mth.sin(spin) + 20.0F) * curl);
        }

        private static float ease(float value) {
            return value * value * (3.0F - 2.0F * value);
        }

        private GeoBone bone(String name) {
            return getAnimationProcessor().getBone(name);
        }
    }
}
