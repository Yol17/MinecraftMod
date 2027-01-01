package io.github.yol17.finalera.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.notebook.Page;
import io.github.yol17.finalera.notebook.TitanLore;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/**
 * El cuaderno de campo: índice, un capítulo sobre la máquina, una parte por período dividida en episodios, y los titanes.
 * Todo se dibuja en las medidas del libro (400 x 226) y se achica entero si la ventana es más chica. Los dibujos los hace tools/cuaderno_libro.py.
 */
public class NotebookScreen extends Screen {
    private static final int WIDTH = 400;
    private static final int HEIGHT = 226;
    /** Lo que sobresalen las solapas, y el señalador. */
    private static final int TAB = 17;
    private static final int RIBBON = 10;
    private static final int LEFT = 23;
    private static final int RIGHT = 213;
    private static final int TOP = 17;
    private static final int COLUMN = 164;
    private static final int BOTTOM = 199;
    private static final int INK = 0xFF3E2A1A;
    private static final int FADED = 0xFF8C7450;
    private static final int RUST = 0xFFA6481E;
    private static final int BLUE = 0xFF2E4A66;
    private static final int GREEN = 0xFF54802F;
    /** Hojas del capítulo 1. */
    private static final int SHEETS = 8;
    /** Las que ya están escritas antes de la caída. */
    private static final int BEFORE_FALL = 4;
    private static final int TURN = 260;
    private static final ResourceLocation HAND = id("handwriting");
    private static final ResourceLocation PAGE = id("handwriting_page");
    private static final ResourceLocation TITLE = id("handwriting_title");
    private static final String FACTS = "facts";
    private static final int[] TAB_COLORS = {0xE6CF9C, 0xD9A45C, 0x8FA868, 0xC9785A, 0x86AFA6, 0xD6B24E, 0xB06A58};

    /** Dónde quedó abierto y qué páginas ya se conocían, mientras dure la sesión. */
    private static Spot last;
    private static UUID reader;
    private static Set<Page> known;

    private record Spot(Period part, Era episode, Page selected, int sheet, TitanKind titan, String entry) {
    }

