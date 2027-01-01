package io.github.yol17.finalera.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.network.TravelPayload;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.ship.Supply;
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
    private static final int HEIGHT = 206;
    private static final int TAB_TOP = 14;
    private static final int CARD_TOP = 38;
    private final BlockPos machine;
    private Period period;
    private int stop;
    private Button travel;
    private Button load;
    private Button goHome;

    public TimeMachineScreen(BlockPos machine) {
        super(Component.translatable("screen.finalera.time_machine"));
        this.machine = machine;
    }

    private static final ResourceLocation LOCK = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/lock.png");

    static ResourceLocation photo(Era era) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/era_" + era.millions + ".png");
    }

    private int left() {
        return (width - PANEL) / 2;
    }

    private int top() {
        return Math.max(4, (height - HEIGHT) / 2 - 9);
    }

    /** Las tarjetas van centradas: no todos los períodos tienen cuatro paradas. */
    private int cardX(int index) {
        return (width - (CARD + GAP) * period.stops.size() + GAP) / 2 + index * (CARD + GAP);
    }

    /** La máquina de verdad, con lo que avisa el servidor. Nulo si ya no está. */
    private TimeMachineBlockEntity machine() {
        return minecraft.level != null && minecraft.level.getBlockEntity(machine) instanceof TimeMachineBlockEntity found ? found : null;
    }

    @Override
    protected void init() {
        TimeMachineBlockEntity core = machine();
        if (core == null) {
            return;
        }
        boolean ship = core.isShip();
        // Desde la última parada no queda más que volver; libre, volver es una opción más.
        boolean home = ship && core.reaches(null);
        boolean loads = core.isAtFrontier();
        int buttons = 1 + (home ? 1 : 0) + (loads ? 1 : 0);
        int wide = buttons == 3 ? 80 : 100;
        int x = width / 2 - (buttons * (wide + 6) - 6) / 2;
        int y = top() + HEIGHT - 22;
        if (loads) {
            load = addRenderableWidget(Button.builder(Component.translatable("screen.finalera.load"), button -> send(TravelPayload.LOAD)).bounds(x, y, wide, 20).build());
            x += wide + 6;
        }
        travel = addRenderableWidget(Button.builder(Component.translatable(ship ? "screen.finalera.travel" : "screen.finalera.ignite"), button -> {
            send(Era.at(stop).ordinal());
            onClose();
        }).bounds(x, y, wide, 20).build());
        x += wide + 6;
        if (home) {
            goHome = addRenderableWidget(Button.builder(Component.translatable("screen.finalera.home"), button -> {
                send(TravelPayload.HOME);
                onClose();
            }).bounds(x, y, wide, 20).build());
        }
        Era next = ship ? core.next() : TimeMachineBlockEntity.FIRST_TARGET;
        Era first = next != null && core.reaches(next) ? next : core.here() != null ? core.here() : Era.values()[0];
        choose(stop != 0 ? stop : first.millions);
    }

    private void send(int what) {
        PacketDistributor.sendToServer(new TravelPayload(machine, what));
    }

    public void choose(int millions) {
        stop = millions;
        period = List.of(Period.values()).stream().filter(any -> any.stops.contains(millions)).findFirst().orElseThrow();
        tick();
    }

    /** Los botones siguen a la máquina: se cargó, la usó otro, ya está arrancando. */
    @Override
    public void tick() {
        TimeMachineBlockEntity core = machine();
        if (core == null || travel == null) {
            onClose();
            return;
        }
        boolean still = !core.isCharging() && !core.isInTransit();
        boolean ready = core.isSupplied() || minecraft.player.isCreative();
        travel.active = still && isOpen(stop) && (minecraft.player.isCreative() || !core.isShip() || core.affords(Era.at(stop))) && (ready || !core.isForward(Era.at(stop)));
        if (goHome != null) {
            goHome.active = still && (minecraft.player.isCreative() || core.affords(null)) && (ready || !core.isForward(null));
        }
        if (load != null) {
            load.active = still && !core.isSupplied();
        }
    }

    private boolean isOpen(int millions) {
        Era era = Era.at(millions);
        return era != null && machine() != null && machine().reaches(era);
    }

    /** A color, las que se conocen o las que se pueden elegir. */
    private boolean isKnown(Era era) {
        return era != null && (isOpen(era.millions) || machine() != null && era == machine().here() || FieldNotes.of(minecraft.player).visited(era));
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
        if (period == null) {
            return;
        }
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
            boolean open = isKnown(era);
            boolean here = era != null && machine() != null && era == machine().here();
            graphics.fill(x - 1, y - 1, x + CARD + 1, y + PHOTO + 1, here ? 0xFF7FD6C8 : millions == stop ? 0xFFFFBE50 : millions == hover ? 0xFFD8C8A0 : 0xFF4A4A54);
            if (era != null) {
                RenderSystem.enableBlend();
                graphics.setColor(open ? 1.0F : 0.28F, open ? 1.0F : 0.28F, open ? 1.0F : 0.32F, 1.0F);
                graphics.blit(photo(era), x, y, CARD, PHOTO, 0.0F, 0.0F, 144, 80, 144, 80);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                if (!open) {
                    graphics.blit(LOCK, x + CARD / 2 - 8, y + PHOTO / 2 - 8, 16, 16, 0.0F, 0.0F, 8, 8, 8, 8);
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
        renderSupplies(graphics);
        renderEnergy(graphics);
    }

    /** La batería, con lo que se llevaría el viaje elegido en otro color. */
    private void renderEnergy(GuiGraphics graphics) {
        TimeMachineBlockEntity core = machine();
        if (core == null || !core.isShip()) {
            return;
        }
        int y = top() + HEIGHT + 2;
        int x = width / 2 - 100;
        Era chosen = Era.at(stop);
        int cost = chosen == null || !isOpen(stop) ? 0 : core.cost(chosen);
        boolean enough = core.energy() >= cost;
        graphics.fill(x - 1, y - 1, x + 201, y + 6, 0xFFB4703C);
        graphics.fill(x, y, x + 200, y + 5, 0xFF1A141E);
        graphics.fill(x, y, x + core.energy() * 2, y + 5, 0xFFFFB040);
        graphics.fill(x + Math.max(0, core.energy() - cost) * 2, y, x + core.energy() * 2, y + 5, enough ? 0xFFB05A20 : 0xFFC03A28);
        Component text = cost > 0 ? Component.translatable(enough ? "screen.finalera.energy_cost" : "screen.finalera.energy_short", core.energy(), cost) : Component.translatable("screen.finalera.energy", core.energy());
        graphics.drawCenteredString(font, text, width / 2, y + 7, enough ? 0xFFFFE2A0 : 0xFFFF8A70);
    }

    /** Lo que falta juntar para salir de esta época. */
    private void renderSupplies(GuiGraphics graphics) {
        TimeMachineBlockEntity core = machine();
        if (core == null || !core.isAtFrontier()) {
            return;
        }
        List<Supply> needs = Supply.of(core.here());
        int y = top() + HEIGHT - 47;
        for (int i = 0; i < needs.size(); i++) {
            Supply need = needs.get(i);
            boolean full = core.loaded(i) >= need.count();
            int x = width / 2 - PANEL / 2 + 14 + i * PANEL / 2;
            graphics.renderItem(need.stack(), x, y + 1);
            graphics.drawString(font, core.loaded(i) + "/" + need.count(), x + 21, y, full ? 0xFF8FCB6A : 0xFFFFE2A0);
            graphics.drawString(font, font.plainSubstrByWidth(need.stack().getHoverName().getString(), PANEL / 2 - 36), x + 21, y + 10, 0xFFC8C8D0);
        }
    }

    private Component describe(Era era) {
        TimeMachineBlockEntity core = machine();
        if (era == null || core == null) {
            return Component.translatable("screen.finalera.unbuilt");
        }
        if (!core.isShip()) {
            return isOpen(era.millions) ? Component.translatable("screen.finalera.first_time") : Component.translatable("screen.finalera.untested");
        }
        return core.here() == era ? Component.translatable("screen.finalera.here") : isKnown(era) ? era.description()
                : Component.translatable("screen.finalera.only_next");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
