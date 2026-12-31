package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.yol17.finalera.block.CoreRiftBlock;
import io.github.yol17.finalera.block.entity.CoreRiftBlockEntity;
import io.github.yol17.finalera.ship.Interior;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Las tres grietas del lobby. De cara al núcleo; apagadas, casi cerradas y sin color. */
public class CoreRiftRenderer implements BlockEntityRenderer<CoreRiftBlockEntity> {
    /** Brasa, rayo y ámbar del barro: los colores de los tres titanes del Carbonífero. */
    private static final int[] TONES = {0xFF6A1C, 0x5CC8FF, 0xFFAC30};

    @Override
    public void render(CoreRiftBlockEntity rift, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        boolean lit = rift.getBlockState().getValue(CoreRiftBlock.LIT);
        int place = rift.getBlockState().getValue(CoreRiftBlock.PLACE);
        BlockPos away = rift.getBlockPos().subtract(Interior.centerOf(rift.getBlockPos()));
        float turn = (float) Mth.atan2(away.getZ(), away.getX());
        float time = (rift.getLevel() == null ? 0L : rift.getLevel().getGameTime() % 48000L) + partial;
        Vec3 heart = Vec3.atLowerCornerOf(rift.getBlockPos()).add(0.5, 1.72 + Mth.sin(time * 0.04F + place * 2.0F) * 0.05, 0.5);
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(heart).yRot(turn);
        stack.pushPose();
        stack.translate(0.5, heart.y - rift.getBlockPos().getY(), 0.5);
        stack.mulPose(Axis.YP.rotation(-turn));
        stack.scale(0.82F, 0.82F, 0.82F);
        RiftTearRenderer.draw(stack, buffers, eye.scale(1.0 / 0.82), time + place * 400.0F, lit ? 0.62F + 0.06F * Mth.sin(time * 0.05F + place) : -0.06F, lit ? TONES[place] : 0x6A5A4C, lit);
        stack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(CoreRiftBlockEntity rift) {
        return new AABB(rift.getBlockPos()).inflate(1.5, 2.5, 1.5);
    }
}
