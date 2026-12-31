package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.notebook.TitanLore;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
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
    /** El titán que se está mirando, lo elegido de su página, y lo que se anotó desde la última vez. */
    private TitanKind titan;
    private String entry;
    private final List<String> news;
    private static final ResourceLocation HAND = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "handwriting");
    private static final String FACTS = "facts";

    private record Link(int x, int y, int width, int height, Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    public NotebookScreen() {
        super(Component.translatable("item.finalera.field_notebook"));
        TitanLore lore = TitanLore.of(net.minecraft.client.Minecraft.getInstance().player);
        news = lore.glows() ? new ArrayList<>(lore.fresh()) : new ArrayList<>();
        // Si hay algo nuevo, va derecho ahí: lo último que se anotó es lo que más importa.
        for (String key : news.reversed()) {
            for (TitanKind kind : TitanKind.values()) {
                if (entries(kind).contains(key) || TitanLore.key(kind).equals(key)) {
                    openTitan(kind, TitanLore.key(kind).equals(key) ? FACTS : key);
                    return;
                }
            }
        }
    }

    public void openIndex() {
        titan = null;
        episode = null;
        sheet = -1;
    }

    public void openChapter(int first) {
        titan = null;
        episode = null;
        sheet = first;
    }

    /** "what" es la marca de un ataque o de un punto débil, o nulo. */
    public void openTitan(TitanKind kind, String what) {
        titan = kind;
        episode = null;
        sheet = -1;
        entry = what;
    }

    public TitanKind titan() {
        return titan;
    }

    public String entry() {
        return entry;
    }

    /** Todo lo que puede tener la página de un titán, en orden. */
    public static List<String> entries(TitanKind kind) {
        List<String> all = new ArrayList<>();
        TitanMove.of(kind).forEach(move -> all.add(TitanLore.key(move)));
        TitanSecret.of(kind).forEach(secret -> all.add(TitanLore.key(secret)));
        return all;
    }

    public void openEpisode(Era era, Page page) {
        titan = null;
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
        if (titan != null) {
            renderTitan(graphics, left, right, top, mouseX, mouseY);
        } else if (episode != null) {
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
        List<TitanKind> titans = java.util.Arrays.stream(TitanKind.values()).filter(kind -> part.stops.contains(kind.era.millions)).toList();
        if (!titans.isEmpty()) {
            graphics.drawString(font, Component.translatable("screen.finalera.titans"), right, y, FADED, false);
            y += 10;
            for (TitanKind kind : titans) {
                y = link(graphics, Component.translatable("entity.finalera.titan_" + kind.getSerializedName()), right, y, mouseX, mouseY, () -> openTitan(kind, null)) + 1;
            }
        }
    }

    // --- los titanes ---

    private static Component hand(String key) {
        return Component.translatable(key).withStyle(style -> style.withFont(HAND));
    }

    /** A mano: renglones más apretados, y ninguno perfectamente derecho. */
    private int scribble(GuiGraphics graphics, String key, int x, int y, int color) {
        int row = 0;
        for (FormattedCharSequence line : font.split(hand(key), COLUMN)) {
            graphics.drawString(font, line, x + (key.length() + row * 7) % 3 - 1, y, color, false);
            y += 9;
            row++;
        }
        return y;
    }

    private static void sketch(GuiGraphics graphics, String name, int x, int y, int wide) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        graphics.blit(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/titans/" + name + ".png"), x, y, wide, wide * 9 / 16, 0.0F, 0.0F, 384, 216, 384, 216);
    }

    private void renderTitan(GuiGraphics graphics, int left, int right, int top, int mouseX, int mouseY) {
        TitanLore lore = TitanLore.of(minecraft.player);
        String name = titan.getSerializedName();
        boolean done = lore.beat(titan);
        graphics.drawString(font, hand("entity.finalera.titan_" + name), left, top - 2, RUST, false);
        if (done) {
            Component beaten = hand("screen.finalera.titan_done");
            graphics.drawString(font, beaten, left + COLUMN - font.width(beaten), top - 2, 0xFF5E8A3A, false);
        }
        graphics.fill(left, top + 9, left + COLUMN, top + 10, FADED);
        sketch(graphics, name + (done ? "_full" : "_shadow"), left + (COLUMN - 104) / 2, top + 11, 104);
        int y = top + 70;
        for (TitanMove move : TitanMove.of(titan)) {
            String key = TitanLore.key(move);
            if (lore.level(move) > 0) {
                y = row(graphics, key, "notebook.finalera.move." + move.id(), left + 6, y, mouseX, mouseY);
            }
        }
        List<TitanSecret> secrets = TitanSecret.of(titan).stream().filter(secret -> lore.level(secret) > 0).toList();
        int bottom = top + HEIGHT - 38;
        int x = right;
        if (!secrets.isEmpty()) {
            // Los puntos débiles, abajo de la otra página.
            Component label = hand("screen.finalera.titan_secrets");
            graphics.drawString(font, label, x, bottom - 2, FADED, false);
            x += font.width(label) + 6;
            for (TitanSecret secret : secrets) {
                String key = TitanLore.key(secret);
                Component number = Component.literal(String.valueOf(secret.phase)).withStyle(style -> style.withFont(HAND));
                tab(graphics, number, x, bottom - 2, key, mouseX, mouseY);
                x += 11;
            }
        }
        if (done) {
            tab(graphics, hand("screen.finalera.titan_facts"), left + 40, bottom - 2, FACTS, mouseX, mouseY);
        }
        renderEntry(graphics, lore, right, top);
    }

    private void tab(GuiGraphics graphics, Component text, int x, int y, String key, int mouseX, int mouseY) {
        Link link = new Link(x - 1, y - 1, font.width(text) + 2, 11, () -> entry = key);
        links.add(link);
        graphics.drawString(font, text, x, y, key.equals(entry) || link.contains(mouseX, mouseY) || news.contains(key) ? RUST : INK, false);
        if (key.equals(entry)) {
            graphics.fill(x, y + 9, x + font.width(text), y + 10, RUST);
        }
    }

    private int row(GuiGraphics graphics, String key, String text, int x, int y, int mouseX, int mouseY) {
        Component name = hand(text);
        Link link = new Link(x, y - 1, font.width(name), 10, () -> entry = key);
        links.add(link);
        boolean lit = key.equals(entry) || link.contains(mouseX, mouseY);
        graphics.drawString(font, name, x, y, lit ? RUST : INK, false);
        if (news.contains(key)) {
            // Lo nuevo, con una marca al margen.
            graphics.drawString(font, "*", x - 7, y + 1, RUST, false);
        }
        return y + 10;
    }

    private void renderEntry(GuiGraphics graphics, TitanLore lore, int x, int top) {
        if (entry == null) {
            if (TitanMove.of(titan).stream().noneMatch(move -> lore.level(move) > 0)) {
                scribble(graphics, "screen.finalera.titan_empty", x, top, FADED);
                return;
            }
            entry = TitanLore.key(TitanMove.of(titan).stream().filter(move -> lore.level(move) > 0).findFirst().orElseThrow());
        }
        if (entry.equals(FACTS)) {
            graphics.drawString(font, hand("screen.finalera.titan_facts"), x, top - 2, RUST, false);
            graphics.fill(x, top + 9, x + COLUMN, top + 10, FADED);
            int y = scribble(graphics, "notebook.finalera.titan." + titan.getSerializedName() + ".real", x, top + 14, INK);
            scribble(graphics, "notebook.finalera.titan." + titan.getSerializedName() + ".invented", x, y + 7, RUST);
            return;
        }
        for (TitanMove move : TitanMove.of(titan)) {
            if (TitanLore.key(move).equals(entry)) {
                int y = heading(graphics, "notebook.finalera.move." + move.id(), move.id(), x, top);
                int level = lore.level(move);
                if (level >= TitanLore.CLUE) {
                    y = scribble(graphics, "notebook.finalera.move." + move.id() + ".clue", x, y, INK) + 4;
                }
                if (level >= TitanLore.KNOWN) {
                    scribble(graphics, "notebook.finalera.move." + move.id() + ".how", x, y, 0xFF2E4A66);
                }
                if (level == TitanLore.SEEN) {
                    scribble(graphics, "screen.finalera.titan_seen", x, y, FADED);
                }
            }
        }
        for (TitanSecret secret : TitanSecret.of(titan)) {
            if (TitanLore.key(secret).equals(entry)) {
                boolean found = lore.level(secret) >= TitanLore.FOUND;
                if (found) {
                    int y = heading(graphics, "notebook.finalera.secret." + secret.id(), secret.id(), x, top);
                    scribble(graphics, "notebook.finalera.secret." + secret.id() + ".found", x, y, 0xFF2E4A66);
                } else {
                    // Una pista no trae dibujo: todavía no lo vio.
                    scribble(graphics, "notebook.finalera.secret." + secret.id() + ".hint", x, top + 4, INK);
                }
            }
        }
    }

    private int heading(GuiGraphics graphics, String title, String picture, int x, int top) {
        graphics.drawString(font, hand(title), x, top - 2, RUST, false);
        graphics.fill(x, top + 9, x + COLUMN, top + 10, FADED);
        sketch(graphics, picture, x + (COLUMN - 116) / 2, top + 11, 116);
        return top + 79;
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
