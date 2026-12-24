package io.github.yol17.finalera.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/** El fondo de las ventanas de cofres y hornos, dibujado a mano para que pueda tener cualquier tamaño. */
final class Panels {
    static void draw(GuiGraphics graphics, AbstractContainerMenu menu, int left, int top, int width, int height) {
        graphics.fill(left, top + 1, left + width, top + height - 1, 0xFF20160F);
        graphics.fill(left + 1, top, left + width - 1, top + height, 0xFF20160F);
        graphics.fill(left + 1, top + 1, left + width - 1, top + height - 1, 0xFFF6E9D2);
        graphics.fill(left + 3, top + 3, left + width - 1, top + height - 1, 0xFF9C8468);
        graphics.fill(left + 3, top + 3, left + width - 3, top + height - 3, 0xFFD9C6A6);
        for (Slot slot : menu.slots) {
            int x = left + slot.x - 1;
            int y = top + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, 0xFF6E5A44);
            graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF6E9D2);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFA8947A);
        }
    }

    private Panels() {
    }
}
