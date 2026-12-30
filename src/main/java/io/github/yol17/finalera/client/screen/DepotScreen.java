package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.menu.DepotMenu;
import io.github.yol17.finalera.network.DepotPayloads;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.DepotKind;
import io.github.yol17.finalera.ship.DepotWall;
import io.github.yol17.finalera.ship.Interior;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

/** El depósito: pestañas a la izquierda, buscador arriba y lo guardado en el medio. */
public class DepotScreen extends AbstractContainerScreen<DepotMenu> {
    private static final int COLUMNS = 11;
    private static final int ROWS = 5;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 20;
    private static final int BAR_X = GRID_X + COLUMNS * 18 + 4;
    private static final int TAB = 24;
    private static final int KINDS = DepotKind.values().length;
    /** Lo último que eligió, para la próxima vez. */
    private static int tab;
    private static int order;

    /** Con qué pestaña se abre la próxima vez. */
    public static void show(int next) {
        tab = next;
    }

    private record Cell(int id, ItemStack stack, int count, RecipeHolder<?> recipe) {
    }

    private final List<Cell> cells = new ArrayList<>();
    private EditBox search;
    private Button sort;
    private int seen = -1;
    private int scroll;
    /** El toque empezó en algo nuestro: el casillero de abajo no se tiene que enterar cuando suelta. */
    private boolean ours;
    private boolean dragging;

    public DepotScreen(DepotMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 226;
        imageHeight = 214;
    }

