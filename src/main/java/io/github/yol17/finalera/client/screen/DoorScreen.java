package io.github.yol17.finalera.client.screen;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;

/** Cruzar la puerta del amonite: un velo claro hasta que aparece el otro lado. */
public class DoorScreen extends ReceivingLevelScreen {
    public DoorScreen(BooleanSupplier received, Reason reason) {
        super(received, reason);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, height, 0xFFFBEBDD, 0xFFE2C6E6);
    }
}
