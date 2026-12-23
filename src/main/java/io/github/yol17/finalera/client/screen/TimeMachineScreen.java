package io.github.yol17.finalera.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.TravelPayload;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.world.Era;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

/** La línea de tiempo: una tarjeta por parada, de la más antigua a la más nueva. */
public class TimeMachineScreen extends Screen {
    private static final int CARD = 72;
    private static final int PHOTO = 40;
    private static final int GAP = 6;
    private static final int HEIGHT = 170;
    private final BlockPos machine;
    private Era chosen;
    private Button travel;

    public TimeMachineScreen(BlockPos machine) {
        super(Component.translatable("screen.finalera.time_machine"));
        this.machine = machine;
    }

    static ResourceLocation photo(Era era) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/era_" + era.millions + ".png");
    }

    private int left() {
        return (width - (CARD + GAP) * Era.values().length + GAP) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        travel = addRenderableWidget(Button.builder(Component.translatable("screen.finalera.travel"), button -> {
            PacketDistributor.sendToServer(new TravelPayload(machine, chosen.ordinal()));
            onClose();
        }).bounds(width / 2 - 50, top() + HEIGHT - 22, 100, 20).build());
        choose(chosen != null ? chosen : Era.values()[0]);
    }

    public void choose(Era era) {
        chosen = era;
        travel.active = FieldNotes.canTravel(minecraft.player, era);
    }

    private Era at(double mouseX, double mouseY) {
        for (Era era : Era.values()) {
            int x = left() + era.ordinal() * (CARD + GAP);
            if (mouseX >= x && mouseX < x + CARD && mouseY >= top() + 18 && mouseY < top() + 18 + PHOTO + 34) {
                return era;
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Era era = at(mouseX, mouseY);
        if (era != null) {
            choose(era);
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int x = left() - 10;
        int right = width - x;
        graphics.fill(x, top() - 8, right, top() + HEIGHT + 6, 0xF0191C22);
        graphics.renderOutline(x, top() - 8, right - x, HEIGHT + 14, 0xFFBA6A48);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        FieldNotes notes = FieldNotes.of(minecraft.player);
        graphics.drawCenteredString(font, title, width / 2, top(), 0xFFF2D9A0);
        int line = top() + 18 + PHOTO + 9;
        graphics.fill(left(), line, width - left(), line + 1, 0xFF8A6A3A);
        for (Era era : Era.values()) {
            int x = left() + era.ordinal() * (CARD + GAP);
            int y = top() + 18;
            boolean open = FieldNotes.canTravel(minecraft.player, era);
            boolean hover = era == at(mouseX, mouseY);
            graphics.fill(x - 1, y - 1, x + CARD + 1, y + PHOTO + 1, era == chosen ? 0xFFFFBE50 : hover ? 0xFFD8C8A0 : 0xFF4A4A54);
            RenderSystem.enableBlend();
            graphics.setColor(open ? 1.0F : 0.28F, open ? 1.0F : 0.28F, open ? 1.0F : 0.32F, 1.0F);
            graphics.blit(photo(era), x, y, CARD, PHOTO, 0.0F, 0.0F, 144, 80, 144, 80);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (!open) {
                graphics.blit(NotebookScreen.TEXTURE, x + CARD / 2 - 8, y + PHOTO / 2 - 8, 16, 16, 52, 212, 8, 8, 512, 256);
            }
            // El punto sobre la línea, encendido si se puede ir.
            graphics.fill(x + CARD / 2 - 3, line - 2, x + CARD / 2 + 3, line + 4, open ? 0xFFFFBE50 : 0xFF5C5C66);
            graphics.drawCenteredString(font, Component.translatable("screen.finalera.millions", era.millions), x + CARD / 2, line + 8, open ? 0xFFFFFFFF : 0xFF8A8A92);
        }
        int y = line + 23;
        graphics.drawCenteredString(font, chosen.title(), width / 2, y, 0xFFFFBE50);
        Component text = chosen.description();
        if (!FieldNotes.canTravel(minecraft.player, chosen)) {
            Era before = Era.values()[chosen.ordinal() - 1];
            text = notes.unlocked(before) ? Component.translatable("screen.finalera.locked", before.title(), notes.count(before), FieldNotes.needed(before))
                    : Component.translatable("screen.finalera.locked_far");
        }
        for (FormattedCharSequence row : font.split(text, (CARD + GAP) * Era.values().length - 10)) {
            y += 11;
            graphics.drawCenteredString(font, row, width / 2, y, 0xFFC8C8D0);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
