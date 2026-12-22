package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.GasparinisauraModel;
import io.github.yol17.finalera.entity.Gasparinisaura;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GasparinisauraRenderer extends MobRenderer<Gasparinisaura, GasparinisauraModel> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/entity/gasparinisaura.png");

    public GasparinisauraRenderer(EntityRendererProvider.Context context) {
        super(context, new GasparinisauraModel(context.bakeLayer(GasparinisauraModel.LAYER)), 0.35F);
    }

    @Override
    protected void scale(Gasparinisaura entity, PoseStack pose, float partialTick) {
        if (entity.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(Gasparinisaura entity) {
        return TEXTURE;
    }
}
