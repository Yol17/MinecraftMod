package io.github.yol17.finalera.client.fall;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Dibuja un instante de la caída. Primero el pozo y los rayos; eso se copia, porque los vidrios desvían lo que tienen atrás; después los
 * vidrios y los años, de lejos a cerca; el polvo y la lluvia; y al final el resplandor y la lente, ya sobre la pantalla.
 */
final class FallRenderer {
    /** Cuánto abarca cada foto: 80 grados de alto en 16:9. */
    private static final float PHOTO = 0.8391F;
    private static final float NEAR = 0.05F;
    private static final float FAR = 200.0F;

    private final FallBeasts beasts = new FallBeasts();
    private RenderTarget scene;
    private RenderTarget behind;
    private RenderTarget[] soft;
    private RenderTarget[] wide;
    private int width;
    private int height;

    void draw(Descent.Frame frame, float flashes) {
        FallArt art = FallArt.get();
        Minecraft mc = Minecraft.getInstance();
        resize(mc.getWindow());
        int animal = frame.beast;
        boolean hasBeast = animal >= 0 && beasts.draw(animal, frame.clock);

        float t = 1.0F / (float) Math.tan(frame.fov * Mth.DEG_TO_RAD / 2.0F);
        float aspect = width / (float) height;
        Matrix4f projection = new Matrix4f(t / aspect, 0, 0, 0, 0, t, 0, 0, 0, 0, (FAR + NEAR) / (NEAR - FAR), -1, 0, 0, 2 * FAR * NEAR / (NEAR - FAR), 0);
        Matrix4f view = new Matrix4f().set(frame.view);
        int next = Math.min(frame.era + 1, Descent.ERAS - 1);
        float[] glow = rgb(Descent.glow(frame.era));
        float[] middle = rgb(Descent.middle(frame.era));
        float[] nextGlow = rgb(Descent.glow(next));
        float[] far = new float[3];
        for (int i = 0; i < 3; i++) {
            far[i] = glow[i] * 0.55F + middle[i] * 0.45F;
        }
        float flash = frame.flash * flashes;
        float dim = 0.78F * (1.0F - frame.storm + frame.storm * (0.3F + flash * 0.7F));

        RenderSystem.disableCull();
        RenderSystem.disableScissor();
        scene.setClearColor(nextGlow[0] * dim, nextGlow[1] * dim, nextGlow[2] * dim, 1.0F);
        scene.clear(Minecraft.ON_OSX);
        scene.bindWrite(true);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        ShaderInstance well = FallShaders.well;
        common(well, view, projection, frame, flash);
        well.setSampler("Sampler0", art.noise());
        set(well, "GlowA", glow);
        set(well, "MiddleA", middle);
        set(well, "ShadowA", rgb(Descent.shadow(frame.era)));
        set(well, "GlowB", nextGlow);
        set(well, "MiddleB", rgb(Descent.middle(next)));
        set(well, "ShadowB", rgb(Descent.shadow(next)));
        set(well, "Border", frame.depth + frame.border);
        set(well, "Embers", frame.embers);
        set(well, "Storm", frame.storm);
        set(well, "Tube", 15.0F, 140.0F);
        set(well, "Layer", 0.0F);
        draw(well, art.tube, Blend.NONE);
        set(well, "Tube", 12.0F, 140.0F);
        set(well, "Layer", 1.0F);
        draw(well, art.tube, Blend.OVER);
        if (!frame.bolts.isEmpty()) {
            FallArt.fill(art.bolts, DefaultVertexFormat.POSITION_TEX, buffer -> {
                for (float[] v : frame.bolts) {
                    buffer.addVertex(v[0], v[1], v[2]).setUv(v[3], v[4]);
                }
            });
            ShaderInstance bolt = FallShaders.bolt;
            common(bolt, view, projection, frame, flash);
            if (frame.storm > 0.5F) {
                set(bolt, "Tone", 0.62F, 0.72F, 1.0F);
            } else {
                set(bolt, "Tone", 1.0F, 0.5F, 0.2F);
            }
            set(bolt, "Alpha", 0.4F + 0.6F * flashes);
            draw(bolt, art.bolts, Blend.ADD);
        }
        copy(scene, behind);
        scene.bindWrite(true);

        int glass = 0;
        int mark = 0;
        // Las dos listas ya vienen ordenadas de lejos a cerca.
        while (glass < frame.glasses.size() || mark < frame.marks.size()) {
            boolean number = glass >= frame.glasses.size() || mark < frame.marks.size() && frame.marks.get(mark).distance > frame.glasses.get(glass).distance;
            if (number) {
                mark(art, frame, frame.marks.get(mark++), view, projection, glow, far);
            } else {
                glass(art, frame, frame.glasses.get(glass++), view, projection, far, flash, hasBeast ? animal : -1);
            }
        }

        ShaderInstance dust = FallShaders.dust;
        common(dust, view, projection, frame, flash);
        dust(art, 0.05F + frame.speed * 0.014F, 0.014F, 0.0F, 0.8F, 0.55F, new float[] {1.0F, 0.62F, 0.24F}, glow);
        if (frame.embers > 0.0F) {
            dust(art, 0.1F + frame.speed * 0.02F, 0.03F, 6.0F, frame.embers * 1.2F, 0.9F, new float[] {1.0F, 0.35F, 0.08F}, new float[] {1.0F, 0.75F, 0.3F});
        }
        if (frame.storm > 0.0F) {
            dust(art, 0.8F + frame.speed * 0.03F, 0.011F, 14.0F, frame.storm * 0.5F, 1.0F, new float[] {0.6F, 0.72F, 0.8F}, new float[] {0.9F, 1.0F, 1.0F});
        }

        // El resplandor sale de una copia chica: barato, y de paso más ancho.
        blur(art, scene, soft[0], 2.0F / width, 0.0F, 0.72F);
        blur(art, soft[0], soft[1], 0.0F, 4.0F / height, 0.0F);
        blur(art, soft[1], soft[0], 4.0F / width, 0.0F, 0.0F);
        blur(art, soft[0], soft[1], 0.0F, 4.0F / height, 0.0F);
        blur(art, soft[1], wide[0], 12.0F / width, 0.0F, 0.0F);
        blur(art, wide[0], wide[1], 0.0F, 12.0F / height, 0.0F);
        blur(art, wide[1], wide[0], 24.0F / width, 0.0F, 0.0F);
        blur(art, wide[0], wide[1], 0.0F, 24.0F / height, 0.0F);

        mc.getMainRenderTarget().bindWrite(true);
        ShaderInstance lens = FallShaders.lens;
        lens.setSampler("Sampler0", scene.getColorTextureId());
        lens.setSampler("Sampler1", soft[1].getColorTextureId());
        lens.setSampler("Sampler2", wide[1].getColorTextureId());
        set(lens, "Focus", 0.5F, 0.5F);
        set(lens, "Rush", frame.rush);
        set(lens, "Aberration", frame.aberration);
        set(lens, "Flash", flash);
        set(lens, "FlashTone", rgb(frame.flashColor));
        set(lens, "White", frame.white);
        set(lens, "Clock", frame.clock % 10.0F);
        set(lens, "Ratio", aspect);
        draw(lens, art.screen, Blend.NONE);

        VertexBuffer.unbind();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.activeTexture(0x84C0);
    }

