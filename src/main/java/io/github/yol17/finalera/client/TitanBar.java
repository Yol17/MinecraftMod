package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/** La barra de vida de los titanes: la mitad derecha son las costras, una por una; la izquierda, lo que brilla debajo. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class TitanBar {
    private static final int WIDTH = 220;
    private static final int HEIGHT = 9;

    @SubscribeEvent
    public static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        if (!(event.getBossEvent().getName().getContents() instanceof TranslatableContents name) || !name.getKey().startsWith("boss.finalera.") || name.getArgs().length < 3) {
            return;
        }
        event.setCanceled(true);
        event.setIncrement(28);
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int crusts = number(name.getArgs()[0]);
        int all = number(name.getArgs()[1]);
        int phase = number(name.getArgs()[2]);
        int left = (graphics.guiWidth() - WIDTH) / 2;
        int top = event.getY();
        graphics.drawCenteredString(font, event.getBossEvent().getName(), graphics.guiWidth() / 2, top - 9, 0xFFD9A0);
        graphics.fill(left - 2, top + 1, left + WIDTH + 2, top + HEIGHT + 5, 0xFF1A1012);
        graphics.fill(left - 1, top + 2, left + WIDTH + 1, top + HEIGHT + 4, 0xFF4A3830);
        graphics.fill(left, top + 3, left + WIDTH, top + HEIGHT + 3, 0xFF22161A);
        int full = Math.round(WIDTH * event.getBossEvent().getProgress());
        int half = all == 0 ? WIDTH : WIDTH / 2;
        graphics.fillGradient(left, top + 3, left + Math.min(full, half), top + HEIGHT + 3, all == 0 ? 0xFFB6C060 : phase == 3 ? 0xFFFFD660 : 0xFFB05A20, all == 0 ? 0xFF5A5A2A : phase == 3 ? 0xFFE0561C : 0xFF6A2A14);
        for (int i = 1; all == 0 && i <= 2; i++) {
            graphics.fill(left + WIDTH * i / 3, top + 3, left + WIDTH * i / 3 + 1, top + HEIGHT + 3, 0xFF1A1012);
        }
        for (int i = 0; i < all; i++) {
            int from = left + half + i * half / all + 1;
            int to = left + half + (i + 1) * half / all;
            if (i < crusts) {
                graphics.fillGradient(from, top + 3, to, top + HEIGHT + 3, 0xFF8A8078, 0xFF3A3236);
            } else {
                graphics.fill(from, top + 3, to, top + HEIGHT + 3, 0xFF2C1A1A);
            }
        }
        for (int i = 1; i <= 3; i++) {
            int at = graphics.guiWidth() / 2 - 14 + (i - 1) * 11;
            graphics.fill(at, top + HEIGHT + 7, at + 6, top + HEIGHT + 10, i <= phase ? 0xFFFFB040 : 0xFF4A3830);
        }
    }

    private static int number(Object arg) {
        try {
            return Integer.parseInt(arg instanceof Component text ? text.getString() : String.valueOf(arg));
        } catch (NumberFormatException wrong) {
            return 0;
        }
    }

    private TitanBar() {
    }
}
