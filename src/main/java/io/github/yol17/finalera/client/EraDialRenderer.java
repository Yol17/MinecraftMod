package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.EraDialBlockEntity;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.world.Era;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Sobre el nácar inclinado, la foto de la época que marca el dial, su nombre y lo que cuesta llegar. */
public class EraDialRenderer implements BlockEntityRenderer<EraDialBlockEntity> {
    private final Font font;

    public EraDialRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    public void render(EraDialBlockEntity dial, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        if (dial.getLevel() == null || !(dial.getLevel().getBlockEntity(Interior.centerOf(dial.getBlockPos())) instanceof TimeMachineBlockEntity machine) || !machine.isShip()) {
            return;
        }
        int stop = machine.chosen();
        Era era = stop > 0 ? Era.at(stop) : null;
        stack.pushPose();
        // De acá en más: la derecha y la izquierda del que mira la ventana, y hacia arriba por el tablero.
        stack.translate(0.5F, 0.80F, 0.5F);
        stack.mulPose(Axis.ZP.rotationDegrees(22.5F));
        stack.mulPose(Axis.YP.rotationDegrees(-90.0F));
        stack.mulPose(Axis.XP.rotationDegrees(-90.0F));
        stack.translate(0.0F, 0.0F, 0.072F);
        if (era != null) {
            VertexConsumer photo = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/era_" + stop + ".png")));
            PoseStack.Pose pose = stack.last();
            float wide = 0.36F;
            float low = -0.09F;
            float high = 0.31F;
            corner(photo, pose, -wide, low, 0.0F, 1.0F);
            corner(photo, pose, wide, low, 1.0F, 1.0F);
            corner(photo, pose, wide, high, 1.0F, 0.0F);
            corner(photo, pose, -wide, high, 0.0F, 0.0F);
        }
        boolean enough = stop >= 0 && machine.affords(era);
        line(stack, buffers, stop < 0 ? Component.literal("—") : stop == 0 ? Component.translatable("screen.finalera.present_short") : Component.translatable("screen.finalera.millions", stop), -0.14F, 0.0105F, 0xFFFFE2A0);
        line(stack, buffers, Component.translatable("screen.finalera.dial_cost", stop < 0 ? 0 : machine.cost(era)), -0.255F, 0.0075F, enough ? 0xFFB8E0A0 : 0xFFFF8A70);
        stack.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0.0F).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    private void line(PoseStack stack, MultiBufferSource buffers, Component text, float y, float size, int color) {
        stack.pushPose();
        stack.translate(0.0F, y, 0.003F);
        stack.scale(size, -size, size);
        font.drawInBatch(text, -font.width(text) / 2.0F, 0.0F, color, false, stack.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        stack.popPose();
    }
}
