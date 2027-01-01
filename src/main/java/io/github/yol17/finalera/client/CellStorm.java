package io.github.yol17.finalera.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.network.CellStormPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** La nube negra y quieta sobre el cerro donde se cargan las celdas, y lo que se oscurece al acercarse. */
public final class CellStorm {
    /** La nube se dibuja sobre ese alto contado desde la punta del cerro. */
    private static final int LOWER = 22;
    private static CellStormPayload storm;
    private static Object world;
    private static float dark;
    private static float darkBefore;

    public static void register(IEventBus gameBus) {
        CellStormPayload.listener = payload -> {
            storm = payload.here() ? payload : null;
            world = Minecraft.getInstance().level;
        };
        gameBus.addListener(CellStorm::tick);
        gameBus.addListener(CellStorm::paint);
        gameBus.addListener(CellStorm::leave);
    }

    private static void leave(ClientPlayerNetworkEvent.LoggingOut event) {
        storm = null;
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        darkBefore = dark;
        dark = Mth.clamp(dark + (storm != null && storm.awake() && world == mc.level ? 1.0F : -1.0F) / 45.0F, 0.0F, 1.0F);
    }

    private static void paint(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        if (storm != null && world == mc.level) {
            Vec3 way = Vec3.atBottomCenterOf(storm.place()).subtract(0.0, LOWER, 0.0).subtract(event.getCamera().getPosition());
            if (way.horizontalDistance() < 1400.0) {
                RenderSystem.enableDepthTest();
                float day = Mth.clamp(Mth.cos(mc.level.getTimeOfDay(partial) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
                double limit = Math.max(48.0, mc.options.getEffectiveRenderDistance() * 16.0 * 1.6);
                float scale = (float) Math.min(1.0, limit / Math.max(1.0, way.length()));
                // Sin reloj: no se mueve.
                StormCloud.cloud(new Matrix4f().scale(scale).translate((float) way.x, (float) way.y, (float) way.z), day * 0.35F, 0.0F, 0.0F);
            }
        }
        float shade = Mth.lerp(partial, darkBefore, dark);
        if (shade > 0.0F) {
            veil(shade);
        }
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Un velo alrededor de la cámara: oscurece por igual el cielo y el suelo. */
    private static void veil(float shade) {
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        int color = FastColor.ARGB32.color((int) (shade * 104.0F), 0x0A0E16);
        Matrix4f pose = new Matrix4f();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = 1.0F;
        float[][] faces = {{-r, -r, -r, r, -r, -r, r, r, -r, -r, r, -r}, {-r, -r, r, r, -r, r, r, r, r, -r, r, r}, {-r, -r, -r, -r, -r, r, -r, r, r, -r, r, -r},
                {r, -r, -r, r, -r, r, r, r, r, r, r, -r}, {-r, -r, -r, r, -r, -r, r, -r, r, -r, -r, r}, {-r, r, -r, r, r, -r, r, r, r, -r, r, r}};
        for (float[] face : faces) {
            for (int i = 0; i < 12; i += 3) {
                buffer.addVertex(pose, face[i], face[i + 1], face[i + 2]).setColor(color);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.depthMask(true);
    }

    private CellStorm() {
    }
}
