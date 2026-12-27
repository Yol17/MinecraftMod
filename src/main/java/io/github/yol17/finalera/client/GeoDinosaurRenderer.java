package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Amargasaurus;
import io.github.yol17.finalera.entity.AnimatedDinosaur;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.model.data.EntityModelData;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Dibuja los dinosaurios con modelo y animaciones de GeckoLib. */
public class GeoDinosaurRenderer<T extends Dinosaur & GeoEntity> extends GeoEntityRenderer<T> {
    private final float modelScale;

    public GeoDinosaurRenderer(EntityRendererProvider.Context context, Species species, float shadow) {
        super(context, new Model<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, species.getSerializedName())));
        modelScale = species.modelScale;
        shadowRadius = shadow * modelScale;
    }

    @Override
    public void scaleModelForRender(float width, float height, PoseStack pose, T animatable, BakedGeoModel model, boolean isReRender,
            float partialTick, int packedLight, int packedOverlay) {
        float size = modelScale * animatable.getAgeScale();
        super.scaleModelForRender(width * size, height * size, pose, animatable, model, isReRender, partialTick, packedLight, packedOverlay);
    }

    @Override
    protected float getShadowRadius(T entity) {
        return super.getShadowRadius(entity) * entity.getAgeScale() * entity.getScale();
    }

    /** La muerte tiene su propia animación. */
    @Override
    protected float getDeathMaxRotation(T animatable) {
        return 0.0F;
    }

    /** A la animación le suma la mirada, y a las crías la cabeza grande. */
    private static class Model<T extends Dinosaur & GeoEntity> extends DefaultedEntityGeoModel<T> {
        Model(ResourceLocation id) {
            super(id);
        }

        @Override
        public void setCustomAnimations(T animatable, long instanceId, AnimationState<T> state) {
            look(animatable, state);
            // Lo que se suma acá no tiene que quedar para el cuadro siguiente (ver WildlifeRenderer).
            getAnimationProcessor().getRegisteredBones().forEach(GeoBone::resetStateChanges);
        }

        private void look(T animatable, AnimationState<T> state) {
            GeoBone head = getAnimationProcessor().getBone("head");
            if (animatable instanceof Amargasaurus carrier) {
                getAnimationProcessor().getBone("chests").setHidden(!carrier.hasChest());
            }
            if (animatable instanceof AnimatedDinosaur dino) {
                // La cola acompaña la curva.
                for (int i = 1; i <= 8; i++) {
                    GeoBone link = getAnimationProcessor().getBone("b" + i);
                    if (link == null) {
                        break;
                    }
                    link.setRotY(link.getRotY() - dino.motion().bend(i, state.getPartialTick()) * 0.6F * Mth.DEG_TO_RAD);
                }
            }
            float size = 1.0F + 0.35F * (1.0F - animatable.getGrowth());
            head.updateScale(size, size, size);
            EntityModelData look = state.getData(DataTickets.ENTITY_MODEL_DATA);
            if (look == null || animatable.getAction() != Dinosaur.Action.NONE || animatable.isDeadOrDying()) {
                return;
            }
            float yaw = Mth.clamp(Mth.wrapDegrees(look.netHeadYaw()), -75.0F, 75.0F) * Mth.DEG_TO_RAD;
            GeoBone neck = getAnimationProcessor().getBone("neck");
            if (neck != null) {
                neck.setRotY(neck.getRotY() + yaw * 0.4F);
            } else {
                int necks = 0;
                while (getAnimationProcessor().getBone("f" + (necks + 1)) != null) {
                    necks++;
                }
                for (int i = 1; i <= necks; i++) {
                    GeoBone link = getAnimationProcessor().getBone("f" + i);
                    link.setRotY(link.getRotY() + yaw * 0.4F / necks);
                }
            }
            head.setRotY(head.getRotY() + yaw * 0.5F);
            head.setRotX(head.getRotX() + look.headPitch() * Mth.DEG_TO_RAD * 0.7F);
        }
    }
}
