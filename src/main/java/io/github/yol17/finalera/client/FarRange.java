package io.github.yol17.finalera.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.ReliefPayload;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ReliefTerrain;
import io.github.yol17.finalera.world.relief.Relief;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** La cordillera a lo lejos. Está mucho más allá de lo que el juego carga, así que se la dibuja como una sombra entre la niebla, con su forma de verdad. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class FarRange {
    private static final int TURNS = 180;
    /** De lejos a cerca, en bloques. Cada franja más cercana se pinta encima, un poco más oscura. */
    private static final double[][] BANDS = {{1500, 2400}, {950, 1500}, {560, 950}, {300, 560}};
    private static final float[] SHADE = {0.16F, 0.25F, 0.34F, 0.42F};

    private static volatile CompletableFuture<Relief> relief;
    private static boolean dry;
    private static ClientLevel where;
    /** Si el agua ya se dibujó sabiendo dónde está el mar. */
    private static boolean painted;

    /** El relieve de alrededor, o nulo si todavía no se sabe. Lo leen también los hilos que arman los chunks. */
    static Relief around(ClientLevel level) {
        CompletableFuture<Relief> known = relief;
        return known == null || level != where || !known.isDone() || known.isCompletedExceptionally() ? null : known.join();
    }
    /** Por franja y por dirección: la pendiente de lo más alto que se ve. */
    private static float[][] now;
    private static CompletableFuture<float[][]> next;
    private static Vec3 measured = Vec3.ZERO;

    @EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            ReliefPayload.listener = payload -> {
                if (relief == null || where != Minecraft.getInstance().level) {
                    where = Minecraft.getInstance().level;
                    dry = payload.dry();
                    relief = ReliefTerrain.prepare(dry ? Era.QUEMADO : Era.PANTANO, payload.seed(), payload.first());
                    painted = false;
                    now = null;
                    next = null;
                }
            };
        }

        private Setup() {
        }
    }

    private static float[][] measure(Relief relief, Vec3 eye) {
        float[][] all = new float[BANDS.length][TURNS];
        for (int band = 0; band < BANDS.length; band++) {
            for (int turn = 0; turn < TURNS; turn++) {
                double angle = turn * Math.PI * 2.0 / TURNS;
                double most = -1.0;
                for (double far = BANDS[band][0]; far < BANDS[band][1]; far += 24.0) {
                    double height = relief.far(eye.x + Math.cos(angle) * far, eye.z + Math.sin(angle) * far);
                    most = Math.max(most, (height - eye.y) / far);
                }
                all[band][turn] = (float) most;
            }
        }
        return all;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || relief == null || mc.level != where || mc.level == null || !relief.isDone() || relief.isCompletedExceptionally()) {
            return;
        }
        if (!painted) {
            painted = true;
            mc.execute(mc.levelRenderer::allChanged);
        }
        Vec3 eye = event.getCamera().getPosition();
        if (next != null && next.isDone()) {
            now = next.join();
            next = null;
        }
        if (next == null && (now == null || measured.distanceToSqr(eye) > 20.0 * 20.0)) {
            measured = eye;
            Relief map = relief.join();
            next = CompletableFuture.supplyAsync(() -> measure(map, eye));
        }
        if (now == null) {
            return;
        }
        float[] fog = RenderSystem.getShaderFogColor();
        Matrix4f pose = event.getModelViewMatrix();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        // La lluvia cierra el horizonte.
        float clear = 1.0F - 0.75F * mc.level.getRainLevel(1.0F);
        for (int band = 0; band < BANDS.length; band++) {
            float deep = SHADE[band];
            float r = Mth.lerp(deep, fog[0], fog[0] * 0.30F);
            float g = Mth.lerp(deep, fog[1], fog[1] * 0.42F);
            float b = Mth.lerp(deep, fog[2], fog[2] * 0.52F);
            BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            for (int turn = 0; turn <= TURNS; turn++) {
                double angle = turn * Math.PI * 2.0 / TURNS;
                float x = (float) Math.cos(angle) * 100.0F;
                float z = (float) Math.sin(angle) * 100.0F;
                float top = Math.max(-0.01F, now[band][turn % TURNS]) * 100.0F;
                // Solo la montaña: lo bajo se pierde en la niebla.
                float show = clear * Mth.clamp((top - 0.6F) / 2.2F, 0.0F, 1.0F);
                buffer.addVertex(pose, x, top, z).setColor(r, g, b, show);
                buffer.addVertex(pose, x, -1.0F, z).setColor(fog[0], fog[1], fog[2], show);
            }
            MeshData mesh = buffer.build();
            if (mesh != null) {
                BufferUploader.drawWithShader(mesh);
            }
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private FarRange() {
    }
}
