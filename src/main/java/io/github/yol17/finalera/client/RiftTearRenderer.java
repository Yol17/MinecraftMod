package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.RiftTearBlockEntity;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Una rajadura vertical, como vidrio partido. Adentro, la selva en capas: cada una se corre según desde dónde se mire, como por una ventana. */
public class RiftTearRenderer implements BlockEntityRenderer<RiftTearBlockEntity> {
    private static final int ROWS = 18;
    private static final float LOW = -0.97F;
    private static final float HIGH = 1.92F;
    private static final float[] LEFT = new float[ROWS + 1];
    private static final float[] RIGHT = new float[ROWS + 1];
    private static final float[] BEND = new float[ROWS + 1];
    /** Cada capa: a qué distancia está, cuánto mide la imagen y cuánto queda bajo el piso. */
    private static final Layer[] LAYERS = {layer("sky", 60.0F, 90.0F, 14.0F), layer("far", 26.0F, 34.0F, 7.0F), layer("near", 11.0F, 17.0F, 2.8F), layer("ferns", 3.5F, 7.0F, 0.9F), layer("rain", 1.6F, 3.2F, 0.0F)};

    static {
        Random random = new Random(310L);
        for (int row = 0; row <= ROWS; row++) {
            double k = row / (double) ROWS;
            float belly = (float) Math.pow(Math.sin(Math.PI * k), 0.62);
            LEFT[row] = belly * (0.82F + random.nextFloat() * 0.34F);
            RIGHT[row] = belly * (0.82F + random.nextFloat() * 0.34F);
            BEND[row] = (random.nextFloat() - 0.5F) * 0.26F + (float) Math.sin(k * 5.0) * 0.12F;
        }
    }

    private record Layer(ResourceLocation texture, float depth, float size, float sunk) {
    }

    private static Layer layer(String name, float depth, float size, float sunk) {
        return new Layer(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/rift/" + name + ".png"), depth, size, sunk);
    }

    private static float height(int row) {
        return Mth.lerp(row / (float) ROWS, LOW, HIGH);
    }

    @Override
    public void render(RiftTearBlockEntity tear, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        float open = tear.open(partial);
        float time = (tear.getLevel() == null ? 0L : tear.getLevel().getGameTime() % 48000L) + partial;
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(tear.heart());
        stack.pushPose();
        stack.translate(0.5F, 0.5F, 0.5F);
        draw(stack, buffers, eye, time, open, 0xFF9A24, true);
        stack.popPose();
    }

    /** La rajadura entera, en el lugar donde esté parado el dibujo. El ojo se cuenta desde su medio. Sin luz, se ve apenas la cicatriz. */
    static void draw(PoseStack stack, MultiBufferSource buffers, Vec3 eye, float time, float open, int tone, boolean lit) {
        // Los bordes tiemblan.
        float[] left = new float[ROWS + 1];
        float[] right = new float[ROWS + 1];
        for (int row = 0; row <= ROWS; row++) {
            float shiver = (Mth.sin(time * 0.9F + row * 2.3F) + Mth.sin(time * 1.7F + row * 5.1F)) * 0.011F;
            left[row] = BEND[row] - LEFT[row] * (0.10F + open * 0.98F) - shiver;
            right[row] = BEND[row] + RIGHT[row] * (0.10F + open * 0.98F) + shiver;
        }
        PoseStack.Pose pose = stack.last();
        float side = eye.x >= 0.0 ? 1.0F : -1.0F;
        double away = Math.max(0.35, Math.abs(eye.x));
        // Del otro lado también relampaguea.
        long slot = (long) (time / 70.0F);
        float since = time - slot * 70.0F;
        boolean flash = new Random(slot * 7919L).nextInt(3) == 0 && since < 9.0F && since % 5.0F < 3.0F;
        for (int i = 0; i < LAYERS.length && lit; i++) {
            Layer layer = LAYERS[i];
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityTranslucentEmissive(layer.texture, false));
            float x = side * (0.004F * i - 0.02F);
            double reach = layer.depth / away;
            int shine = flash ? 255 : 226;
            for (int row = 0; row < ROWS; row++) {
                pane(buffer, pose, layer, x, height(row), left[row], eye, reach, time, shine);
                pane(buffer, pose, layer, x, height(row), right[row], eye, reach, time, shine);
                pane(buffer, pose, layer, x, height(row + 1), right[row + 1], eye, reach, time, shine);
                pane(buffer, pose, layer, x, height(row + 1), left[row + 1], eye, reach, time, shine);
            }
        }
        VertexConsumer glow = buffers.getBuffer(RenderType.lightning());
        float pulse = (0.82F + 0.18F * Mth.sin(time * 0.11F)) * (lit ? 1.0F : 0.4F);
        for (int row = 0; row < ROWS; row++) {
            rim(glow, pose, side, row, left, -1.0F, open, pulse, tone);
            rim(glow, pose, side, row, right, 1.0F, open, pulse, tone);
        }
        shards(glow, pose, side, left, right, open, time, pulse, tone);
    }

