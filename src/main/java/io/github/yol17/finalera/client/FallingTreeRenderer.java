package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.yol17.finalera.entity.FallingTree;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

/** El árbol en el aire, bloque por bloque, girando sobre el tocón. */
public class FallingTreeRenderer extends EntityRenderer<FallingTree> {
    private final BlockRenderDispatcher blocks;

    public FallingTreeRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public boolean shouldRender(FallingTree tree, Frustum frustum, double x, double y, double z) {
        return tree.lean(0.0F) >= 0.0F;
    }

    @Override
    public void render(FallingTree tree, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float lean = tree.lean(partial);
        if (lean < 0.0F) {
            return;
        }
        // La luz se toma de arriba de la copa: el pie está adentro de un tronco y ahí es de noche.
        int top = net.minecraft.client.renderer.LevelRenderer.getLightColor(tree.level(), tree.blockPosition().above(tree.tall() + 2));
        pose.pushPose();
        // Gira sobre el borde de arriba del tocón.
        pose.translate(0.0, 1.0, 0.0);
        pose.mulPose(new Quaternionf().rotateAxis(lean, (float) Math.sin(tree.way()), 0.0F, (float) -Math.cos(tree.way())));
        pose.translate(-0.5, -1.0, -0.5);
        for (FallingTree.Piece piece : tree.pieces()) {
            pose.pushPose();
            pose.translate(piece.at().getX(), piece.at().getY(), piece.at().getZ());
            blocks.renderSingleBlock(piece.state(), pose, buffers, top, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FallingTree tree) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
