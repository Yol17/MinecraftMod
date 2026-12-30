package io.github.yol17.finalera.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.TravelEffects;
import io.github.yol17.finalera.world.Era;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** El viaje: un túnel de aros y los años que pasan. Tapa la carga de la época nueva y dura un mínimo aunque ya esté lista. */
public class TimeTunnelScreen extends ReceivingLevelScreen {
    private static final int RINGS = 16;
    private static final int SIDES = 40;
    private static final int STREAKS = 90;
    private static final int LIMIT = 1200;
    private final BooleanSupplier received;
    private final int from;
    private final int to;
    /** Iba a los 125 y se pasó de largo. */
    private final boolean crash;
    /** Por la grieta de la ruina: se cae sin control, pero nadie había elegido un destino. */
    private final boolean fall;
    private final int length;
    private int ticks;

    public TimeTunnelScreen(BooleanSupplier received, Reason reason, int from, int to) {
        super(received, reason);
        this.received = received;
        this.from = from;
        this.to = to;
        this.crash = from == 0 && to == Era.PANTANO.millions && TravelEffects.takeAccident();
        this.fall = !crash && from == 0 && to == Era.PANTANO.millions && TravelEffects.takeFall();
        this.length = crash ? 150 : fall ? 130 : 80;
    }

    @Override
    protected void init() {
        super.init();
        if (ticks == 0) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PORTAL_TRAVEL, crash ? 0.7F : 1.1F, 0.35F));
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (crash && ticks == length * 45 / 100) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 0.6F, 1.0F));
        }
        if (ticks >= length && received.getAsBoolean() || ticks > LIMIT) {
            onClose();
            TravelEffects.arrive(crash || fall);
        }
    }

    /** Los años que marca el reloj en ese momento del viaje. */
    private int years(float progress) {
        if (fall) {
            return Math.round(to * (float) Math.pow(progress, 1.8));
        }
        if (!crash) {
            return Math.round(Mth.lerp((float) Mth.smoothstep(progress), from, to));
        }
        int planned = TimeMachineBlockEntity.FIRST_TARGET.millions;
        if (progress < 0.45F) {
            return Math.round(planned * (1.0F - (float) Math.pow(1.0 - progress / 0.45, 3.0)));
        }
        return Math.round(Mth.lerp((float) Math.pow((progress - 0.45) / 0.55, 1.6), planned, to));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float t = ticks + partialTick;
        float progress = Mth.clamp(t / length, 0.0F, 1.0F);
        boolean wild = crash && progress > 0.45F || fall && progress > 0.2F;
        graphics.fill(0, 0, width, height, 0xFF0B0710);
        graphics.flush();
        float comfort = minecraft.options.screenEffectScale().get().floatValue();
        float jolt = wild ? 6.0F * comfort : 0.0F;
        float centerX = width / 2.0F + (float) Math.sin(t * 0.05) * 14.0F * comfort + (float) Math.sin(t * 2.1) * jolt;
        float centerY = height / 2.0F + (float) Math.cos(t * 0.07) * 9.0F * comfort + (float) Math.sin(t * 2.7) * jolt;
        float speed = (wild ? 0.022F : 0.011F) * (0.3F + 0.7F * comfort);
        Matrix4f pose = graphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        float reach = (float) Math.hypot(width, height) * 0.62F;
        streaks(pose, centerX, centerY, reach, t * speed * 1.7F, wild);
        for (int i = 0; i < RINGS; i++) {
            // Cada aro nace en el fondo y se acerca, cada vez más rápido.
            float near = Mth.frac((float) i / RINGS + t * speed);
            ring(pose, centerX, centerY, reach * (float) Math.pow(near, 2.4), near, i, t, wild);
        }
        RenderSystem.enableCull();
        RenderSystem.disableBlend();

        int years = years(progress);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2.0F + (wild ? (float) Math.sin(t * 3.1) * 1.5F * comfort : 0.0F), height / 2.0F - 14.0F, 0.0F);
        graphics.pose().scale(4.0F, 4.0F, 1.0F);
        graphics.drawCenteredString(font, String.valueOf(years), 0, -4, wild ? 0xFFFF7A50 : 0xFFFFE2A0);
        graphics.pose().popPose();
        graphics.drawCenteredString(font, Component.translatable(years == 0 ? "screen.finalera.present" : "screen.finalera.years_ago"), width / 2, height / 2 + 12, 0xFFE8DCC8);
        if (crash) {
            Component line = wild ? Component.translatable("screen.finalera.overshoot") : Component.translatable("screen.finalera.destination", TimeMachineBlockEntity.FIRST_TARGET.millions);
            graphics.drawCenteredString(font, line, width / 2, height / 2 + 32, wild ? 0xFFFF7A50 : 0xFFA89C90);
        }
        // Entra desde blanco y sale a blanco: así se une con el destello de la llegada.
        float white = Math.max(1.0F - t / 8.0F, ticks >= length ? 0.0F : (t - length + 10.0F) / 10.0F);
        if (white > 0.0F) {
            graphics.fill(0, 0, width, height, (int) (Mth.clamp(white, 0.0F, 1.0F) * 255.0F) << 24 | 0xFFF4DC);
        }
    }

    private static int color(float near, int i, boolean wild) {
        float mix = i % 3 / 2.0F;
        int alpha = (int) (Mth.clamp(near * 1.8F, 0.0F, 1.0F) * 235.0F);
        return wild ? FastColor.ARGB32.color(alpha, 255, (int) Mth.lerp(mix, 150, 60), (int) Mth.lerp(mix, 60, 90))
                : FastColor.ARGB32.color(alpha, (int) Mth.lerp(mix, 255, 130), (int) Mth.lerp(mix, 178, 80), (int) Mth.lerp(mix, 70, 190));
    }

    private static void ring(Matrix4f pose, float x, float y, float radius, float near, int i, float t, boolean wild) {
        if (radius < 1.0F) {
            return;
        }
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        float thick = 1.0F + radius * 0.07F;
        // Cada aro está inclinado distinto y gira, como los de la máquina.
        float squash = 0.86F + 0.12F * Mth.sin(i * 2.4F + t * 0.04F);
        float turn = i * 0.9F + t * (i % 2 == 0 ? 0.03F : -0.03F);
        int inner = color(near, i, wild);
        int outer = FastColor.ARGB32.color(0, inner);
        for (int side = 0; side <= SIDES; side++) {
            float angle = side * Mth.TWO_PI / SIDES;
            for (int edge = 0; edge < 2; edge++) {
                float r = radius + (edge == 0 ? 0.0F : thick);
                float px = Mth.cos(angle) * r;
                float py = Mth.sin(angle) * r * squash;
                buffer.addVertex(pose, x + px * Mth.cos(turn) - py * Mth.sin(turn), y + px * Mth.sin(turn) + py * Mth.cos(turn), 0.0F).setColor(edge == 0 ? inner : outer);
            }
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void streaks(Matrix4f pose, float x, float y, float reach, float shift, boolean wild) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < STREAKS; i++) {
            // Números repartidos sin azar: la misma chispa siempre va por el mismo lado.
            float angle = i * 2.39996F;
            float near = Mth.frac(i * 0.618F + shift * (0.6F + i % 5 * 0.15F));
            float start = reach * (float) Math.pow(near, 2.2);
            float end = start * (wild ? 1.5F : 1.25F) + 2.0F;
            float width = 0.4F + near * 1.6F;
            float cos = Mth.cos(angle);
            float sin = Mth.sin(angle);
            int tail = FastColor.ARGB32.color(0, 255, 220, 170);
            int head = FastColor.ARGB32.color((int) (near * 200.0F), 255, 230, 190);
            buffer.addVertex(pose, x + cos * start, y + sin * start, 0.0F).setColor(tail);
            buffer.addVertex(pose, x + cos * end - sin * width, y + sin * end + cos * width, 0.0F).setColor(head);
            buffer.addVertex(pose, x + cos * end + sin * width, y + sin * end - cos * width, 0.0F).setColor(head);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
