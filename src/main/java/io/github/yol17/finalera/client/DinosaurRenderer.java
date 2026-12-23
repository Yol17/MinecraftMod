package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.Species;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class DinosaurRenderer<T extends Dinosaur, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;

    public DinosaurRenderer(EntityRendererProvider.Context context, M model, Species species, float shadow) {
        super(context, model, shadow);
        texture = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/entity/" + species.getSerializedName() + ".png");
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        if (entity.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }
}
