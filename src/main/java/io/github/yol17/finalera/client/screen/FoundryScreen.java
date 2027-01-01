package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.menu.FoundryMenu;
import io.github.yol17.finalera.ship.Foundry;
import io.github.yol17.finalera.ship.Smelt;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** El horno: por cámara, lo que entra, el fuego y lo que sale; abajo, un botón por cada cosa que sabe hacer. */
public class FoundryScreen extends AbstractContainerScreen<FoundryMenu> {
    private static final int[][] FIRE = {{0xFFFFC050, 0xFFE8581C}, {0xFFE8FBFF, 0xFF4EA8E8}, {0xFFFF7040, 0xFF8A1410}};

    public FoundryScreen(FoundryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 216;
        imageHeight = 222;
    }

    private int column(int chamber) {
        return leftPos + 8 + (chamber - 1) * FoundryMenu.COLUMN;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        Panels.draw(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
        for (int chamber = 1; chamber <= Foundry.CHAMBERS; chamber++) {
            int x = column(chamber);
            boolean open = chamber <= Math.min(menu.stage(), Foundry.WORKING);
            if (!open) {
                graphics.fill(x, topPos + 18, x + 64, topPos + 134, 0xFF8C7860);
                Component why = Component.translatable(chamber > Foundry.WORKING ? "screen.finalera.chamber_later" : "screen.finalera.chamber_locked", chamber);
                int y = topPos + 60;
                for (var line : font.split(why, 60)) {
                    graphics.drawString(font, line, x + 32 - font.width(line) / 2, y, 0xFF3A2A1C, false);
                    y += 10;
                }
                continue;
            }
            // El fuego sube con lo que falta; la barra, con lo que va.
            int[] tone = FIRE[chamber - 1];
            int heat = Math.min(14, menu.burns(chamber) * 14 / Smelt.burns(chamber));
            graphics.fill(x + 5, topPos + 54, x + 19, topPos + 68, 0xFF5C4A3C);
            graphics.fillGradient(x + 5, topPos + 68 - heat, x + 19, topPos + 68, tone[0], tone[1]);
            graphics.fill(x + 24, topPos + 58, x + 60, topPos + 64, 0xFF5C4A3C);
            graphics.fillGradient(x + 24, topPos + 58, x + 24 + menu.progress(chamber) * 36 / 100, topPos + 64, tone[0], tone[1]);
        }
        for (int i = 0; i < Smelt.all().size(); i++) {
            int[] at = button(i);
            if (at != null) {
                boolean over = isOver(at, mouseX, mouseY);
                graphics.fill(at[0], at[1], at[0] + 19, at[1] + 19, 0xFF20160F);
                graphics.fill(at[0] + 1, at[1] + 1, at[0] + 18, at[1] + 18, over ? 0xFFF6C27A : 0xFFB4703C);
                graphics.renderItem(Smelt.all().get(i).icon(), at[0] + 1, at[1] + 1);
                graphics.renderItemDecorations(font, Smelt.all().get(i).icon(), at[0] + 1, at[1] + 1);
            }
        }
    }

    /** Dónde está el botón de esa receta, o nulo si su cámara no está. */
    private int[] button(int index) {
        Smelt smelt = Smelt.all().get(index);
        if (smelt.chamber() > Math.min(menu.stage(), Foundry.WORKING)) {
            return null;
        }
        int before = (int) Smelt.all().subList(0, index).stream().filter(any -> any.chamber() == smelt.chamber()).count();
        return new int[] {column(smelt.chamber()) + 2 + before % 3 * 20, topPos + 94 + before / 3 * 20};
    }

    private static boolean isOver(int[] at, double x, double y) {
        return x >= at[0] && x < at[0] + 19 && y >= at[1] && y < at[1] + 19;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        for (int i = 0; i < Smelt.all().size(); i++) {
            int[] at = button(i);
            if (at != null && isOver(at, x, y) && menu.getCarried().isEmpty()) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, i);
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        for (int chamber = 1; chamber <= Foundry.CHAMBERS; chamber++) {
            Component name = Component.translatable("screen.finalera.chamber." + chamber);
            graphics.drawString(font, name, 40 + (chamber - 1) * FoundryMenu.COLUMN - font.width(name) / 2, 7, 0xFF3A2A1C, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        for (int i = 0; i < Smelt.all().size(); i++) {
            int[] at = button(i);
            if (at != null && isOver(at, mouseX, mouseY)) {
                graphics.renderComponentTooltip(font, about(Smelt.all().get(i)), mouseX, mouseY);
                return;
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    private static List<Component> about(Smelt smelt) {
        List<Component> lines = new ArrayList<>();
        lines.add(smelt.restores() ? Component.translatable("screen.finalera.restore") : smelt.icon().getHoverName());
        lines.add(Component.literal(smelt.count() + " × ").append(new ItemStack(smelt.show()).getHoverName()).withStyle(ChatFormatting.GRAY));
        if (smelt.extra() != null) {
            lines.add(Component.literal("1 × ").append(new ItemStack(smelt.extra()).getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("screen.finalera.burns", new ItemStack(Smelt.fuel(smelt.chamber())).getHoverName()).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("screen.finalera.fetch").withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
