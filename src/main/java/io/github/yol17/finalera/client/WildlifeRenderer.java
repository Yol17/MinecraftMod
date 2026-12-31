package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.WaterFauna;
import io.github.yol17.finalera.entity.Wildlife;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Dibuja la fauna salvaje: a la animación le suma la mirada, el cuerpo que acompaña la curva y la trepada. */
public class WildlifeRenderer<T extends Mob & Wildlife> extends GeoEntityRenderer<T> {
    private final float size;
    private final float roll;

    /** roll: cuánto se da vuelta al morir; los bichos quedan patas arriba. */
    public WildlifeRenderer(EntityRendererProvider.Context context, String name, float size, float shadow, float roll) {
        super(context, new Model<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name)));
        this.size = size;
        this.roll = roll;
        shadowRadius = shadow;
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, T animatable, BakedGeoModel model, boolean isReRender,
            float partialTick, int packedLight, int packedOverlay) {
        super.scaleModelForRender(width * size, height * size, pose, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    protected float getShadowRadius(T animal) {
        return super.getShadowRadius(animal) * animal.getScale();
    }

    @Override
    protected float getDeathMaxRotation(T animatable) {
        return roll;
    }

    private static class Model<T extends Mob & Wildlife> extends DefaultedEntityGeoModel<T> {
        Model(ResourceLocation id) {
            super(id);
        }

        @Override
        public void setCustomAnimations(T animal, long instanceId, AnimationState<T> state) {
            pose(animal, state);
            // GeckoLib no vuelve a su lugar un hueso que "ya cambió": sin esto, lo que se suma acá se acumularía cuadro
            // a cuadro en todos los huesos que la animación del momento no mueve, y terminarían girando como un trompo.
            getAnimationProcessor().getRegisteredBones().forEach(GeoBone::resetStateChanges);
        }

        private void pose(T animal, AnimationState<T> state) {
            float partial = state.getPartialTick();
            GeoBone body = bone("body");
            for (int i = 1; i <= 8; i++) {
                GeoBone link = bone("b" + i);
                if (link == null) {
                    break;
                }
                link.setRotY(link.getRotY() - animal.motion().bend(i, partial) * Mth.DEG_TO_RAD);
            }
            float climb = animal.motion().climb(partial);
            body.setRotX(body.getRotX() + climb * 1.4F);
            if (animal instanceof io.github.yol17.finalera.entity.WallCrawler crawler) {
                // La caja de choque es más ancha que el cuerpo: con esto las patas apoyan justo en la pared, ni flotan ni se hunden.
                body.setPosZ(body.getPosZ() - climb * crawler.press());
            }
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (look == null || animal.isDeadOrDying()) {
                return;
            }
            if (animal instanceof io.github.yol17.finalera.entity.Stethacanthus shark) {
                bone("brush").setHidden(!shark.isMale());
            }
            if (animal instanceof WaterFauna swimmer) {
                body.setRotX(body.getRotX() + look.headPitch() * Mth.DEG_TO_RAD);
                if (swimmer.flopsAshore() && !animal.isInWater() && animal.onGround()) {
                    body.setRotZ(body.getRotZ() + Mth.HALF_PI);
                }
                return;
            }
            if (climb > 0.0F || animal.pose() != null) {
                return;
            }
            int necks = 0;
            while (bone("f" + (necks + 1)) != null) {
                necks++;
            }
            float yaw = Mth.clamp(Mth.wrapDegrees(look.netHeadYaw()), -70.0F, 70.0F) * Mth.DEG_TO_RAD / (necks + 1.0F);
            for (int i = 1; i <= necks; i++) {
                GeoBone neck = bone("f" + i);
                neck.setRotY(neck.getRotY() + yaw);
            }
            GeoBone head = bone("head");
            head.setRotY(head.getRotY() + yaw);
            head.setRotX(head.getRotX() + Mth.clamp(look.headPitch(), -30.0F, 30.0F) * Mth.DEG_TO_RAD * 0.6F);
        }

        private GeoBone bone(String name) {
            return getAnimationProcessor().getBone(name);
        }
    }
}
