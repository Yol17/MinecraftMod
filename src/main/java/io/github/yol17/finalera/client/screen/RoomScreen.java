package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.network.TravelPayload;
import io.github.yol17.finalera.ship.Supply;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** La consola de una sala: qué trae el nivel que sigue y qué materiales pide. */
public class RoomScreen extends Screen {
    private static final int PANEL = 236;
    private static final int HEIGHT = 196;
    private final BlockPos console;
    private Button load;

    public RoomScreen(BlockPos console) {
        super(Component.translatable("block.finalera.room_console"));
        this.console = console;
    }

    private RoomConsoleBlockEntity console() {
        return minecraft.level != null && minecraft.level.getBlockEntity(console) instanceof RoomConsoleBlockEntity found ? found : null;
    }

    @Override
    protected void init() {
        load = addRenderableWidget(Button.builder(Component.translatable("screen.finalera.give"), button -> PacketDistributor.sendToServer(new TravelPayload(console, TravelPayload.LOAD)))
                .bounds(width / 2 - 60, (height + HEIGHT) / 2 - 28, 120, 20).build());
        tick();
    }

    @Override
    public void tick() {
        RoomConsoleBlockEntity room = console();
        if (room == null) {
            onClose();
            return;
        }
        load.active = room.canGrow();
        load.visible = room.canGrow() || room.isGrowing();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - PANEL) / 2;
        int top = (height - HEIGHT) / 2;
        graphics.fill(left - 2, top - 2, left + PANEL + 2, top + HEIGHT + 2, 0xFFB4703C);
        graphics.fillGradient(left, top, left + PANEL, top + HEIGHT, 0xF0241C2C, 0xF0140F1A);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        RoomConsoleBlockEntity room = console();
        if (room == null) {
            return;
        }
        int left = (width - PANEL) / 2;
        int y = (height - HEIGHT) / 2 + 10;
        graphics.drawCenteredString(font, room.room().title(), width / 2, y, 0xFFFFBE50);
        y += 13;
        graphics.drawCenteredString(font, Component.translatable("screen.finalera.level", room.stage(), room.room().levels()), width / 2, y, 0xFFA89C90);
        y += 15;
        boolean top = room.stage() >= room.room().levels();
        Component text = !room.room().isOpen() ? Component.translatable("screen.finalera.sealed") : room.isGrowing() ? Component.translatable("screen.finalera.growing")
                : top ? Component.translatable("screen.finalera.complete") : room.room().describe(room.stage() + 1);
        for (FormattedCharSequence row : font.split(text, PANEL - 24)) {
            graphics.drawCenteredString(font, row, width / 2, y, 0xFFF4EBDD);
            y += 11;
        }
        if (room.room().isOpen()) {
            graphics.drawCenteredString(font, Component.translatable("screen.finalera.saves"), width / 2, (height + HEIGHT) / 2 - 98, 0xFFFFBE50);
        }
        if (!room.canGrow()) {
            return;
        }
        List<Supply> needs = room.needs();
        y = (height + HEIGHT) / 2 - 84;
        for (int i = 0; i < needs.size(); i++) {
            Supply need = needs.get(i);
            int x = left + 12 + i % 2 * (PANEL / 2 - 4);
            int line = y + i / 2 * 24;
            boolean full = room.loaded(i) >= need.count();
            graphics.renderItem(need.stack(), x, line);
            graphics.drawString(font, room.loaded(i) + "/" + need.count(), x + 20, line, full ? 0xFF8FCB6A : 0xFFFFE2A0);
            graphics.drawString(font, font.plainSubstrByWidth(need.stack().getHoverName().getString(), PANEL / 2 - 34), x + 20, line + 9, 0xFFC8C8D0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
