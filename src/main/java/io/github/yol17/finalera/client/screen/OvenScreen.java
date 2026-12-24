package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.block.entity.HotStoneOvenBlockEntity;
import io.github.yol17.finalera.menu.OvenMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class OvenScreen extends AbstractContainerScreen<OvenMenu> {
    public OvenScreen(OvenMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 166;
        inventoryLabelY = 73;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panels.draw(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
        for (int mouth = 0; mouth < HotStoneOvenBlockEntity.MOUTHS; mouth++) {
            // Una piedra que se va poniendo al rojo de arriba hacia abajo.
            int x = leftPos + 24 + mouth * 24;
            int y = topPos + 38;
            graphics.fill(x, y, x + 8, y + 12, 0xFF5C4A3C);
            graphics.fillGradient(x, y, x + 8, y + menu.progress(mouth) * 12 / 100, 0xFFFFC050, 0xFFE8581C);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
