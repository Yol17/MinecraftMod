package io.github.yol17.finalera.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Dibuja formas en el cielo, detrás de todo el terreno. Se ubican con dos ángulos en grados: rumbo y altura. */
final class SkyPainter {
    private static final float FAR = 90.0F;
    private final Matrix4f pose;

    SkyPainter(Matrix4f pose) {
        this.pose = pose;
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        cover();
    }

    /** Lo que sigue tapa lo de atrás. */
    void cover() {
        RenderSystem.defaultBlendFunc();
    }

    /** Lo que sigue suma luz. */
    void shine() {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
    }

    void done() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    static Vector3f at(float bearing, float height) {
        float b = bearing * Mth.DEG_TO_RAD;
        float h = height * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(b) * Mth.cos(h) * FAR, Mth.sin(h) * FAR, Mth.cos(b) * Mth.cos(h) * FAR);
    }

    static int alpha(int color, float alpha) {
        return FastColor.ARGB32.color((int) (Mth.clamp(alpha, 0.0F, 1.0F) * 255.0F), color);
    }

    static int mix(int from, int to, float amount) {
        return FastColor.ARGB32.lerp(Mth.clamp(amount, 0.0F, 1.0F), 0xFF000000 | from, 0xFF000000 | to) & 0xFFFFFF;
    }

    private void vertex(BufferBuilder buffer, Vector3f point, int color) {
        buffer.addVertex(pose, point.x, point.y, point.z).setColor(color);
    }

    /** Tiñe toda la bóveda, del horizonte al techo. */
    void dome(int horizon, int top, float strength) {
        float[] heights = {-90.0F, -6.0F, 8.0F, 28.0F, 55.0F, 90.0F};
        float[] blend = {0.0F, 0.0F, 0.12F, 0.55F, 0.85F, 1.0F};
        for (int band = 0; band < heights.length - 1; band++) {
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int side = 0; side <= 24; side++) {
                vertex(buffer, at(side * 15.0F, heights[band]), alpha(mix(horizon, top, blend[band]), strength));
                vertex(buffer, at(side * 15.0F, heights[band + 1]), alpha(mix(horizon, top, blend[band + 1]), strength));
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    /** Un disco que se deshace hacia el borde. El radio va en grados. */
    void glow(float bearing, float height, float radius, int color, float strength) {
        disc(bearing, height, radius, color, strength, 0.0F);
    }

    /** Un disco con el centro parejo hasta esa parte del radio. */
    void disc(float bearing, float height, float radius, int color, float strength, float solid) {
        Vector3f center = at(bearing, height);
        Vector3f across = new Vector3f(Mth.cos(bearing * Mth.DEG_TO_RAD), 0.0F, Mth.sin(bearing * Mth.DEG_TO_RAD));
        Vector3f upward = new Vector3f(center).normalize().cross(across).normalize();
        float size = FAR * (float) Math.tan(Math.min(radius, 80.0F) * Mth.DEG_TO_RAD);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int sides = 28;
        for (int side = 0; side < sides; side++) {
            Vector3f inner1 = rim(center, across, upward, size * solid, side, sides);
            Vector3f inner2 = rim(center, across, upward, size * solid, side + 1, sides);
            Vector3f outer1 = rim(center, across, upward, size, side, sides);
            Vector3f outer2 = rim(center, across, upward, size, side + 1, sides);
            vertex(buffer, center, alpha(color, strength));
            vertex(buffer, inner1, alpha(color, strength));
            vertex(buffer, inner2, alpha(color, strength));
            vertex(buffer, inner1, alpha(color, strength));
            vertex(buffer, outer1, alpha(color, 0.0F));
            vertex(buffer, outer2, alpha(color, 0.0F));
            vertex(buffer, inner1, alpha(color, strength));
            vertex(buffer, outer2, alpha(color, 0.0F));
            vertex(buffer, inner2, alpha(color, strength));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Un aro, más o menos aplastado, que se deshace hacia los dos bordes. */
    void ring(float bearing, float height, float radius, float width, int color, float strength, float turn) {
        Vector3f center = at(bearing, height);
        Vector3f across = new Vector3f(Mth.cos(bearing * Mth.DEG_TO_RAD), 0.0F, Mth.sin(bearing * Mth.DEG_TO_RAD));
        Vector3f upward = new Vector3f(center).normalize().cross(across).normalize();
        for (int edge = -1; edge <= 1; edge += 2) {
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int side = 0; side <= 48; side++) {
                float angle = side * Mth.TWO_PI / 48.0F;
                float wave = 1.0F + 0.07F * Mth.sin(angle * 2.0F + turn);
                for (int half = 0; half <= 1; half++) {
                    float size = FAR * (float) Math.tan(Math.min((radius + half * edge * width) * wave, 82.0F) * Mth.DEG_TO_RAD);
                    Vector3f point = new Vector3f(center).add(new Vector3f(across).mul(Mth.cos(angle) * size)).add(new Vector3f(upward).mul(Mth.sin(angle) * size));
                    vertex(buffer, point.normalize().mul(FAR), alpha(color, half == 0 ? strength : 0.0F));
                }
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
    }

    private static Vector3f rim(Vector3f center, Vector3f across, Vector3f upward, float size, int side, int sides) {
        float angle = side * Mth.TWO_PI / sides;
        return new Vector3f(center).add(new Vector3f(across).mul(Mth.cos(angle) * size)).add(new Vector3f(upward).mul(Mth.sin(angle) * size));
    }

    /** Una estela: ancha y brillante en la punta, finita y transparente en la cola. */
    void trail(float bearing, float height, float tailBearing, float tailHeight, float width, int head, int tail, float strength) {
        Vector3f start = at(bearing, height);
        Vector3f end = at(tailBearing, tailHeight);
        Vector3f side = new Vector3f(end).sub(start).cross(start);
        if (side.lengthSquared() < 1.0E-4F) {
            return;
        }
        side.normalize().mul(FAR * (float) Math.tan(width * Mth.DEG_TO_RAD));
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int half = -1; half <= 1; half += 2) {
            vertex(buffer, start, alpha(head, strength));
            vertex(buffer, new Vector3f(side).mul(half).add(start), alpha(head, 0.0F));
            vertex(buffer, end, alpha(tail, 0.0F));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Una montaña con la punta cortada, que abajo se pierde en la bruma. */
    void mountain(float bearing, float spread, float height, int peak, int haze) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int steps = 48;
        for (int i = 0; i <= steps; i++) {
            float along = i / (float) steps * 2.0F - 1.0F;
            float slope = Math.min(1.0F, (1.0F - Math.abs(along)) * 1.18F);
            float ridge = Mth.sin(along * 23.0F) * 0.025F + Mth.sin(along * 51.0F) * 0.015F;
            float top = height * (float) Math.pow(slope, 1.45) * (1.0F + ridge) - 2.0F;
            vertex(buffer, at(bearing + along * spread, -3.0F), alpha(haze, 1.0F));
            vertex(buffer, at(bearing + along * spread, top), alpha(mix(haze, peak, slope * 1.6F), 1.0F));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Una cortina de luz que flota y ondula, como una aurora. */
    void curtain(float bearing, float spread, float low, float high, int bottom, int top, float strength, float time) {
        BufferBuilder lower = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        BufferBuilder upper = null;
        for (int part = 0; part < 2; part++) {
            BufferBuilder buffer = part == 0 ? lower : upper;
            for (int i = 0; i <= 80; i++) {
                float along = i / 40.0F - 1.0F;
                float wave = Mth.sin(along * 5.0F + time * 0.01F) * 6.0F + Mth.sin(along * 11.0F - time * 0.017F) * 2.5F;
                float ray = (1.0F - along * along) * (0.6F + 0.4F * Mth.sin(along * 37.0F + time * 0.03F + Mth.sin(along * 9.0F) * 3.0F));
                float angle = bearing + along * spread;
                float base = low + wave;
                float edge = base + (high - low) * 0.12F;
                vertex(buffer, at(angle, part == 0 ? base : edge), alpha(bottom, part == 0 ? 0.0F : strength * ray));
                vertex(buffer, at(angle, part == 0 ? edge : base + (high - low) * (0.7F + 0.3F * ray)), alpha(part == 0 ? bottom : top, part == 0 ? strength * ray : 0.0F));
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
            if (part == 0) {
                upper = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            }
        }
    }

    /** Una pared en el horizonte, con el borde de arriba irregular: arena, agua o fuego. */
    void wall(float bearing, float spread, float height, int bottom, int top, float strength, float rough, float time) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int steps = 90;
        for (int i = 0; i <= steps; i++) {
            float along = i / (float) steps * 2.0F - 1.0F;
            // Se termina de a poco en las puntas; si da toda la vuelta, no tiene puntas.
            float ends = spread >= 180.0F ? 1.0F : (float) Math.sqrt(Math.max(0.0F, 1.0F - along * along));
            float angle = along * spread;
            float bumps = Mth.sin(angle * 0.21F + time * 0.05F) * 0.5F + Mth.sin(angle * 0.57F - time * 0.08F) * 0.3F + Mth.sin(angle * 1.3F + time * 0.13F) * 0.2F;
            float peak = height * ends * (1.0F + bumps * rough);
            vertex(buffer, at(bearing + angle, -12.0F), alpha(bottom, strength));
            vertex(buffer, at(bearing + angle, peak), alpha(top, strength * (rough > 0.6F ? 0.0F : 0.85F)));
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
