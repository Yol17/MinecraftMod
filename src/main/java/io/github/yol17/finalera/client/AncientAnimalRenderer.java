package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.AncientAnimalModel;
import io.github.yol17.finalera.entity.AncientAnimal;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class AncientAnimalRenderer extends MobRenderer<AncientAnimal, AncientAnimalModel> {
    private final ResourceLocation texture;
    private final float size;

    public AncientAnimalRenderer(EntityRendererProvider.Context context, String name, float size) {
        super(context, new AncientAnimalModel(context.bakeLayer(AncientAnimalModel.layer(name))), 0.3F * size);
        texture = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/entity/" + name + ".png");
        this.size = size;
    }

    @Override
    protected void scale(AncientAnimal entity, PoseStack pose, float partialTick) {
        pose.scale(size, size, size);
    }

    @Override
    public ResourceLocation getTextureLocation(AncientAnimal entity) {
        return texture;
    }
}
