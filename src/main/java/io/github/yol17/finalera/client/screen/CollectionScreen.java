package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.ship.Gallery;
import io.github.yol17.finalera.ship.Interior;
import java.util.List;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Las colecciones de la galería: lo que ya está en una vitrina se ve entero; lo que falta, apagado. */
public class CollectionScreen extends Screen {
    private static final int WIDTH = 236;
    private static final int HEIGHT = 190;
    private final BlockPos board;

    public CollectionScreen(BlockPos board) {
        super(Component.translatable("room.finalera.gallery"));
        this.board = board;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left - 2, top - 2, left + WIDTH + 2, top + HEIGHT + 2, 0xFFB4703C);
        graphics.fillGradient(left, top, left + WIDTH, top + HEIGHT, 0xF0241C2C, 0xF0140F1A);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        int y = (height - HEIGHT) / 2 + 10;
        graphics.drawCenteredString(font, title, width / 2, y, 0xFFFFBE50);
        y += 18;
        Set<Item> shown = Gallery.shown(minecraft.level, Interior.centerOf(board));
        ItemStack over = ItemStack.EMPTY;
        for (Gallery.Collection collection : Gallery.Collection.values()) {
            List<Item> items = collection.items();
            long have = items.stream().filter(shown::contains).count();
            graphics.drawString(font, collection.title(), left + 12, y, 0xFFF4EBDD);
            String count = have + "/" + collection.size();
            graphics.drawString(font, count, left + WIDTH - 12 - font.width(count), y, collection.isComplete(shown) ? 0xFF8FCB6A : 0xFFFFE2A0);
            y += 12;
            if (items.isEmpty()) {
                graphics.drawString(font, Component.translatable("screen.finalera.collection_later"), left + 12, y + 4, 0xFFA89C90);
            }
            for (int i = 0; i < items.size(); i++) {
                int x = left + 12 + i * 21;
                ItemStack stack = new ItemStack(items.get(i));
                graphics.renderItem(stack, x, y);
                if (!shown.contains(items.get(i))) {
                    graphics.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), x - 1, y - 1, x + 17, y + 17, 0xC0201826);
                }
                if (mouseX >= x && mouseX < x + 17 && mouseY >= y && mouseY < y + 17) {
                    over = stack;
                }
            }
            y += 34;
        }
        if (!over.isEmpty()) {
            graphics.renderTooltip(font, over, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