    private record Link(float x, float y, float width, float height, Runnable action) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    private final Map<Page, LivingEntity> models = new HashMap<>();
    private final List<Link> links = new ArrayList<>();
    private Period part;
    private Era episode;
    private Page selected;
    private Page.Kind shelf = Page.Kind.ANIMAL;
    private boolean alive;
    private int sheet = -1;
    /** El titán que se está mirando, lo elegido de su página, y lo que se anotó desde la última vez. */
    private TitanKind titan;
    private String entry;
    private final List<String> news;
    private final Set<Page> fresh = new HashSet<>();
    private Component tip;
    /** Hacia dónde da vuelta la hoja (1 adelante, -1 atrás) y cuándo empezó. */
    private int turning;
    private long turned;
    private float scale = 1.0F;
    private float originX;
    private float originY;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, path);
    }

    private static ResourceLocation picture(String name) {
        return id("textures/gui/notebook/" + name + ".png");
    }

    public NotebookScreen() {
        super(Component.translatable("item.finalera.field_notebook"));
        Player player = Minecraft.getInstance().player;
        FieldNotes notes = FieldNotes.of(player);
        if (!player.getUUID().equals(reader) || known != null && !notes.pages().containsAll(known)) {
            // Otro jugador u otro mundo: lo de antes no vale.
            known = null;
            last = null;
        }
        if (known != null) {
            fresh.addAll(notes.pages());
            fresh.removeAll(known);
        }
        reader = player.getUUID();
        known = Set.copyOf(notes.pages());
        TitanLore lore = TitanLore.of(player);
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
        if (!fresh.isEmpty()) {
            Page page = fresh.stream().max(java.util.Comparator.comparing((Page found) -> found.kind == Page.Kind.ANIMAL).thenComparing(found -> found)).orElseThrow();
            openEpisode(page.era, page);
        } else if (last != null) {
            part = last.part;
            episode = last.episode;
            sheet = last.sheet;
            titan = last.titan;
            entry = last.entry;
            if (last.selected != null) {
                select(last.selected);
            }
        } else if (notes.pages().isEmpty() && fallen(player)) {
            // Recién cae: lo primero que lee es qué le pasó.
            openChapter(BEFORE_FALL);
        }
    }

    /** Si ya pasó por la grieta. Adentro de la máquina todavía no pisó ninguna época. */
    private static boolean fallen(Player player) {
        return FieldNotes.of(player).visited(Era.PANTANO) || player.level().dimension() == Interior.LEVEL || Era.of(player.level().dimension()) != null;
    }

    private void clear() {
        part = null;
        titan = null;
        episode = null;
        sheet = -1;
    }

    public void openIndex() {
        clear();
    }

    public void openChapter(int first) {
        clear();
        sheet = first;
    }

    public void openPart(Period period) {
        clear();
        part = period;
    }

    /** "what" es la marca de un ataque o de un punto débil, o nulo. */
    public void openTitan(TitanKind kind, String what) {
        clear();
        titan = kind;
        entry = what;
    }

    public void openEpisode(Era era, Page page) {
        clear();
        episode = era;
        select(page);
    }

    private void select(Page page) {
        selected = page;
        shelf = shelfOf(page);
    }

    public TitanKind titan() {
        return titan;
    }

    public String entry() {
        return entry;
    }

    public Page selected() {
        return episode == null ? null : selected;
    }

    public int sheet() {
        return sheet;
    }

    /** Muestra el animal de verdad en lugar del dibujo. */
    public void showAlive(boolean alive) {
        this.alive = alive;
    }

    /** Todo lo que puede tener la página de un titán, en orden. */
    public static List<String> entries(TitanKind kind) {
        List<String> all = new ArrayList<>();
        TitanMove.of(kind).forEach(move -> all.add(TitanLore.key(move)));
        TitanSecret.of(kind).forEach(secret -> all.add(TitanLore.key(secret)));
        return all;
    }

    /** Los fósiles van con los hallazgos, y lo que pasa en el mundo, con los lugares: otra solapa no entra en el renglón. */
    private static Page.Kind shelfOf(Page page) {
        return page.kind == Page.Kind.FOSSIL ? Page.Kind.THING : page.kind == Page.Kind.EVENT ? Page.Kind.PLACE : page.kind;
    }

    private static List<Page> shelf(Era era, Page.Kind kind) {
        return Page.of(era).stream().filter(page -> shelfOf(page) == kind).toList();
    }

    // --- dibujo ---

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        scale = Math.min(1.0F, Math.min(width / (float) (WIDTH + TAB + 6), height / (float) (HEIGHT + RIBBON + 2)));
        originX = (width - (WIDTH + TAB) * scale) / 2.0F;
        originY = Math.max(1.0F, (height - (HEIGHT + RIBBON) * scale) / 2.0F);
        int x = (int) toPageX(mouseX);
        int y = (int) toPageY(mouseY);
        links.clear();
        tip = null;
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        FieldNotes notes = FieldNotes.of(minecraft.player);
        renderTabs(graphics, x, y);
        image(graphics, picture("book"), 0, 0, WIDTH, HEIGHT + RIBBON);
        if (titan != null) {
            renderTitan(graphics, x, y);
        } else if (episode != null) {
            renderEpisode(graphics, notes, x, y);
        } else if (part != null) {
            renderPart(graphics, notes, x, y);
        } else if (sheet >= 0) {
            renderSheet(graphics, sheet, LEFT);
            if (sheet + 1 < sheets()) {
                renderSheet(graphics, sheet + 1, RIGHT);
            }
        } else {
            renderIndex(graphics, notes, x, y);
        }
        if (step(-1) != null) {
            arrow(graphics, LEFT - 8, true, x, y);
        }
        if (step(1) != null) {
            arrow(graphics, RIGHT + COLUMN - 9, false, x, y);
        }
        renderTurn(graphics);
        graphics.pose().popPose();
        if (tip != null) {
            graphics.renderTooltip(font, tip, mouseX, mouseY);
        }
    }

    private double toPageX(double x) {
        return (x - originX) / scale;
    }

    private double toPageY(double y) {
        return (y - originY) / scale;
    }

    /** Una imagen entera, estirada a ese tamaño. */
    private static void image(GuiGraphics graphics, ResourceLocation texture, int x, int y, int wide, int high) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(texture, x, y, wide, high, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    /** Inclinada alrededor de su centro. */
    private static void tilt(GuiGraphics graphics, float x, float y, float degrees) {
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        graphics.pose().translate(-x, -y, 0.0F);
    }

    private static Component styled(Component text, ResourceLocation letter) {
        return text.copy().withStyle(style -> style.withFont(letter));
    }

    private static Component hand(String key) {
        return styled(Component.translatable(key), HAND);
    }

    /** Un título grande, con una raya a mano abajo. Si no entra, se achica. */
    private void title(GuiGraphics graphics, Component text, int x, int color) {
        Component big = styled(text, TITLE);
        int wide = font.width(big);
        float fit = Math.min(1.0F, COLUMN / (float) wide);
        graphics.pose().pushPose();
        graphics.pose().translate(x, TOP + 1 + 10 * (1 - fit), 0.0F);
        graphics.pose().scale(fit, fit, 1.0F);
        graphics.drawString(font, big, 0, 0, color, false);
        graphics.pose().popPose();
        image(graphics, picture("line"), x - 1, TOP + 13, COLUMN + 2, 4);
    }

    /** Renglones a mano, en tamaño de lectura. */
    private int text(GuiGraphics graphics, Component text, int x, int y, int wide, int color) {
        for (FormattedCharSequence row : font.split(styled(text, PAGE), wide)) {
            graphics.drawString(font, row, x, y, color, false);
            y += 11;
        }
        return y;
    }

    /** Renglones más chicos y apretados. */
    private int small(GuiGraphics graphics, Component text, int x, int y, int wide, int color) {
        for (FormattedCharSequence row : font.split((FormattedText) styled(text, HAND), wide)) {
            graphics.drawString(font, row, x, y, color, false);
            y += 9;
        }
        return y;
    }

    private void photo(GuiGraphics graphics, ResourceLocation picture, int x, int y, int wide, float degrees) {
        int high = wide * 80 / 144;
        graphics.pose().pushPose();
        tilt(graphics, x + wide / 2.0F, y + high / 2.0F, degrees);
        image(graphics, picture("card"), x - 5, y - 5, wide + 11, high + 12);
        graphics.blit(picture, x, y, wide, high, 0.0F, 0.0F, 144, 80, 144, 80);
        graphics.pose().popPose();
        graphics.pose().pushPose();
        tilt(graphics, x + wide / 2.0F, y, degrees - 3.0F);
        image(graphics, picture("tape"), x + wide / 2 - 14, y - 9, 28, 9);
        graphics.pose().popPose();
    }

    private void arrow(GuiGraphics graphics, int x, boolean back, int mouseX, int mouseY) {
        Link link = new Link(x - 2, BOTTOM - 2, 23, 15, () -> turn(back ? -1 : 1));
        links.add(link);
        boolean lit = link.contains(mouseX, mouseY);
        graphics.setColor(1.0F, lit ? 0.75F : 1.0F, lit ? 0.6F : 1.0F, lit ? 1.0F : 0.6F);
        if (back) {
            // La misma flecha, dada vuelta.
            graphics.pose().pushPose();
            tilt(graphics, x + 10, BOTTOM + 6, 180.0F);
            image(graphics, picture("arrow"), x, BOTTOM, 20, 12);
            graphics.pose().popPose();
        } else {
            image(graphics, picture("arrow"), x, BOTTOM, 20, 12);
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    // --- solapas ---

    private void renderTabs(GuiGraphics graphics, int mouseX, int mouseY) {
        int open = titan != null ? 6 : episode != null ? 2 + Period.of(episode).ordinal() : part != null ? 2 + part.ordinal() : sheet >= 0 ? 1 : 0;
        tab(graphics, 0, "index", open, Component.translatable("screen.finalera.index"), mouseX, mouseY, this::openIndex);
        tab(graphics, 1, "story", open, Component.translatable("screen.finalera.chapter1"), mouseX, mouseY, () -> openChapter(0));
        for (Period period : Period.values()) {
            tab(graphics, 2 + period.ordinal(), period.name().toLowerCase(Locale.ROOT), open, period.title(), mouseX, mouseY, () -> openPart(period));
        }
        tab(graphics, 6, "titans", open, Component.translatable("screen.finalera.titans"), mouseX, mouseY, () -> openTitan(TitanKind.values()[0], null));
    }

    private void tab(GuiGraphics graphics, int number, String icon, int open, Component name, int mouseX, int mouseY, Runnable action) {
        int y = 16 + number * 25;
        Link link = new Link(WIDTH, y, TAB, 21, () -> {
            flip(number >= open ? 1 : -1);
            action.run();
        });
        links.add(link);
        boolean over = link.contains(mouseX, mouseY);
        int out = number == open ? TAB : over ? TAB - 2 : TAB - 5;
        float shade = number == open || over ? 1.0F : 0.82F;
        int color = TAB_COLORS[number];
        graphics.setColor((color >> 16 & 255) / 255.0F * shade, (color >> 8 & 255) / 255.0F * shade, (color & 255) / 255.0F * shade, 1.0F);
        image(graphics, picture("tab"), WIDTH + out - 26, y, 26, 21);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        image(graphics, picture("icon_" + icon), WIDTH + out - 16, y + 3, 14, 14);
        if (over) {
            tip = name;
        }
    }

    // --- dar vuelta la hoja ---

    private void flip(int way) {
        turning = way;
        turned = Util.getMillis();
    }

    /** Lo que hay al pasar la hoja para ese lado, o nulo si no hay más. */
    private Runnable step(int way) {
        if (titan != null) {
            int next = titan.ordinal() + way;
            return next < 0 || next >= TitanKind.values().length ? null : () -> openTitan(TitanKind.values()[next], null);
        }
        if (episode != null) {
            // De a una página escrita.
            FieldNotes notes = FieldNotes.of(minecraft.player);
            List<Page> pages = new ArrayList<>();
            for (Page.Kind kind : SHELVES) {
                pages.addAll(shelf(episode, kind));
            }
            for (int i = pages.indexOf(selected) + way; i >= 0 && i < pages.size(); i += way) {
                Page page = pages.get(i);
                if (notes.has(page)) {
                    return () -> select(page);
                }
            }
            return null;
        }
        if (part != null) {
            int next = part.ordinal() + way;
            return next < 0 ? () -> openChapter((sheets() - 1) / 2 * 2) : next >= Period.values().length ? null : () -> openPart(Period.values()[next]);
        }
        int next = sheet + way * 2;
        if (sheet < 0) {
            return way < 0 ? null : () -> openChapter(0);
        }
        return next < 0 ? this::openIndex : next >= sheets() ? () -> openPart(Period.CARBONIFEROUS) : () -> openChapter(next);
    }

    private boolean turn(int way) {
        Runnable next = step(way);
        if (next == null) {
            return false;
        }
        flip(way);
        next.run();
        rustle();
        return true;
    }

    /** Una hoja que se levanta de un lado y se apoya del otro. */
    private void renderTurn(GuiGraphics graphics) {
        float time = (Util.getMillis() - turned) / (float) TURN;
        if (turning == 0 || time >= 1.0F) {
            turning = 0;
            return;
        }
        float swing = Mth.cos(time * Mth.PI) * turning;
        int wide = Math.round(192 * Math.abs(swing));
        // Al apoyarse se desvanece, para no tapar de golpe lo que ya está escrito.
        float alpha = time > 0.6F ? (1.0F - time) / 0.4F : 1.0F;
        float shade = 0.80F + 0.20F * Math.abs(swing);
        graphics.pose().pushPose();
        // Por delante de los objetos, que se dibujan más cerca.
        graphics.pose().translate(0.0F, 0.0F, 400.0F);
        graphics.setColor(shade, shade, shade, alpha);
        if (swing > 0) {
            image(graphics, picture("sheet"), 200, 7, wide, 212);
        } else {
            tilt(graphics, 200, 113, 180.0F);
            image(graphics, picture("sheet"), 200, 7, wide, 212);
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.pose().popPose();
    }

    // --- índice ---

    private void renderIndex(GuiGraphics graphics, FieldNotes notes, int mouseX, int mouseY) {
        title(graphics, title, LEFT, RUST);
        image(graphics, picture("art/cover"), LEFT + 6, TOP + 24, 152, 86);
        int y = text(graphics, Component.translatable("screen.finalera.how_to"), LEFT, TOP + 114, COLUMN, INK) + 7;
        small(graphics, Component.translatable("screen.finalera.chapter", 1), LEFT, y, COLUMN, FADED);
        link(graphics, Component.translatable("screen.finalera.chapter1"), LEFT, y + 10, COLUMN, mouseX, mouseY, () -> openChapter(0));

        title(graphics, Component.translatable("screen.finalera.timeline"), RIGHT, RUST);
        // Una línea de abajo hacia arriba en el tiempo: arriba lo más viejo, abajo hoy.
        int line = RIGHT + 30;
        y = TOP + 21;
        graphics.fill(line, y + 3, line + 1, BOTTOM + 4, FADED);
        for (Period period : Period.values()) {
            y = small(graphics, period.title(), line + 9, y, COLUMN, RUST) + 1;
            for (int millions : period.stops) {
                Era era = Era.at(millions);
                boolean open = era != null && notes.visited(era);
                Component date = styled(Component.literal(String.valueOf(millions)), HAND);
                graphics.drawString(font, date, line - 6 - font.width(date), y, open ? INK : FADED, false);
                graphics.fill(line - 2, y + 2, line + 3, y + 7, open ? RUST : FADED);
                graphics.fill(line - 1, y + 3, line + 2, y + 6, open ? RUST : 0xFFEBDCB4);
                if (open) {
                    row(graphics, styled(era.title(), HAND), line + 9, y, mouseX, mouseY, false, () -> openEpisode(era, Page.of(era).getFirst()));
                    count(graphics, notes, era, RIGHT + COLUMN, y);
                } else {
                    graphics.drawString(font, styled(Component.literal("???"), HAND), line + 9, y, FADED, false);
                }
                y += 11;
            }
            y += 1;
        }
        graphics.fill(line - 2, BOTTOM + 3, line + 3, BOTTOM + 8, INK);
        graphics.drawString(font, hand("screen.finalera.today"), line + 9, BOTTOM + 1, INK, false);
    }

    /** Cuántas páginas tiene escritas, contra el margen derecho. */
    private void count(GuiGraphics graphics, FieldNotes notes, Era era, int right, int y) {
        int found = notes.count(era);
        int all = Page.of(era).size();
        Component text = styled(Component.literal(found + "/" + all), HAND);
        graphics.drawString(font, text, right - font.width(text), y, found == all ? GREEN : FADED, false);
    }

    private int link(GuiGraphics graphics, Component text, int x, int y, int wide, int mouseX, int mouseY, Runnable action) {
        List<FormattedCharSequence> rows = font.split(styled(text, PAGE), wide);
        Link link = new Link(x, y - 1, rows.stream().mapToInt(font::width).max().orElse(0), rows.size() * 11 + 1, action);
        links.add(link);
        int color = link.contains(mouseX, mouseY) ? RUST : INK;
        for (FormattedCharSequence row : rows) {
            graphics.drawString(font, row, x, y, color, false);
            y += 11;
        }
        graphics.fill(x, y, x + (int) link.width, y + 1, color & 0x60FFFFFF);
        return y;
    }

    private void row(GuiGraphics graphics, Component text, int x, int y, int mouseX, int mouseY, boolean chosen, Runnable action) {
        Link link = new Link(x, y - 1, font.width(text), 10, action);
        links.add(link);
        graphics.drawString(font, text, x, y, chosen || link.contains(mouseX, mouseY) ? RUST : INK, false);
    }

    // --- capítulo 1 ---

    private int sheets() {
        return fallen(minecraft.player) ? SHEETS : BEFORE_FALL;
    }

    private void renderSheet(GuiGraphics graphics, int number, int x) {
        title(graphics, Component.translatable("notebook.finalera.sheet" + number), x, RUST);
        image(graphics, picture("art/sheet" + number), x + 12, TOP + 19, 140, 79);
        text(graphics, Component.translatable("notebook.finalera.sheet" + number + ".text"), x, TOP + 101, COLUMN, INK);
    }

    // --- las eras ---

    private void renderPart(GuiGraphics graphics, FieldNotes notes, int mouseX, int mouseY) {
        title(graphics, part.title(), LEFT, RUST);
        Component number = styled(Component.translatable("screen.finalera.part", part.ordinal() + 1), HAND);
        graphics.drawString(font, number, LEFT + COLUMN - font.width(number), TOP + 5, FADED, false);
        image(graphics, picture("art/" + part.name().toLowerCase(Locale.ROOT)), LEFT + 17, TOP + 20, 130, 73);
        int y = text(graphics, part.description(), LEFT, TOP + 97, COLUMN, INK) + 4;
        List<TitanKind> titans = Arrays.stream(TitanKind.values()).filter(kind -> part.stops.contains(kind.era.millions)).toList();
        if (!titans.isEmpty()) {
            TitanLore lore = TitanLore.of(minecraft.player);
            graphics.drawString(font, hand("screen.finalera.titans"), LEFT, y, FADED, false);
            int wide = COLUMN / titans.size();
            for (int i = 0; i < titans.size(); i++) {
                TitanKind kind = titans.get(i);
                int x = LEFT + i * wide;
                Link link = new Link(x, y + 9, wide - 2, 38, () -> openTitan(kind, null));
                links.add(link);
                boolean over = link.contains(mouseX, mouseY);
                graphics.setColor(1.0F, 1.0F, 1.0F, over ? 1.0F : 0.8F);
                sketch(graphics, kind.getSerializedName() + (lore.beat(kind) ? "_full" : "_shadow"), x + 1, y + 8, wide - 4);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                Component name = hand("entity.finalera.titan_" + kind.getSerializedName());
                float fit = Math.min(1.0F, (wide - 3) / (float) font.width(name));
                graphics.pose().pushPose();
                graphics.pose().translate(x + (wide - 2 - font.width(name) * fit) / 2.0F, y + 38, 0.0F);
                graphics.pose().scale(fit, fit, 1.0F);
                graphics.drawString(font, name, 0, 0, over ? RUST : INK, false);
                graphics.pose().popPose();
            }
        }
        int each = Math.min(58, (BOTTOM - TOP + 8) / part.stops.size());
        int wide = 62;
        y = TOP + 3;
        for (int i = 0; i < part.stops.size(); i++) {
            int millions = part.stops.get(i);
            Era era = Era.at(millions);
            boolean open = era != null && notes.visited(era);
            int x = RIGHT + wide + 12;
            int room = COLUMN - wide - 12;
            int below = small(graphics, Component.translatable("screen.finalera.episode", i + 1, millions), x, y, room, FADED) + 1;
            if (open) {
                Link link = new Link(RIGHT, y - 2, COLUMN, each - 4, () -> openEpisode(era, Page.of(era).getFirst()));
                links.add(link);
                photo(graphics, TimeMachineScreen.photo(era), RIGHT + 2, y + 3, wide, i % 2 == 0 ? -2.0F : 1.6F);
                int bottom = text(graphics, era.title(), x, below, room, link.contains(mouseX, mouseY) ? RUST : INK);
                bar(graphics, notes.count(era) / (float) Page.of(era).size(), x, bottom + 2, 38);
                count(graphics, notes, era, RIGHT + COLUMN, bottom);
            } else {
                // Solo el lugar donde iría la foto.
                int high = wide * 80 / 144;
                graphics.setColor(1.0F, 1.0F, 1.0F, 0.75F);
                image(graphics, picture("cell"), RIGHT + 1, y + 2, wide + 2, high + 2);
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                Component unknown = styled(Component.literal("?"), TITLE);
                graphics.drawString(font, unknown, RIGHT + 2 + (wide - font.width(unknown)) / 2, y + high / 2 - 3, FADED, false);
                small(graphics, Component.translatable("screen.finalera.not_there"), x, below, room, FADED);
            }
            y += each;
        }
    }

    /** Una barrita rayada a lápiz. */
    private static void bar(GuiGraphics graphics, float full, int x, int y, int wide) {
        graphics.renderOutline(x, y, wide, 6, FADED);
        int end = Math.round((wide - 2) * full);
        graphics.fill(x + 1, y + 1, x + 1 + end, y + 5, full >= 1.0F ? 0x9054802F : 0x70A6481E);
        for (int i = 1; i < end; i += 3) {
            graphics.fill(x + 1 + i, y + 1, x + 2 + i, y + 5, full >= 1.0F ? GREEN : RUST);
        }
    }

    // --- un episodio ---

    private static final List<Page.Kind> SHELVES = List.of(Page.Kind.ANIMAL, Page.Kind.THING, Page.Kind.PLACE);

    private void renderEpisode(GuiGraphics graphics, FieldNotes notes, int mouseX, int mouseY) {
        title(graphics, episode.title(), LEFT, RUST);
        photo(graphics, TimeMachineScreen.photo(episode), LEFT + 3, TOP + 27, 76, -2.0F);
        int x = LEFT + 90;
        int room = COLUMN - 90;
        small(graphics, Component.translatable("screen.finalera.episode", Period.of(episode).stops.indexOf(episode.millions) + 1, episode.millions), LEFT + 1, TOP + 76, COLUMN, FADED);
        int y = small(graphics, Component.translatable("era.finalera." + episode.millions + ".text"), x, TOP + 20, room, INK);
        int all = Page.of(episode).size();
        int found = notes.count(episode);
        // Los estantes: qué se está mirando.
        x = LEFT;
        y = TOP + 88;
        for (Page.Kind kind : SHELVES) {
            List<Page> pages = shelf(episode, kind);
            if (pages.isEmpty()) {
                continue;
            }
            Component name = hand("screen.finalera.kind." + kind.name().toLowerCase(Locale.ROOT));
            row(graphics, name, x, y, mouseX, mouseY, shelf == kind, () -> shelf = kind);
            if (shelf == kind) {
                graphics.fill(x, y + 10, x + font.width(name), y + 11, RUST);
            }
            if (pages.stream().anyMatch(fresh::contains)) {
                graphics.drawString(font, styled(Component.literal("*"), HAND), x + font.width(name) + 1, y - 1, RUST, false);
            }
            x += font.width(name) + 11;
        }
        count(graphics, notes, episode, LEFT + COLUMN, y);
        if (found == all) {
            image(graphics, picture("done"), LEFT + COLUMN - 14, TOP - 1, 14, 12);
        }
        renderShelf(graphics, notes, shelf(episode, shelf), TOP + 103, mouseX, mouseY);
        renderPage(graphics, notes, mouseX, mouseY);
    }

    private void renderShelf(GuiGraphics graphics, FieldNotes notes, List<Page> pages, int top, int mouseX, int mouseY) {
        // Los casilleros más grandes con los que entran todos.
        int high = BOTTOM - top - 1;
        int cell = 27;
        while (cell > 12 && COLUMN / cell * (high / cell) < pages.size()) {
            cell--;
        }
        int columns = COLUMN / cell;
        for (int i = 0; i < pages.size(); i++) {
            Page page = pages.get(i);
            int x = LEFT + i % columns * cell;
            int y = top + i / columns * cell;
            int side = cell - 2;
            Link link = new Link(x, y, side, side, () -> select(page));
            links.add(link);
            boolean has = notes.has(page);
            graphics.setColor(1.0F, 1.0F, 1.0F, has ? 1.0F : 0.55F);
            image(graphics, picture("cell"), x, y, side, side);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (!has) {
                Component unknown = styled(Component.literal("?"), PAGE);
                graphics.drawString(font, unknown, x + (side - font.width(unknown)) / 2 + 1, y + side / 2 - 5, FADED, false);
            } else if (page.kind == Page.Kind.ANIMAL) {
                image(graphics, picture("small/" + page.id()), x + 1, y + 1, side - 2, side - 2);
            } else {
                item(graphics, page, x + side / 2.0F, y + side / 2.0F, (side - 5) / 16.0F, 0.0F);
            }
            if (has && link.contains(mouseX, mouseY)) {
                graphics.fill(x + 1, y + 1, x + side - 1, y + side - 1, 0x28A6481E);
                tip = page.title();
            }
            if (page == selected || fresh.contains(page)) {
                // Por delante de los objetos.
                graphics.pose().pushPose();
                graphics.pose().translate(0.0F, 0.0F, 200.0F);
                if (page == selected) {
                    image(graphics, picture("ring"), x - 3, y - 3, side + 6, side + 6);
                }
                if (fresh.contains(page)) {
                    graphics.drawString(font, styled(Component.literal("*"), PAGE), x + side - 5, y - 2, RUST, false);
                }
                graphics.pose().popPose();
            }
        }
    }

    private static void item(GuiGraphics graphics, Page page, float x, float y, float size, float degrees) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        graphics.renderItem(page.icon(), -8, -8);
        graphics.pose().popPose();
    }

    private void renderPage(GuiGraphics graphics, FieldNotes notes, int mouseX, int mouseY) {
        if (!notes.has(selected)) {
            title(graphics, Component.literal("???"), RIGHT, FADED);
            graphics.setColor(1.0F, 1.0F, 1.0F, 0.7F);
            image(graphics, picture("cell"), RIGHT + 27, TOP + 28, 110, 66);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            Component unknown = styled(Component.literal("?"), TITLE);
            graphics.drawString(font, unknown, RIGHT + (COLUMN - font.width(unknown)) / 2, TOP + 56, FADED, false);
            text(graphics, Component.translatable("screen.finalera.hint." + selected.kind.name().toLowerCase(Locale.ROOT)), RIGHT, TOP + 106, COLUMN, FADED);
            return;
        }
        title(graphics, selected.title(), RIGHT, RUST);
        int y = TOP + 114;
        if (selected.kind == Page.Kind.ANIMAL) {
            Link link = new Link(RIGHT, TOP + 19, COLUMN, 92, () -> alive = !alive);
            links.add(link);
            if (alive) {
                renderAlive(graphics);
            } else {
                image(graphics, picture("art/" + selected.id()), RIGHT + 2, TOP + 19, 160, 90);
            }
            Component note = hand(alive ? "screen.finalera.see_drawn" : "screen.finalera.see_alive");
            graphics.drawString(font, note, RIGHT + (COLUMN - 18 - font.width(note)) / 2, BOTTOM + 2, link.contains(mouseX, mouseY) ? RUST : 0xFFB09A72, false);
        } else if (selected.kind == Page.Kind.PLACE && selected.biome() == null) {
            photo(graphics, TimeMachineScreen.photo(episode), RIGHT + 12, TOP + 29, 138, 1.5F);
        } else {
            // Una muestra pegada con cinta.
            float x = RIGHT + COLUMN / 2.0F;
            float middle = TOP + 66;
            graphics.pose().pushPose();
            tilt(graphics, x, middle, -2.5F);
            image(graphics, picture("card"), (int) x - 42, (int) middle - 37, 86, 80);
            image(graphics, picture("tape"), (int) x - 17, (int) middle - 41, 32, 10);
            graphics.pose().popPose();
            item(graphics, selected, x, middle + 1, 3.0F, -2.5F);
        }
        text(graphics, selected.text(), RIGHT, y, COLUMN, INK);
    }

    private void renderAlive(GuiGraphics graphics) {
        LivingEntity model = model(selected);
        if (model == null) {
            return;
        }
        float size = Math.max(model.getBbHeight(), model.getBbWidth() * 1.3F);
        float turn = 215.0F + 25.0F * Mth.sin(Util.getMillis() / 1600.0F);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.2F).rotateY((float) Math.toRadians(turn));
        // El recorte va en medidas de la ventana, no del libro.
        graphics.enableScissor((int) (originX + RIGHT * scale), (int) (originY + (TOP + 18) * scale), (int) (originX + (RIGHT + COLUMN) * scale), (int) (originY + (TOP + 111) * scale));
        InventoryScreen.renderEntityInInventory(graphics, RIGHT + COLUMN / 2.0F, TOP + 98, 74.0F / size, new Vector3f(), pose, null, model);
        graphics.disableScissor();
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

    // --- los titanes ---

    /** A mano y apurado: ningún renglón perfectamente derecho. */
    private int scribble(GuiGraphics graphics, String key, int x, int y, int color) {
        int row = 0;
        for (FormattedCharSequence line : font.split(styled(Component.translatable(key), PAGE), COLUMN)) {
            graphics.drawString(font, line, x + (key.length() + row * 7) % 3 - 1, y, color, false);
            y += 10;
            row++;
        }
        return y;
    }

    private static void sketch(GuiGraphics graphics, String name, int x, int y, int wide) {
        image(graphics, id("textures/gui/titans/" + name + ".png"), x, y, wide, wide * 9 / 16);
    }

    private void renderTitan(GuiGraphics graphics, int mouseX, int mouseY) {
        TitanLore lore = TitanLore.of(minecraft.player);
        String name = titan.getSerializedName();
        boolean done = lore.beat(titan);
        title(graphics, Component.translatable("entity.finalera.titan_" + name), LEFT, RUST);
        if (done) {
            Component beaten = hand("screen.finalera.titan_done");
            graphics.drawString(font, beaten, LEFT + COLUMN - font.width(beaten), TOP + 20, GREEN, false);
        }
        sketch(graphics, name + (done ? "_full" : "_shadow"), LEFT + (COLUMN - 134) / 2, TOP + 18, 134);
        int y = TOP + 95;
        for (TitanMove move : TitanMove.of(titan)) {
            String key = TitanLore.key(move);
            if (lore.level(move) > 0) {
                note(graphics, key, hand("notebook.finalera.move." + move.id()), LEFT + 8, y, mouseX, mouseY);
                y += 10;
            }
        }
        // Los puntos débiles y lo que se sabe de verdad, abajo de la otra página.
        List<TitanSecret> secrets = TitanSecret.of(titan).stream().filter(secret -> lore.level(secret) > 0).toList();
        int x = RIGHT;
        if (!secrets.isEmpty()) {
            Component label = hand("screen.finalera.titan_secrets");
            graphics.drawString(font, label, x, BOTTOM + 2, FADED, false);
            x += font.width(label) + 10;
            for (TitanSecret secret : secrets) {
                note(graphics, TitanLore.key(secret), styled(Component.literal(String.valueOf(secret.phase)), HAND), x, BOTTOM + 2, mouseX, mouseY);
                x += 15;
            }
        }
        if (done) {
            Component facts = hand("screen.finalera.titan_facts");
            note(graphics, FACTS, facts, LEFT + COLUMN - font.width(facts), BOTTOM + 2, mouseX, mouseY);
        }
        renderEntry(graphics, lore);
    }

    private void note(GuiGraphics graphics, String key, Component text, int x, int y, int mouseX, int mouseY) {
        row(graphics, text, x, y, mouseX, mouseY, key.equals(entry), () -> entry = key);
        if (key.equals(entry)) {
            graphics.fill(x, y + 9, x + font.width(text), y + 10, RUST);
        }
        if (news.contains(key)) {
            // Lo nuevo, con una marca al margen.
            graphics.drawString(font, styled(Component.literal("*"), HAND), x - 6, y, RUST, false);
        }
    }

    private void renderEntry(GuiGraphics graphics, TitanLore lore) {
        if (entry == null) {
            if (TitanMove.of(titan).stream().noneMatch(move -> lore.level(move) > 0)) {
                scribble(graphics, "screen.finalera.titan_empty", RIGHT, TOP + 4, FADED);
                return;
            }
            entry = TitanLore.key(TitanMove.of(titan).stream().filter(move -> lore.level(move) > 0).findFirst().orElseThrow());
        }
        if (entry.equals(FACTS)) {
            title(graphics, Component.translatable("screen.finalera.titan_facts"), RIGHT, RUST);
            int y = scribble(graphics, "notebook.finalera.titan." + titan.getSerializedName() + ".real", RIGHT, TOP + 22, INK);
            scribble(graphics, "notebook.finalera.titan." + titan.getSerializedName() + ".invented", RIGHT, y + 7, RUST);
            return;
        }
        for (TitanMove move : TitanMove.of(titan)) {
            if (TitanLore.key(move).equals(entry)) {
                int y = heading(graphics, "notebook.finalera.move." + move.id(), move.id());
                int level = lore.level(move);
                if (level >= TitanLore.CLUE) {
                    y = scribble(graphics, "notebook.finalera.move." + move.id() + ".clue", RIGHT, y, INK) + 3;
                }
                if (level >= TitanLore.KNOWN) {
                    scribble(graphics, "notebook.finalera.move." + move.id() + ".how", RIGHT, y, BLUE);
                }
                if (level == TitanLore.SEEN) {
                    scribble(graphics, "screen.finalera.titan_seen", RIGHT, y, FADED);
                }
            }
        }
        for (TitanSecret secret : TitanSecret.of(titan)) {
            if (TitanLore.key(secret).equals(entry)) {
                boolean found = lore.level(secret) >= TitanLore.FOUND;
                if (found) {
                    int y = heading(graphics, "notebook.finalera.secret." + secret.id(), secret.id());
                    scribble(graphics, "notebook.finalera.secret." + secret.id() + ".found", RIGHT, y, BLUE);
                } else {
                    // Una pista no trae dibujo: todavía no lo vio.
                    scribble(graphics, "notebook.finalera.secret." + secret.id() + ".hint", RIGHT, TOP + 4, INK);
                }
            }
        }
    }

    private int heading(GuiGraphics graphics, String name, String picture) {
        title(graphics, Component.translatable(name), RIGHT, RUST);
        sketch(graphics, picture, RIGHT + (COLUMN - 142) / 2, TOP + 18, 142);
        return TOP + 100;
    }

    // --- manejo ---

    private void rustle() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = toPageX(mouseX);
        double y = toPageY(mouseY);
        for (Link link : List.copyOf(links)) {
            if (link.contains(x, y)) {
                Object before = place();
                link.action.run();
                if (!before.equals(place()) && turning == 0) {
                    flip(1);
                }
                rustle();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Qué par de hojas está abierto: elegir algo adentro de la misma no da vuelta nada. */
    private Object place() {
        return Arrays.asList(titan, episode, part, sheet);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return scrollY != 0.0 && turn(scrollY < 0.0 ? 1 : -1) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_PAGE_DOWN) {
            turn(1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_PAGE_UP) {
            turn(-1);
            return true;
        }
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void removed() {
        last = new Spot(part, episode, selected, sheet, titan, entry);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
