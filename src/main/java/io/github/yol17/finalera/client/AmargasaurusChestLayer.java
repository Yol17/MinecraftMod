package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.model.AmargasaurusModel;
import io.github.yol17.finalera.entity.Amargasaurus;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Dibuja las alforjas cuando lleva un cofre. */
public class AmargasaurusChestLayer extends RenderLayer<Amargasaurus, AmargasaurusModel<Amargasaurus>> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "amargasaurus"), "chests");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/entity/amargasaurus_chests.png");
    private final ModelPart chests;

    public AmargasaurusChestLayer(RenderLayerParent<Amargasaurus, AmargasaurusModel<Amargasaurus>> parent, ModelPart root) {
        super(parent);
        chests = root.getChild("chests");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, Amargasaurus entity, float limbSwing, float limbSwingAmount,
            float partialTick, float age, float headYaw, float headPitch) {
        if (entity.hasChest() && !entity.isInvisible()) {
            ModelPart body = getParentModel().root().getChild("body");
            chests.y = body.y;
            chests.zRot = body.zRot;
            chests.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                    LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
        }
    }
}