    /** Un punto del vidrio, con el pedazo de selva que se ve justo detrás. */
    private static void pane(VertexConsumer buffer, PoseStack.Pose pose, Layer layer, float x, float y, float z, Vec3 eye, double reach, float time, int tone) {
        double farZ = z + (z - eye.z) * reach;
        double farY = y + (y - eye.y) * reach;
        float u = (float) (farZ / layer.size) + 0.31F;
        float v = 1.0F - (float) ((farY - LOW + layer.sunk) / layer.size);
        if (layer.sunk == 0.0F) {
            v -= time * 0.055F % 1.0F;
        } else {
            v = Mth.clamp(v, 0.004F, 0.996F);
        }
        buffer.addVertex(pose, x, y, z).setColor(tone, tone, tone, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private static void light(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int color, float alpha) {
        buffer.addVertex(pose, x, y, z).setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F));
    }

    /** El mismo color, casi blanco. */
    private static int pale(int color) {
        return net.minecraft.util.FastColor.ARGB32.lerp(0.62F, 0xFF000000 | color, 0xFFFFF8E8) & 0xFFFFFF;
    }

    /** El borde: un filo casi blanco y un resplandor ámbar que se pierde. */
    private static void rim(VertexConsumer glow, PoseStack.Pose pose, float side, int row, float[] edge, float out, float open, float pulse, int tone) {
        float y0 = height(row);
        float y1 = height(row + 1);
        float x = side * 0.03F;
        float[] widths = {0.035F, 0.14F + open * 0.12F};
        int[] tones = {pale(tone), tone};
        for (int i = 0; i < 2; i++) {
            float alpha = (i == 0 ? 0.95F : 0.7F) * pulse;
            float soft = i == 0 ? alpha : 0.0F;
            // De los dos lados: este dibujo no muestra las caras que dan la espalda.
            for (int face = 0; face < 2; face++) {
                float near = face == 0 ? 0.0F : out * widths[i];
                float far = face == 0 ? out * widths[i] : 0.0F;
                float nearAlpha = face == 0 ? alpha : soft;
                float farAlpha = face == 0 ? soft : alpha;
                light(glow, pose, x, y0, edge[row] + near, tones[i], nearAlpha);
                light(glow, pose, x, y0, edge[row] + far, tones[i], farAlpha);
                light(glow, pose, x, y1, edge[row + 1] + far, tones[i], farAlpha);
                light(glow, pose, x, y1, edge[row + 1] + near, tones[i], nearAlpha);
            }
        }
    }

    /** Rajaduras finas que salen del borde, y astillas sueltas flotando. */
    private static void shards(VertexConsumer glow, PoseStack.Pose pose, float side, float[] left, float[] right, float open, float time, float pulse, int tone) {
        Random random = new Random(77L);
        for (int i = 0; i < 12; i++) {
            int row = 2 + random.nextInt(ROWS - 3);
            float out = i % 2 == 0 ? -1.0F : 1.0F;
            float y = height(row);
            float z = out < 0.0F ? left[row] : right[row];
            float angle = (random.nextFloat() - 0.5F) * 2.2F;
            float x = side * 0.032F;
            for (int step = 0; step < 3; step++) {
                float length = (0.16F + random.nextFloat() * 0.2F) * (0.7F + open * 0.5F);
                float nextY = y + Mth.sin(angle) * length;
                float nextZ = z + out * Mth.cos(angle) * length;
                float thick = 0.026F * (1.0F - step / 3.0F);
                float thin = 0.026F * (1.0F - (step + 1) / 3.0F);
                for (int face = -1; face <= 1; face += 2) {
                    light(glow, pose, x, y - thick * face, z, pale(tone), 0.9F * pulse);
                    light(glow, pose, x, y + thick * face, z, pale(tone), 0.9F * pulse);
                    light(glow, pose, x, nextY + thin * face, nextZ, tone, 0.6F * pulse);
                    light(glow, pose, x, nextY - thin * face, nextZ, tone, 0.6F * pulse);
                }
                y = nextY;
                z = nextZ;
                angle += (random.nextFloat() - 0.5F) * 1.8F;
            }
        }
        for (int i = 0; i < 9; i++) {
            float out = i % 2 == 0 ? -1.0F : 1.0F;
            int row = 2 + random.nextInt(ROWS - 3);
            float drift = 0.2F + random.nextFloat() * 0.45F;
            float x = side * (0.15F + random.nextFloat() * 0.7F);
            float y = height(row) + Mth.sin(time * 0.05F + i) * 0.06F;
            float z = (out < 0.0F ? left[row] : right[row]) + out * drift * (0.5F + open * 0.5F);
            float size = 0.05F + random.nextFloat() * 0.07F;
            float turn = time * 0.02F * (random.nextFloat() - 0.5F) * 2.0F + i;
            for (int corner = 0; corner < 4; corner++) {
                float a = turn + new float[] {0.0F, 1.4F, 3.3F, 3.4F}[corner];
                light(glow, pose, x, y + Mth.sin(a) * size, z + Mth.cos(a) * size, 0xCFE0D4, 0.35F);
            }
        }
    }

    @Override
    public AABB getRenderBoundingBox(RiftTearBlockEntity tear) {
        return new AABB(tear.getBlockPos()).inflate(1.5, 2.0, 2.5);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