    private void glass(FallArt art, Descent.Frame frame, Descent.Glass glass, Matrix4f view, Matrix4f projection, float[] far, float flash, int animal) {
        ShaderInstance shader = FallShaders.glass;
        common(shader, view, projection, frame, flash);
        int era = Math.max(glass.era, 0);
        shader.setSampler("Sampler0", art.photo(era, glass.photo));
        shader.setSampler("Sampler1", beasts.texture());
        shader.setSampler("Sampler2", behind.getColorTextureId());
        shader.setSampler("Sampler3", art.noise());
        set(shader, "ModelViewMat", glass.model);
        set(shader, "Rest", glass.restX(), glass.restY());
        set(shader, "Scale", glass.scale);
        set(shader, "Eye", glass.eye);
        set(shader, "Glow", rgb(Descent.glow(glass.era >= 0 ? glass.era : frame.era)));
        set(shader, "Far", far);
        set(shader, "Photo", PHOTO * 16.0F / 9.0F, PHOTO);
        set(shader, "Kind", glass.era >= 0 ? 1.0F : 0.0F);
        set(shader, "Crack", glass.crack);
        set(shader, "Rim", glass.rim);
        set(shader, "Alpha", glass.alpha);
        // Cada uno en el paisaje donde tiene piso: el Carnotaurus y la Meganeura, en el del vidrio grande; los otros dos, en los sueltos.
        boolean shown = animal >= 0 && glass.era == (animal < 2 ? 1 : 5) && glass.photo == new int[] {0, 1, 0, 2}[animal];
        if (shown) {
            FallBeasts.Kind kind = FallBeasts.Kind.values()[animal];
            float from = new float[] {1.7F, 2.9F, 7.7F, 9.0F}[animal];
            float x = kind.x + kind.heading() * (float) kind.pace * 20.0F * (frame.clock - from);
            float high = kind.tall;
            set(shader, "Beast", x - high * FallBeasts.RATIO / 2.0F, kind.y - high * 0.06F, kind.far, high);
        } else {
            set(shader, "Beast", 0.0F, 0.0F, 1.0F, 1.0F);
        }
        set(shader, "BeastLook", shown ? 1.0F : 0.0F, FallBeasts.RATIO, 0.0F, 0.0F);
        draw(shader, art.shapes.get(glass.shape), Blend.OVER);
    }

