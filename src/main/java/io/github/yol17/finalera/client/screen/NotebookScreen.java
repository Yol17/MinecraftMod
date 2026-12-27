package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** El cuaderno de campo: índice, un capítulo sobre la máquina, y una parte por período dividida en episodios. */
public class NotebookScreen extends Screen {
    static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/field_notebook.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 200;
    private static final int MARGIN = 15;
    private static final int COLUMN = WIDTH / 2 - MARGIN * 2 + 4;
    private static final int INK = 0xFF3E2A1A;
    private static final int FADED = 0xFF8C7450;
    private static final int RUST = 0xFFA6481E;
    private static final int CELL = 24;
    /** Hojas del capítulo 1. */
    private static final int SHEETS = 10;
    /** Las que ya están escritas antes de la caída. */
    private static final int BEFORE_FALL = 6;

    private final Map<Page, LivingEntity> models = new HashMap<>();
    private final List<Link> links = new ArrayList<>();
    private Period part;
    private Era episode;
    private Page selected;
    private int sheet = -1;

    private record Link(int x, int y, int width, int height, Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    public NotebookScreen() {
        super(Component.translatable("item.finalera.field_notebook"));
    }

    public void openIndex() {
        episode = null;
        sheet = -1;
    }

    public void openChapter(int first) {
        episode = null;
        sheet = first;
    }

    public void openEpisode(Era era, Page page) {
        episode = era;
        sheet = -1;
        selected = page;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(TEXTURE, (width - WIDTH) / 2, (height - HEIGHT) / 2, 0, 0, WIDTH, HEIGHT, 512, 256);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        links.clear();
        int left = (width - WIDTH) / 2 + MARGIN;
        int right = width / 2 + MARGIN - 4;
        int top = (height - HEIGHT) / 2 + 14;
        FieldNotes notes = FieldNotes.of(minecraft.player);
        if (episode != null) {
            renderEpisode(graphics, notes, left, right, top, mouseX, mouseY);
        } else if (sheet >= 0) {
            int sheets = notes.visited(Era.PANTANO) ? SHEETS : BEFORE_FALL;
            renderSheet(graphics, sheet, left, top);
            if (sheet + 1 < sheets) {
                renderSheet(graphics, sheet + 1, right, top);
            }
            int bottom = top + HEIGHT - 38;
            if (sheet > 0) {
                link(graphics, Component.literal("<"), left + COLUMN - 8, bottom, mouseX, mouseY, () -> sheet -= 2);
            }
            if (sheet + 2 < sheets) {
                link(graphics, Component.literal(">"), right + COLUMN - 8, bottom, mouseX, mouseY, () -> sheet += 2);
            }
        } else {
            renderIndex(graphics, notes, left, right, top, mouseX, mouseY);
            return;
        }
        link(graphics, Component.translatable("screen.finalera.index"), left, top + HEIGHT - 38, mouseX, mouseY, this::openIndex);
    }

    private int text(GuiGraphics graphics, Component text, int x, int y, int color) {
        for (FormattedCharSequence row : font.split(text, COLUMN)) {
            graphics.drawString(font, row, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private int link(GuiGraphics graphics, Component text, int x, int y, int mouseX, int mouseY, Runnable action) {
        List<FormattedCharSequence> rows = font.split(text, COLUMN);
        Link link = new Link(x, y - 1, rows.stream().mapToInt(font::width).max().orElse(0), rows.size() * 10 + 1, action);
        links.add(link);
        for (FormattedCharSequence row : rows) {
            graphics.drawString(font, row, x, y, link.contains(mouseX, mouseY) ? RUST : INK, false);
            y += 10;
        }
        return y;
    }

    private void renderIndex(GuiGraphics graphics, FieldNotes notes, int left, int right, int top, int mouseX, int mouseY) {
        graphics.drawString(font, title, left, top, RUST, false);
        graphics.fill(left, top + 11, left + COLUMN, top + 12, FADED);
        int y = text(graphics, Component.translatable("screen.finalera.how_to"), left, top + 18, INK) + 6;
        graphics.drawString(font, Component.translatable("screen.finalera.chapter", 1), left, y, FADED, false);
        y = link(graphics, Component.translatable("screen.finalera.chapter1"), left, y + 10, mouseX, mouseY, () -> openChapter(0)) + 6;
        if (part == null) {
            part = List.of(Era.values()).stream().filter(notes::visited).map(Period::of).reduce((before, last) -> last).orElse(Period.CARBONIFEROUS);
        }
        for (Period period : Period.values()) {
            Component name = Component.translatable("screen.finalera.part", period.ordinal() + 1, period.title());
            if (period == part) {
                graphics.drawString(font, name, left, y, RUST, false);
                y += 12;
            } else {
                y = link(graphics, name, left, y, mouseX, mouseY, () -> part = period) + 2;
            }
        }
        graphics.drawString(font, part.title(), right, top, RUST, false);
        graphics.fill(right, top + 11, right + COLUMN, top + 12, FADED);
        y = text(graphics, part.description(), right, top + 17, INK) + 6;
        for (int i = 0; i < part.stops.size(); i++) {
            Era era = Era.at(part.stops.get(i));
            graphics.drawString(font, Component.translatable("screen.finalera.episode", i + 1, part.stops.get(i)), right, y, FADED, false);
            if (era == null) {
                graphics.drawString(font, "???", right, y + 10, FADED, false);
                y += 24;
                continue;
            }
            boolean open = notes.visited(era);
            if (open) {
                link(graphics, era.title(), right, y + 10, mouseX, mouseY, () -> openEpisode(era, Page.of(era).getFirst()));
            } else {
                graphics.drawString(font, "???", right, y + 10, FADED, false);
            }
            Component progress = Component.literal(notes.count(era) + "/" + Page.of(era).size());
            graphics.drawString(font, progress, right + COLUMN - font.width(progress), y + 10, FADED, false);
            if (!open) {
                graphics.blit(TEXTURE, right + COLUMN - 8, y, 52, 212, 8, 8, 512, 256);
            }
            y += 24;
        }
    }

    private void renderSheet(GuiGraphics graphics, int number, int x, int top) {
        graphics.drawString(font, Component.translatable("notebook.finalera.sheet" + number), x, top, RUST, false);
        graphics.fill(x, top + 11, x + COLUMN, top + 12, FADED);
        int y = text(graphics, Component.translatable("notebook.finalera.sheet" + number + ".text"), x, top + 17, INK);
        if (number == 3) {
            // La receta, dibujada.
            for (int i = 0; i < 9; i++) {
                int cellX = x + 6 + i % 3 * 20;
                int cellY = y + 4 + i / 3 * 20;
                graphics.blit(TEXTURE, cellX, cellY, 20, 20, 0, 208, 22, 22, 512, 256);
                graphics.renderItem(recipe(i), cellX + 2, cellY + 2);
            }
            graphics.drawString(font, "=", x + 74, y + 30, INK, false);
            graphics.renderItem(ModItems.TIME_MACHINE.toStack(), x + 90, y + 26);
        }
    }

    /** La misma de los datos; la prueba laRecetaDelCuadernoSirve usa este orden. */
    public static ItemStack recipe(int slot) {
        return switch (slot) {
            case 0, 2, 6, 8 -> new ItemStack(Items.COPPER_BLOCK);
            case 4 -> ItemStack.EMPTY;
            case 1 -> new ItemStack(Items.CLOCK);
            case 7 -> new ItemStack(Items.IRON_BLOCK);
            default -> new ItemStack(Items.REDSTONE_BLOCK);
        };
    }

    private void renderEpisode(GuiGraphics graphics, FieldNotes notes, int left, int right, int top, int mouseX, int mouseY) {
        List<Page> pages = Page.of(episode);
        graphics.drawString(font, Component.translatable("screen.finalera.episode", Period.of(episode).stops.indexOf(episode.millions) + 1, episode.millions), left, top, FADED, false);
        graphics.drawString(font, episode.title(), left, top + 10, RUST, false);
        graphics.fill(left - 1, top + 22, left + 91, top + 73, FADED);
        graphics.blit(TimeMachineScreen.photo(episode), left, top + 23, 90, 49, 0.0F, 0.0F, 144, 80, 144, 80);
        int found = notes.count(episode);
        graphics.drawString(font, found + "/" + pages.size(), left + 97, top + 28, INK, false);
        graphics.fill(left + 98, top + 40, left + 106, top + 73, FADED);
        graphics.fill(left + 99, top + 72 - 31 * found / pages.size(), left + 105, top + 72, found == pages.size() ? 0xFF5E8A3A : 0xFFD8942E);
        // Con muchas páginas, casilleros más chicos para que entren sin pisar el índice.
        boolean many = pages.size() > 15;
        boolean crowded = pages.size() > 28;
        boolean packed = pages.size() > 40;
        int columns = packed ? 9 : crowded ? 8 : many ? 7 : 5;
        int cell = packed ? 15 : crowded ? 17 : many ? 19 : CELL;
        for (int i = 0; i < pages.size(); i++) {
            Page page = pages.get(i);
            int x = left + i % columns * cell;
            int y = top + 81 + i / columns * (cell + (many && pages.size() <= 21 ? 3 : 0));
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().scale((cell - 2) / 22.0F, (cell - 2) / 22.0F, 1.0F);
            graphics.blit(TEXTURE, 0, 0, page == selected ? 24 : 0, 208, 22, 22, 512, 256);
            if (notes.has(page)) {
                graphics.renderItem(page.icon(), 3, 3);
            } else {
                graphics.drawString(font, "?", 9, 7, FADED, false);
            }
            graphics.pose().popPose();
            links.add(new Link(x, y, cell - 2, cell - 2, () -> selected = page));
        }
        renderPage(graphics, notes, right, top, mouseX);
    }

    private void renderPage(GuiGraphics graphics, FieldNotes notes, int x, int top, int mouseX) {
        if (!notes.has(selected)) {
            graphics.drawString(font, "???", x, top, RUST, false);
            graphics.fill(x, top + 11, x + COLUMN, top + 12, FADED);
            text(graphics, Component.translatable("screen.finalera.hint." + selected.kind.name().toLowerCase(java.util.Locale.ROOT)), x, top + 18, FADED);
            return;
        }
        int y = text(graphics, selected.title(), x, top, RUST);
        graphics.fill(x, y + 1, x + COLUMN, y + 2, FADED);
        LivingEntity model = model(selected);
        if (model != null) {
            float size = Math.max(model.getBbHeight(), model.getBbWidth() * 1.7F);
            Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.2F).rotateY((float) Math.toRadians(215.0));
            graphics.enableScissor(x, y + 3, x + COLUMN, y + 57);
            InventoryScreen.renderEntityInInventory(graphics, x + COLUMN / 2.0F, y + 52, 34.0F / size, new Vector3f(), pose, null, model);
            graphics.disableScissor();
            y += 52;
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(x + COLUMN / 2.0F - 16.0F, y + 5, 0.0F);
            graphics.pose().scale(2.0F, 2.0F, 1.0F);
            graphics.renderItem(selected.icon(), 0, 0);
            graphics.pose().popPose();
            y += 34;
        }
        text(graphics, selected.text(), x, y + 7, INK);
    }

    private LivingEntity model(Page page) {
        EntityType<?> type = page.animal();
        if (type == null || minecraft.level == null) {
            return null;
        }
        return models.computeIfAbsent(page, key -> {
            LivingEntity entity = (LivingEntity) type.create(minecraft.level);
            entity.yBodyRot = entity.yBodyRotO = 0.0F;
            entity.yHeadRot = entity.yHeadRotO = 0.0F;
            return entity;
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (Link link : List.copyOf(links)) {
            if (link.contains(mouseX, mouseY)) {
                link.action.run();
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