    @Override
    protected void init() {
        super.init();
        String text = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, leftPos + 118, topPos + 5, 100, 12, Component.translatable("screen.finalera.depot_search")));
        search.setHint(Component.translatable("screen.finalera.depot_search").withStyle(ChatFormatting.GRAY));
        search.setMaxLength(40);
        search.setValue(text);
        search.setResponder(any -> {
            scroll = 0;
            seen = -1;
        });
        sort = addRenderableWidget(Button.builder(Component.empty(), button -> {
            order = (order + 1) % 3;
            seen = -1;
            name();
        }).bounds(leftPos + 8, topPos + 113, 70, 15).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.finalera.depot_stash"), button -> send(DepotMenu.STASH, 0, 0)).bounds(leftPos + 80, topPos + 113, 58, 15)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.finalera.depot_stash.about"))).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.finalera.depot_sweep"), button -> send(DepotMenu.SWEEP, 0, 0)).bounds(leftPos + 140, topPos + 113, 78, 15)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.finalera.depot_sweep.about"))).build());
        name();
        send(DepotMenu.WATCH, 0, tab == KINDS ? 1 : 0);
        seen = -1;
    }

    private void name() {
        sort.setMessage(Component.translatable("screen.finalera.depot_sort." + order));
    }

    private void send(int action, int id, int amount) {
        PacketDistributor.sendToServer(new DepotPayloads.Act(menu.containerId, action, id, amount));
    }

    private boolean isCrafting() {
        return tab == KINDS && menu.stage >= Depot.CRAFTS;
    }

    // ---------- qué se muestra ----------

    /** Sin mayúsculas ni acentos: "carbon" encuentra "Carbón". */
    private static String plain(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private void refresh() {
        seen = menu.revision;
        cells.clear();
        String wanted = plain(search.getValue());
        if (isCrafting()) {
            for (DepotPayloads.Option option : menu.options) {
                minecraft.level.getRecipeManager().byKey(option.recipe()).ifPresent(recipe -> {
                    ItemStack out = recipe.value().getResultItem(minecraft.level.registryAccess());
                    if (plain(out.getHoverName().getString()).contains(wanted)) {
                        cells.add(new Cell(option.index(), out, out.getCount(), recipe));
                    }
                });
            }
        } else {
            DepotKind kind = DepotKind.values()[tab == KINDS ? 0 : tab];
            for (DepotPayloads.Line line : menu.lines) {
                if (kind.holds(line.kind()) && plain(line.kind().getHoverName().getString()).contains(wanted)) {
                    cells.add(new Cell(line.id(), line.kind(), line.count(), null));
                }
            }
        }
        Comparator<Cell> byName = Comparator.comparing(cell -> plain(cell.stack.getHoverName().getString()));
        Comparator<Cell> byType = Comparator.<Cell>comparingInt(cell -> DepotKind.of(cell.stack).ordinal()).thenComparingInt(cell -> BuiltInRegistries.ITEM.getId(cell.stack.getItem()));
        cells.sort((order == 0 ? byType : order == 1 ? Comparator.<Cell>comparingInt(cell -> -cell.count).thenComparing(byName) : byName).thenComparingInt(Cell::id));
        scroll = Math.clamp(scroll, 0, bottom());
    }

    private int bottom() {
        return Math.max(0, Math.ceilDiv(cells.size(), COLUMNS) - ROWS);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (menu.tellTicks > 0) {
            menu.tellTicks--;
        }
    }

    // ---------- dibujo ----------

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (seen != menu.revision) {
            refresh();
        }
        for (int i = 0; i < KINDS + 2; i++) {
            int x = leftPos - 25;
            int y = topPos + 4 + i * TAB;
            boolean on = i == tab;
            graphics.fill(x, y, leftPos + (on ? 3 : 0), y + TAB - 2, 0xFF20160F);
            graphics.fill(x + 1, y + 1, leftPos + (on ? 3 : 0), y + TAB - 3, on ? 0xFFD9C6A6 : 0xFF9C8468);
        }
        Panels.draw(graphics, menu, leftPos, topPos, imageWidth, imageHeight);
        for (int i = 0; i < KINDS + 2; i++) {
            if (i == tab) {
                graphics.fill(leftPos, topPos + 5 + i * TAB, leftPos + 4, topPos + 1 + (i + 1) * TAB, 0xFFD9C6A6);
            }
            ItemStack icon = i < KINDS ? DepotKind.values()[i].icon() : new ItemStack(i == KINDS ? Items.CRAFTING_TABLE : Items.ANVIL);
            graphics.renderItem(icon, leftPos - 21, topPos + 7 + i * TAB);
            if (i == KINDS && menu.stage < Depot.CRAFTS) {
                graphics.fill(net.minecraft.client.renderer.RenderType.guiOverlay(), leftPos - 24, topPos + 5 + i * TAB, leftPos, topPos + 1 + (i + 1) * TAB, 0xA09C8468);
            }
        }
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            int x = leftPos + GRID_X + i % COLUMNS * 18 - 1;
            int y = topPos + GRID_Y + i / COLUMNS * 18 - 1;
            graphics.fill(x, y, x + 18, y + 18, 0xFF6E5A44);
            graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFF6E9D2);
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFFB8A48C);
        }
        for (int i = 0; i < COLUMNS * ROWS && i + scroll * COLUMNS < cells.size(); i++) {
            Cell cell = cells.get(i + scroll * COLUMNS);
            int x = leftPos + GRID_X + i % COLUMNS * 18;
            int y = topPos + GRID_Y + i / COLUMNS * 18;
            graphics.renderItem(cell.stack, x, y);
            graphics.renderItemDecorations(font, cell.stack.copyWithCount(1), x, y);
            if (cell.count > 1) {
                String text = cell.count < 1000 ? String.valueOf(cell.count) : cell.count / 1000 + "." + cell.count % 1000 / 100 + "k";
                graphics.pose().pushPose();
                graphics.pose().translate(x + 17, y + 17, 200.0F);
                float size = text.length() < 3 ? 1.0F : 0.7F;
                graphics.pose().scale(size, size, 1.0F);
                graphics.drawString(font, text, -font.width(text), -8, 0xFFFFFFFF, true);
                graphics.pose().popPose();
            }
        }
        int track = ROWS * 18 - 2;
        graphics.fill(leftPos + BAR_X, topPos + GRID_Y, leftPos + BAR_X + 6, topPos + GRID_Y + track, 0xFFA8947A);
        int size = Math.max(10, track * ROWS / (bottom() + ROWS));
        int at = bottom() == 0 ? 0 : (track - size) * scroll / bottom();
        graphics.fill(leftPos + BAR_X, topPos + GRID_Y + at, leftPos + BAR_X + 6, topPos + GRID_Y + at + size, bottom() == 0 ? 0xFF9C8468 : 0xFFB4703C);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        Component text = isCrafting() ? Component.translatable("screen.finalera.depot_craft") : Component.translatable("screen.finalera.depot_used", menu.used, menu.spaces);
        graphics.drawString(font, text, 8, 7, menu.used >= menu.spaces && !isCrafting() ? 0xFFA03020 : 0xFF3A2A1C, false);
        if (menu.tellTicks > 0) {
            graphics.drawCenteredString(font, menu.told, imageWidth / 2, imageHeight + 3, 0xFFFFE2A0);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Cell cell = cellAt(mouseX, mouseY);
        int over = tabAt(mouseX, mouseY);
        if (cell != null && menu.getCarried().isEmpty()) {
            if (cell.recipe == null) {
                List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(cell.stack));
                lines.add(Component.translatable("screen.finalera.depot_count", cell.count).withStyle(ChatFormatting.GOLD));
                graphics.renderTooltip(font, lines, cell.stack.getTooltipImage(), mouseX, mouseY);
            } else {
                graphics.renderComponentTooltip(font, recipe(cell), mouseX, mouseY);
            }
        } else if (over >= 0) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable(over < KINDS ? "screen.finalera.depot_kind." + DepotKind.values()[over].id : over == KINDS ? "screen.finalera.depot_craft" : "screen.finalera.improve"));
            if (over == KINDS && menu.stage < Depot.CRAFTS) {
                lines.add(Component.translatable("screen.finalera.depot_locked", Depot.CRAFTS).withStyle(ChatFormatting.GRAY));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    private List<Component> recipe(Cell cell) {
        List<Component> lines = new ArrayList<>();
        lines.add(cell.stack.getHoverName());
        Map<Item, Integer> needs = new LinkedHashMap<>();
        for (Ingredient ingredient : cell.recipe.value().getIngredients()) {
            if (!ingredient.isEmpty()) {
                needs.merge(ingredient.getItems()[0].getItem(), 1, Integer::sum);
            }
        }
        needs.forEach((item, count) -> lines.add(Component.literal(count + " × ").append(item.getDescription()).withStyle(ChatFormatting.GRAY)));
        lines.add(Component.translatable("screen.finalera.depot_craft.how").withStyle(ChatFormatting.GOLD));
        return lines;
    }

    // ---------- toques ----------

    private boolean isOverGrid(double x, double y) {
        return x >= leftPos + GRID_X - 1 && x < leftPos + GRID_X - 1 + COLUMNS * 18 && y >= topPos + GRID_Y - 1 && y < topPos + GRID_Y - 1 + ROWS * 18;
    }

    private Cell cellAt(double x, double y) {
        if (!isOverGrid(x, y)) {
            return null;
        }
        int index = (int) (x - leftPos - GRID_X + 1) / 18 + ((int) (y - topPos - GRID_Y + 1) / 18 + scroll) * COLUMNS;
        return index < cells.size() ? cells.get(index) : null;
    }

    private int tabAt(double x, double y) {
        int index = (int) Math.floor((y - topPos - 4) / TAB);
        return x >= leftPos - 25 && x < leftPos && index >= 0 && index < KINDS + 2 ? index : -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        search.setFocused(false);
        ours = dragging = false;
        int over = tabAt(x, y);
        if (over >= 0) {
            ours = true;
            pick(over);
            return true;
        }
        if (x >= leftPos + BAR_X && x < leftPos + BAR_X + 6 && y >= topPos + GRID_Y && y < topPos + GRID_Y + ROWS * 18) {
            ours = dragging = true;
            slide(y);
            return true;
        }
        if (isOverGrid(x, y)) {
            ours = true;
            Cell cell = cellAt(x, y);
            if (cell != null && cell.recipe != null) {
                send(DepotMenu.CRAFT, cell.id, hasShiftDown() ? cell.stack.getMaxStackSize() : 1);
            } else if (!menu.getCarried().isEmpty()) {
                send(DepotMenu.PUT, 0, button == 1 ? 1 : 0);
            } else if (cell != null) {
                int most = Math.min(cell.count, cell.stack.getMaxStackSize());
                send(hasShiftDown() ? DepotMenu.TAKE_BAG : DepotMenu.TAKE, cell.id, button == 1 ? Math.max(1, most / 2) : most);
            }
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    private void pick(int over) {
        if (over == KINDS + 1) {
            BlockPos mouth = DepotWall.mouth(Interior.centerOf(minecraft.player.blockPosition()));
            minecraft.player.closeContainer();
            ClientScreens.openUpgrade(mouth);
            return;
        }
        if (over == KINDS && menu.stage < Depot.CRAFTS) {
            return;
        }
        tab = over;
        scroll = 0;
        seen = -1;
        send(DepotMenu.WATCH, 0, tab == KINDS ? 1 : 0);
        minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void slide(double y) {
        scroll = Math.clamp(Math.round((y - topPos - GRID_Y) / (ROWS * 18 - 2) * bottom()), 0, bottom());
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (ours) {
            ours = dragging = false;
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (ours) {
            if (dragging) {
                slide(y);
            }
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy), 0, bottom());
        return true;
    }

    /** Escribiendo en el buscador, la letra de abrir el inventario no cierra. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != 256 && search.canConsumeInput()) {
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
