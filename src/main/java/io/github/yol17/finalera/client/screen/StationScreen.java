package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.network.CraftPayload;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Supply;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Lo que sabe hacer una forja: a la izquierda la lista, a la derecha qué es y qué pide. */
public class StationScreen extends Screen {
    private static final int WIDTH = 296;
    private static final int HEIGHT = 204;
    private static final int LIST = 138;
    private static final int ROW = 13;
    /** Cuántas entran en la lista; el resto, con la rueda. */
    private static final int SHOWN = 13;
    private final BlockPos pos;
    private final Room room;
    private final List<Craft> crafts;
    private int chosen;
    private int scroll;
    private Button make;

    public StationScreen(BlockPos pos, Room room) {
        super(Component.translatable(room == Room.WORKSHOP ? "block.finalera.rift_forge" : "block.finalera.gene_table"));
        this.pos = pos;
        this.room = room;
        this.crafts = Craft.of(room);
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private int stage() {
        return minecraft.level == null ? 0 : Interior.stage(minecraft.level, pos, room);
    }

    @Override
    protected void init() {
        make = addRenderableWidget(Button.builder(Component.translatable(room == Room.WORKSHOP ? "screen.finalera.forge" : "screen.finalera.splice"),
                button -> PacketDistributor.sendToServer(new CraftPayload(pos, Craft.all().indexOf(crafts.get(chosen))))).bounds(left() + LIST + 24, top() + HEIGHT - 27, 120, 20).build());
        tick();
    }

    @Override
    public void tick() {
        make.active = crafts.get(chosen).stage() <= stage() && crafts.get(chosen).isReady(minecraft.player);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int row = (int) Math.floor((mouseY - top() - 24) / ROW);
        if (mouseX >= left() + 6 && mouseX < left() + LIST + 6 && row >= 0 && row < SHOWN && row + scroll < crafts.size()) {
            chosen = row + scroll;
            tick();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, crafts.size() - SHOWN));
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left() - 2, top() - 2, left() + WIDTH + 2, top() + HEIGHT + 2, 0xFFB4703C);
        graphics.fillGradient(left(), top(), left() + WIDTH, top() + HEIGHT, 0xF0241C2C, 0xF0140F1A);
        graphics.fill(left() + LIST + 8, top() + 22, left() + LIST + 9, top() + HEIGHT - 8, 0x60B4703C);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int stage = stage();
        graphics.drawCenteredString(font, title, width / 2, top() + 8, 0xFFFFBE50);
        if (crafts.size() > SHOWN) {
            int tall = SHOWN * ROW;
            int size = tall * SHOWN / crafts.size();
            int at = top() + 23 + (tall - size) * scroll / (crafts.size() - SHOWN);
            graphics.fill(left() + 2, at, left() + 4, at + size, 0xFFB4703C);
        }
        for (int i = scroll; i < Math.min(crafts.size(), scroll + SHOWN); i++) {
            Craft craft = crafts.get(i);
            int y = top() + 24 + (i - scroll) * ROW;
            boolean open = craft.stage() <= stage;
            if (i == chosen) {
                graphics.fill(left() + 5, y - 1, left() + LIST + 6, y + ROW - 2, 0x70B4703C);
            }
            String name = font.plainSubstrByWidth(craft.title().getString(), LIST - 6);
            graphics.drawString(font, name, left() + 9, y + 1, !open ? 0xFF77707C : craft.isReady(minecraft.player) ? 0xFF8FCB6A : 0xFFF4EBDD);
        }
        if (crafts.size() > SHOWN) {
            int track = SHOWN * ROW;
            int bar = track * SHOWN / crafts.size();
            int at = top() + 23 + (track - bar) * first / (crafts.size() - SHOWN);
            graphics.fill(left() + 2, at, left() + 4, at + bar, 0xFFB4703C);
        }
        Craft craft = crafts.get(chosen);
        int x = left() + LIST + 16;
        int wide = WIDTH - LIST - 24;
        int y = top() + 26;
        if (craft.trait() == null) {
            graphics.renderItem(craft.icon(), x, y - 4);
            graphics.renderItemDecorations(font, craft.icon(), x, y - 4);
        }
        for (FormattedCharSequence line : font.split(craft.title(), wide - 22)) {
            graphics.drawString(font, line, craft.trait() == null ? x + 21 : x, y, 0xFFFFE2A0);
            y += 10;
        }
        y = Math.max(y, top() + 40) + 3;
        for (FormattedCharSequence line : font.split(craft.describe(), wide)) {
            graphics.drawString(font, line, x, y, 0xFFC8C8D0);
            y += 10;
        }
        y = top() + 94;
        if (craft.stage() > stage) {
            for (FormattedCharSequence line : font.split(Component.translatable(stage == 0 ? "screen.finalera.only_inside" : "screen.finalera.needs_stage", room.title(), craft.stage()), wide)) {
                graphics.drawString(font, line, x, y, 0xFFFF8A70);
                y += 10;
            }
            return;
        }
        if (craft.from() != null && craft.base(minecraft.player) < 0) {
            Component missing = craft.tempers() ? Component.translatable("screen.finalera.needs_hand") : Component.translatable("screen.finalera.needs_base", new ItemStack(craft.from()).getHoverName());
            graphics.drawString(font, font.plainSubstrByWidth(missing.getString(), wide), x, y - 11, 0xFFFF8A70);
        }
        if (craft.trait() != null && Craft.egg(minecraft.player.getInventory()) < 0) {
            graphics.drawString(font, font.plainSubstrByWidth(Component.translatable("screen.finalera.needs_egg").getString(), wide), x, y - 11, 0xFFFF8A70);
        }
        for (Supply need : craft.needs()) {
            int has = Craft.count(minecraft.player, need.item());
            graphics.renderItem(need.stack(), x, y - 4);
            graphics.drawString(font, font.plainSubstrByWidth(has + "/" + need.count() + " " + need.stack().getHoverName().getString(), wide - 20), x + 20, y, has >= need.count() ? 0xFF8FCB6A : 0xFFFFE2A0);
            y += 17;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
