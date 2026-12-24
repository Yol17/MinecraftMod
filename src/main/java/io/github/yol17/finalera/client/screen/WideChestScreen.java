package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.menu.WideChestMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class WideChestScreen extends AbstractContainerScreen<WideChestMenu> {
    public WideChestScreen(WideChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WideChestMenu.COLUMNS * 18 + 14;
        imageHeight = 222;
        inventoryLabelX = 89;
        inventoryLabelY = 129;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panels.draw(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
