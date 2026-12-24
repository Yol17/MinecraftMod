package io.github.yol17.finalera.client;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** El túnel del tiempo, visto por los ventanales mientras la máquina va de una época a otra. */
final class TunnelView {
    private static final int RINGS = 15;

    static boolean isOpen() {
        TimeMachineBlockEntity machine = TravelEffects.aboard();
        return machine != null && machine.isInTransit();
    }

    static void paint(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || !isOpen()) {
            return;
        }
        float t = Minecraft.getInstance().level.getGameTime() % 24000L + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        SkyPainter sky = new SkyPainter(event.getModelViewMatrix());
        sky.dome(0x120A1C, 0x0B0710, 1.0F);
        sky.shine();
        sky.glow(-90.0F, 4.0F, 34.0F, 0x7A4A9C, 0.5F);
        for (int i = 0; i < RINGS; i++) {
            // Cada aro nace en el fondo y se acerca.
            float near = Mth.frac(i / (float) RINGS + t * 0.012F);
            float radius = 2.0F + 76.0F * (float) Math.pow(near, 1.9);
            int color = SkyPainter.mix(0xFFB246, 0xB070E0, i % 3 / 2.0F);
            sky.ring(-90.0F + 5.0F * Mth.sin(t * 0.03F) * (1.0F - near), 4.0F, radius, 1.2F + 5.0F * near, color, Math.min(1.0F, near * 2.2F) * 0.9F, i + t * 0.04F);
        }
        for (int i = 0; i < 40; i++) {
            float angle = i * 2.39996F;
            float near = Mth.frac(i * 0.618F + t * 0.017F);
            float reach = 3.0F + 70.0F * near * near;
            sky.trail(-90.0F + Mth.cos(angle) * reach * 1.15F, 4.0F + Mth.sin(angle) * reach * 1.15F, -90.0F + Mth.cos(angle) * reach, 4.0F + Mth.sin(angle) * reach,
                    0.2F + near * 0.5F, 0xFFE6BE, 0xFFC070, near);
        }
        sky.done();
    }

    /** Los años que pasan, arriba y en grande. */
    static void caption(RenderGuiEvent.Post event) {
        if (!isOpen()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        TimeMachineBlockEntity machine = TravelEffects.aboard();
        GuiGraphics graphics = event.getGuiGraphics();
        int to = machine.here() == null ? 0 : machine.here().millions;
        float progress = Mth.clamp((TimeMachineBlockEntity.TRANSIT_TICKS - machine.transit()) / (TimeMachineBlockEntity.TRANSIT_TICKS - 20.0F), 0.0F, 1.0F);
        int years = Math.round(Mth.lerp((float) Mth.smoothstep(progress), machine.leaving(), to));
        graphics.fill(0, 0, graphics.guiWidth(), 46, 0x90000000);
        graphics.pose().pushPose();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, 8.0F, 0.0F);
        graphics.pose().scale(2.5F, 2.5F, 1.0F);
        graphics.drawCenteredString(mc.font, String.valueOf(years), 0, 0, 0xFFFFE2A0);
        graphics.pose().popPose();
        graphics.drawCenteredString(mc.font, Component.translatable(years == 0 ? "screen.finalera.present" : "screen.finalera.years_ago"), graphics.guiWidth() / 2, 32, 0xFFE8DCC8);
    }

    private TunnelView() {
    }
}
