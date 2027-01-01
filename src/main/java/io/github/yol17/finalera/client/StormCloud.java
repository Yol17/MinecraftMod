package io.github.yol17.finalera.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.network.RuinPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * La tormenta quieta sobre la ruina: la nube, los rayos y la luz de noche. Se dibuja y nada más, así que no prende fuego ni lastima, y se ve
 * también desde donde el terreno todavía no está cargado.
 */
public final class StormCloud {
    private static final int HEIGHT = 58;
    private static final int EVERY = 130;
    private static final List<float[]> PUFFS = new ArrayList<>();
    private static RuinPayload ruin;
    private static long thundered = -1L;

    static {
        // Tres pisos de cajas: el de abajo, ancho y parejo; arriba, más chicas y más altas.
        Random random = new Random(41L);
        for (int i = 0; i < 120; i++) {
            int floor = i < 66 ? 0 : i < 102 ? 1 : 2;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double far = Math.sqrt(random.nextDouble()) * new double[] {42.0, 29.0, 16.0}[floor];
            float wide = 6.0F + random.nextFloat() * 7.0F - floor;
            float deep = 6.0F + random.nextFloat() * 7.0F - floor;
            float tall = 4.0F + random.nextFloat() * 3.0F + floor;
            float x = Math.round(Math.cos(angle) * far);
            float z = Math.round(Math.sin(angle) * far * 0.8);
            float y = floor * 4.5F + Math.round(random.nextFloat() * 2.0F);
            PUFFS.add(new float[] {x - wide, y, z - deep, x + wide, y + tall, z + deep});
        }
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(StormCloud::paint);
        gameBus.addListener(StormCloud::tick);
        gameBus.addListener(StormCloud::leave);
    }

    public static void receive(RuinPayload payload) {
        ruin = payload;
    }