    private void mark(FallArt art, Descent.Frame frame, Descent.Mark mark, Matrix4f view, Matrix4f projection, float[] glow, float[] far) {
        // Los cubitos se tapan entre ellos.
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(0x0203);
        RenderSystem.depthMask(true);
        ShaderInstance shader = FallShaders.mark;
        common(shader, view, projection, frame, 0.0F);
        set(shader, "ModelViewMat", mark.model);
        set(shader, "Burst", mark.burst);
        set(shader, "Alpha", mark.alpha);
        set(shader, "Glow", glow);
        set(shader, "Far", far);
        draw(shader, art.texts.get(mark.text), Blend.OVER);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
    }

    private static void dust(FallArt art, float streak, float width, float drift, float alpha, float amount, float[] tone, float[] glow) {
        ShaderInstance shader = FallShaders.dust;
        set(shader, "Streak", streak);
        set(shader, "Width", width);
        set(shader, "Drift", drift);
        set(shader, "Alpha", alpha);
        set(shader, "Amount", amount);
        set(shader, "Tone", tone);
        set(shader, "Glow", glow);
        draw(shader, art.specks, Blend.ADD);
    }

    private static void blur(FallArt art, RenderTarget from, RenderTarget to, float x, float y, float threshold) {
        to.bindWrite(true);
        ShaderInstance shader = FallShaders.blur;
        shader.setSampler("Sampler0", from.getColorTextureId());
        set(shader, "Direction", x, y);
        set(shader, "Threshold", threshold);
        draw(shader, art.screen, Blend.NONE);
    }

    private static void common(ShaderInstance shader, Matrix4f view, Matrix4f projection, Descent.Frame frame, float flash) {
        shader.safeGetUniform("ViewMat").set(view);
        shader.safeGetUniform("ProjMat").set(projection);
        set(shader, "Camera", frame.camera);
        set(shader, "Clock", frame.clock);
        set(shader, "Flash", flash);
    }

    private enum Blend {
        NONE, OVER, ADD
    }

    private static void draw(ShaderInstance shader, VertexBuffer mesh, Blend blend) {
        shader.apply();
        // Después del shader, que al activarse pone su propia mezcla.
        if (blend == Blend.NONE) {
            RenderSystem.disableBlend();
        } else {
            RenderSystem.enableBlend();
            if (blend == Blend.ADD) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            } else {
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }
        }
        mesh.bind();
        mesh.draw();
        shader.clear();
    }

    private static void set(ShaderInstance shader, String name, float... values) {
        // Una matriz no entra por el mismo lugar que un vector.
        if (values.length == 16) {
            shader.safeGetUniform(name).set(new Matrix4f().set(values));
        } else if (values.length == 1) {
            shader.safeGetUniform(name).set(values[0]);
        } else if (values.length == 2) {
            shader.safeGetUniform(name).set(values[0], values[1]);
        } else if (values.length == 3) {
            shader.safeGetUniform(name).set(values[0], values[1], values[2]);
        } else {
            shader.safeGetUniform(name).set(values[0], values[1], values[2], values[3]);
        }
    }

    private static float[] rgb(int color) {
        return new float[] {(color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F};
    }

    private void copy(RenderTarget from, RenderTarget to) {
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, width, height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
    }

    private void resize(Window window) {
        if (scene != null && width == window.getWidth() && height == window.getHeight()) {
            return;
        }
        free();
        width = Math.max(window.getWidth(), 1);
        height = Math.max(window.getHeight(), 1);
        scene = target(1, true);
        behind = target(1, false);
        soft = new RenderTarget[] {target(4, false), target(4, false)};
        wide = new RenderTarget[] {target(12, false), target(12, false)};
    }

    private RenderTarget target(int part, boolean depth) {
        RenderTarget made = new TextureTarget(Math.max(width / part, 1), Math.max(height / part, 1), depth, Minecraft.ON_OSX);
        made.setFilterMode(GL11.GL_LINEAR);
        return made;
    }

    private void free() {
        if (scene != null) {
            scene.destroyBuffers();
            behind.destroyBuffers();
            for (int i = 0; i < 2; i++) {
                soft[i].destroyBuffers();
                wide[i].destroyBuffers();
            }
            scene = null;
        }
    }

    void close() {
        free();
        beasts.close();
    }
}
