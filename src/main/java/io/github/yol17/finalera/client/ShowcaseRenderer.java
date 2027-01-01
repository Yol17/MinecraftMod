package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.yol17.finalera.block.entity.ShowcaseBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** Lo que muestra la vitrina, girando despacio. */
public class ShowcaseRenderer implements BlockEntityRenderer<ShowcaseBlockEntity> {
    private final ItemRenderer items;

    public ShowcaseRenderer(BlockEntityRendererProvider.Context context) {
        items = context.getItemRenderer();
    }

    @Override
    public void render(ShowcaseBlockEntity showcase, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        if (showcase.shown().isEmpty() || showcase.getLevel() == null) {
            return;
        }
        stack.pushPose();
        stack.translate(0.5F, 0.42F, 0.5F);
        stack.mulPose(Axis.YP.rotationDegrees((showcase.getLevel().getGameTime() % 360L + partial) * 1.0F));
        stack.scale(1.1F, 1.1F, 1.1F);
        items.renderStatic(showcase.shown(), ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stack, buffers, showcase.getLevel(), 0);
        stack.popPose();
    }
}
