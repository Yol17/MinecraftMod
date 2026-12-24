package io.github.yol17.finalera.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.TravelPayload;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** La línea de tiempo: arriba los períodos, abajo las paradas del que está elegido, de la más antigua a la más nueva. */
public class TimeMachineScreen extends Screen {
    private static final int CARD = 72;
    private static final int PHOTO = 40;
    private static final int GAP = 6;
    private static final int COLUMNS = 4;
    private static final int PANEL = (CARD + GAP) * COLUMNS - GAP;
    private static final int HEIGHT = 190;
    private static final int TAB_TOP = 14;
    private static final int CARD_TOP = 38;
    private final BlockPos machine;
    private Period period;
    private int stop;
    private Button travel;

    public TimeMachineScreen(BlockPos machine) {
        super(Component.translatable("screen.finalera.time_machine"));
        this.machine = machine;
    }

    static ResourceLocation photo(Era era) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/era_" + era.millions + ".png");
    }

    private int left() {
        return (width - PANEL) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    /** Las tarjetas van centradas: no todos los períodos tienen cuatro paradas. */
    private int cardX(int index) {
        return (width - (CARD + GAP) * period.stops.size() + GAP) / 2 + index * (CARD + GAP);
    }

    @Override
    protected void init() {
        travel = addRenderableWidget(Button.builder(Component.translatable("screen.finalera.travel"), button -> {
            PacketDistributor.sendToServer(new TravelPayload(machine, Era.at(stop).ordinal()));
            onClose();
        }).bounds(width / 2 - 50, top() + HEIGHT - 22, 100, 20).build());
        // La última parada que se puede visitar: es a donde casi siempre se quiere ir.
        List<Era> open = List.of(Era.values()).stream().filter(era -> FieldNotes.of(minecraft.player).unlocked(era)).toList();
        choose(stop != 0 ? stop : open.getLast().millions);
    }

    public void choose(int millions) {
        stop = millions;
        period = List.of(Period.values()).stream().filter(any -> any.stops.contains(millions)).findFirst().orElseThrow();
        travel.active = isOpen(stop);
    }

    private boolean isOpen(int millions) {
        Era era = Era.at(millions);
        return era != null && FieldNotes.canTravel(minecraft.player, era);
    }

    /** Qué parada elige un clic ahí, o cero. En un período, la primera. */
    private int at(double mouseX, double mouseY) {
        for (int i = 0; i < COLUMNS; i++) {
            int x = left() + i * (CARD + GAP);
            if (mouseX >= x && mouseX < x + CARD && mouseY >= top() + TAB_TOP && mouseY < top() + TAB_TOP + 15) {
                return Period.values()[i] == period ? 0 : Period.values()[i].stops.getFirst();
            }
        }
        for (int i = 0; i < period.stops.size(); i++) {
            if (mouseX >= cardX(i) && mouseX < cardX(i) + CARD && mouseY >= top() + CARD_TOP && mouseY < top() + CARD_TOP + PHOTO + 30) {
                return period.stops.get(i);
            }
        }
        return 0;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int clicked = at(mouseX, mouseY);
        if (clicked != 0) {
            choose(clicked);
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left() - 10, top() - 8, left() + PANEL + 10, top() + HEIGHT + 6, 0xF0191C22);
        graphics.renderOutline(left() - 10, top() - 8, PANEL + 20, HEIGHT + 14, 0xFFBA6A48);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int hover = at(mouseX, mouseY);
        graphics.drawCenteredString(font, title, width / 2, top(), 0xFFF2D9A0);
        for (Period any : Period.values()) {
            int x = left() + any.ordinal() * (CARD + GAP);
            int y = top() + TAB_TOP;
            boolean chosen = any == period;
            graphics.fill(x, y, x + CARD, y + 15, chosen ? 0xFFBA6A48 : hover == any.stops.getFirst() && !period.stops.contains(hover) ? 0xFF4A4A54 : 0xFF2C3038);
            graphics.drawCenteredString(font, any.title(), x + CARD / 2, y + 4, chosen ? 0xFFFFFFFF : 0xFFA8A8B0);
        }
        int line = top() + CARD_TOP + PHOTO + 8;
        graphics.fill(left(), line, left() + PANEL, line + 1, 0xFF8A6A3A);
        for (int i = 0; i < period.stops.size(); i++) {
            int millions = period.stops.get(i);
            Era era = Era.at(millions);
            int x = cardX(i);
            int y = top() + CARD_TOP;
            boolean open = isOpen(millions);
            graphics.fill(x - 1, y - 1, x + CARD + 1, y + PHOTO + 1, millions == stop ? 0xFFFFBE50 : millions == hover ? 0xFFD8C8A0 : 0xFF4A4A54);
            if (era != null) {
                RenderSystem.enableBlend();
                graphics.setColor(open ? 1.0F : 0.28F, open ? 1.0F : 0.28F, open ? 1.0F : 0.32F, 1.0F);
                graphics.blit(photo(era), x, y, CARD, PHOTO, 0.0F, 0.0F, 144, 80, 144, 80);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                if (!open) {
                    graphics.blit(NotebookScreen.TEXTURE, x + CARD / 2 - 8, y + PHOTO / 2 - 8, 16, 16, 52, 212, 8, 8, 512, 256);
                }
            } else {
                graphics.fill(x, y, x + CARD, y + PHOTO, 0xFF23262E);
                graphics.drawCenteredString(font, "?", x + CARD / 2, y + PHOTO / 2 - 4, 0xFF6C6C78);
            }
            // El punto sobre la línea, encendido si se puede ir.
            graphics.fill(x + CARD / 2 - 3, line - 2, x + CARD / 2 + 3, line + 4, open ? 0xFFFFBE50 : 0xFF5C5C66);
            graphics.drawCenteredString(font, Component.translatable("screen.finalera.millions", millions), x + CARD / 2, line + 7, open ? 0xFFFFFFFF : 0xFF8A8A92);
        }
        Era chosen = Era.at(stop);
        int y = line + 22;
        graphics.drawCenteredString(font, chosen != null ? chosen.title() : period.title(), width / 2, y, 0xFFFFBE50);
        for (FormattedCharSequence row : font.split(describe(chosen), PANEL - 10)) {
            y += 11;
            graphics.drawCenteredString(font, row, width / 2, y, 0xFFC8C8D0);
        }
    }

    private Component describe(Era era) {
        if (era == null) {
            return Component.translatable("screen.finalera.unbuilt");
        }
        if (isOpen(era.millions)) {
            return era.description();
        }
        FieldNotes notes = FieldNotes.of(minecraft.player);
        Era before = Era.values()[era.ordinal() - 1];
        return notes.unlocked(before) ? Component.translatable("screen.finalera.locked", before.title(), notes.count(before), FieldNotes.needed(before))
                : Component.translatable("screen.finalera.locked_far");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