    private static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        ruin = null;
        io.github.yol17.finalera.client.fall.FallArt.release();
    }

    /** Este jugador todavía no cayó nunca. */
    static boolean isFresh() {
        return ruin != null && ruin.fresh();
    }

    /** Está cayendo un rayo en este momento. */
    public static boolean isStriking() {
        Minecraft mc = Minecraft.getInstance();
        long time = mc.level == null ? 0L : mc.level.getGameTime();
        float since = bolt(time % EVERY, time / EVERY);
        return ruin != null && since >= 6.0F && since < 9.0F;
    }

    /** El medio de la concha, que está detrás de la boca. */
    private static Vec3 middle() {
        return Vec3.atBottomCenterOf(ruin.place().offset(-9, 0, 0));
    }

    /** Todos ven el mismo rayo: sale de la hora del mundo. Devuelve cuántos ticks lleva, o menos uno. */
    private static float bolt(float time, long slot) {
        Random random = new Random(slot * 31337L + 5L);
        float start = 10 + random.nextInt(EVERY - 30);
        float since = time - start;
        return random.nextInt(5) < 3 && since >= 0.0F && since < 11.0F ? since : -1.0F;
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (ruin == null || mc.level == null || mc.player == null || mc.level.dimension() != Level.OVERWORLD || mc.isPaused()) {
            return;
        }
        long time = mc.level.getGameTime();
        long slot = time / EVERY;
        if (slot != thundered && bolt(time % EVERY, slot) >= 0.0F) {
            thundered = slot;
            Vec3 spot = middle().add(0.0, 20.0, 0.0);
            double distance = mc.player.position().distanceTo(spot);
            if (distance < 260.0) {
                // De lejos, el trueno llega bajito desde ese lado.
                Vec3 near = mc.player.position().add(spot.subtract(mc.player.position()).normalize().scale(Math.min(distance, 12.0)));
                mc.level.playLocalSound(near.x, near.y, near.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, (float) (1.0 - distance / 280.0) * 0.9F, 0.75F, false);
            }
        }
    }

    private static void paint(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || ruin == null || mc.level == null || mc.level.dimension() != Level.OVERWORLD) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        Vec3 way = middle().subtract(eye);
        double distance = way.horizontalDistance();
        if (distance > 1400.0) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time = mc.level.getGameTime() % 24000L + partial;
        long ticks = mc.level.getGameTime();
        long slot = ticks / EVERY;
        float since = bolt(ticks % EVERY + partial, slot);
        float day = Mth.clamp(Mth.cos(mc.level.getTimeOfDay(partial) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
        // A esta altura el juego ya giró la cámara: alcanza con ubicarla.
        // Más allá de lo que se dibuja, se la acerca y se la achica en la misma proporción: se ve igual.
        double limit = Math.max(48.0, mc.options.getEffectiveRenderDistance() * 16.0 * 1.6);
        float scale = (float) Math.min(1.0, limit / Math.max(1.0, way.length()));
        Matrix4f pose = new Matrix4f().scale(scale).translate((float) way.x, (float) way.y, (float) way.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        cloud(pose, day, since >= 0.0F ? (flickers(since) ? 0.15F : 1.0F - since / 14.0F) : 0.0F, time);
        RenderSystem.depthMask(false);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        if (day < 0.8F) {
            beam(pose, (0.8F - day) * 0.46F * (0.9F + 0.1F * Mth.sin(time * 0.06F)));
        }
        if (since >= 0.0F && !flickers(since)) {
            strike(pose, new Random(slot * 977L), way, 1.0F - since / 12.0F);
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    /** A mitad de camino se corta un instante, como los de verdad. */
    private static boolean flickers(float since) {
        return since > 2.6F && since < 3.8F;
    }

    private static int gray(float light, float flash, float shade) {
        float base = (0.045F + 0.135F * light) * shade;
        return FastColor.ARGB32.color(255, (int) (Math.min(1.0F, base * 0.94F + flash * 0.62F * shade) * 255.0F), (int) (Math.min(1.0F, base + flash * 0.66F * shade) * 255.0F),
                (int) (Math.min(1.0F, base * 1.16F + 0.015F + flash * 0.78F * shade) * 255.0F));
    }

    private static void cloud(Matrix4f pose, float day, float flash, float time) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < PUFFS.size(); i++) {
            float[] box = PUFFS.get(i);
            float sway = Mth.sin(time * 0.008F + i) * 0.4F;
            float y0 = HEIGHT + box[1] + sway;
            float y1 = HEIGHT + box[4] + sway;
            float high = 0.72F + (box[1] / 14.0F) * 0.5F;
            int top = gray(day, flash * 0.6F, high * 1.25F);
            int side = gray(day, flash * 0.8F, high);
            int dark = gray(day, flash * 0.8F, high * 0.82F);
            int under = gray(day, flash, 0.5F);
            quad(buffer, pose, top, box[0], y1, box[2], box[0], y1, box[5], box[3], y1, box[5], box[3], y1, box[2]);
            quad(buffer, pose, under, box[0], y0, box[5], box[0], y0, box[2], box[3], y0, box[2], box[3], y0, box[5]);
            quad(buffer, pose, side, box[0], y1, box[5], box[0], y0, box[5], box[3], y0, box[5], box[3], y1, box[5]);
            quad(buffer, pose, side, box[3], y1, box[2], box[3], y0, box[2], box[0], y0, box[2], box[0], y1, box[2]);
            quad(buffer, pose, dark, box[3], y1, box[5], box[3], y0, box[5], box[3], y0, box[2], box[3], y1, box[2]);
            quad(buffer, pose, dark, box[0], y1, box[2], box[0], y0, box[2], box[0], y0, box[5], box[0], y1, box[5]);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void quad(BufferBuilder buffer, Matrix4f pose, int color, float... points) {
        for (int i = 0; i < 12; i += 3) {
            buffer.addVertex(pose, points[i], points[i + 1], points[i + 2]).setColor(color);
        }
    }

    /** La luz ámbar que sube de la boca, solo de noche. */
    private static void beam(Matrix4f pose, float strength) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ring = 0; ring < 3; ring++) {
            float wide = 1.2F + ring * 1.7F;
            int low = FastColor.ARGB32.color((int) (strength * (150 - ring * 45)), 0xFFA62E);
            int high = FastColor.ARGB32.color(0, 0xFF8A1C);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.PI / 4.0F;
                float x = Mth.cos(a) * wide;
                float z = Mth.sin(a) * wide;
                float mouth = 6.0F;
                buffer.addVertex(pose, mouth - x, 1.0F, -z).setColor(low);
                buffer.addVertex(pose, mouth + x, 1.0F, z).setColor(low);
                buffer.addVertex(pose, mouth + x * 2.4F, HEIGHT + 2.0F, z * 2.4F).setColor(high);
                buffer.addVertex(pose, mouth - x * 2.4F, HEIGHT + 2.0F, -z * 2.4F).setColor(high);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    /** Un rayo quebrado, de la nube a la concha, con dos ramas. */
    private static void strike(Matrix4f pose, Random random, Vec3 way, float strength) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        // De frente al que mira.
        float length = (float) Math.max(0.01, way.horizontalDistance());
        float acrossX = (float) -way.z / length;
        float acrossZ = (float) way.x / length;
        float x = random.nextFloat() * 24.0F - 12.0F;
        float z = random.nextFloat() * 18.0F - 9.0F;
        float endX = random.nextFloat() * 14.0F - 9.0F;
        float endZ = random.nextFloat() * 8.0F - 4.0F;
        float y = HEIGHT + 2.0F;
        int steps = 9;
        for (int i = 1; i <= steps; i++) {
            float k = i / (float) steps;
            float nextX = i == steps ? endX : Mth.lerp(k, x, endX) + (random.nextFloat() - 0.5F) * 9.0F;
            float nextZ = i == steps ? endZ : Mth.lerp(k, z, endZ) + (random.nextFloat() - 0.5F) * 9.0F;
            float nextY = Mth.lerp(k, HEIGHT + 2.0F, 9.0F);
            segment(buffer, pose, x, y, z, nextX, nextY, nextZ, acrossX, acrossZ, strength, 1.0F);
            if (i == 3 || i == 6) {
                segment(buffer, pose, nextX, nextY, nextZ, nextX + (random.nextFloat() - 0.5F) * 22.0F, nextY - 9.0F, nextZ + (random.nextFloat() - 0.5F) * 22.0F, acrossX, acrossZ, strength * 0.7F, 0.5F);
            }
            x = nextX;
            y = nextY;
            z = nextZ;
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void segment(BufferBuilder buffer, Matrix4f pose, float x0, float y0, float z0, float x1, float y1, float z1, float acrossX, float acrossZ, float strength, float size) {
        float[] widths = {0.22F, 0.9F};
        int[] tones = {0xF4F6FF, 0x6E9CFF};
        for (int i = 0; i < 2; i++) {
            float w = widths[i] * size;
            int color = FastColor.ARGB32.color((int) (strength * (i == 0 ? 255 : 90)), tones[i]);
            buffer.addVertex(pose, x0 - acrossX * w, y0, z0 - acrossZ * w).setColor(color);
            buffer.addVertex(pose, x0 + acrossX * w, y0, z0 + acrossZ * w).setColor(color);
            buffer.addVertex(pose, x1 + acrossX * w, y1, z1 + acrossZ * w).setColor(color);
            buffer.addVertex(pose, x1 - acrossX * w, y1, z1 - acrossZ * w).setColor(color);
        }
    }

    private StormCloud() {
    }
}
