package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.CreativeSection;
import io.github.yol17.finalera.registry.ModCreativeTabs;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/** Los botones de secciones al costado de la pestaña del mod en el menú creativo. Qué va en cada una está en CreativeSection. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class CreativeMenu {
    private static final ResourceLocation PARTS = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/creative_parts.png");
    private static final int WIDTH = 23;
    private static final int HEIGHT = 20;
    private static final int COLUMNS = 2;
    /** Lo que entra en la grilla del juego. */
    private static final int SHOWN = 45;
    private static final int INK = 0xFFF0DDB4;

    /** Un botón: una sección, o sin sección, Todo o Novedades. */
    private record Button(CreativeSection section, boolean news, int column, int row) {
        int x(CreativeModeInventoryScreen screen) {
            return screen.getGuiLeft() - (COLUMNS - column) * WIDTH;
        }

        int y(CreativeModeInventoryScreen screen) {
            return screen.getGuiTop() - 2 + row * HEIGHT;
        }

        boolean holds(CreativeModeInventoryScreen screen, double mouseX, double mouseY) {
            return mouseX >= x(screen) && mouseX < x(screen) + WIDTH && mouseY >= y(screen) && mouseY < y(screen) + HEIGHT;
        }

        boolean isOn() {
            return news ? onlyNews : section == null ? !onlyNews && CHOSEN.isEmpty() : CHOSEN.contains(section);
        }

        Component title() {
            return section != null ? section.title() : Component.translatable(news ? "menu.finalera.news" : "menu.finalera.all");
        }
    }

    private static final Set<CreativeSection> CHOSEN = EnumSet.noneOf(CreativeSection.class);
    private static boolean onlyNews;

    private static boolean isOurs(Screen screen) {
        return screen instanceof CreativeModeInventoryScreen && CreativeModeInventoryScreen.selectedTab == ModCreativeTabs.MAIN.get();
    }

    private static List<Button> buttons() {
        List<Button> all = new ArrayList<>();
        all.add(new Button(null, false, 0, 0));
        all.add(new Button(null, true, 1, 0));
        for (CreativeSection section : CreativeSection.values()) {
            if (section != CreativeSection.UNSORTED || ModItems.ITEMS.getEntries().stream().anyMatch(item -> CreativeSection.of(item.get()) == CreativeSection.UNSORTED)) {
                all.add(new Button(section, false, all.size() % COLUMNS, all.size() / COLUMNS));
            }
        }
        return all;
    }

    private static boolean fits(ItemStack stack) {
        return onlyNews ? MenuMemory.isNovelty(stack.getItem()) : CHOSEN.isEmpty() || CHOSEN.contains(CreativeSection.of(stack.getItem()));
    }

    /** Deja en la grilla solo lo de la sección elegida. */
    public static void fill(CreativeModeInventoryScreen screen) {
        if (!isOurs(screen)) {
            return;
        }
        NonNullList<ItemStack> items = screen.getMenu().items;
        items.clear();
        ModCreativeTabs.MAIN.get().getDisplayItems().stream().filter(CreativeMenu::fits).forEach(items::add);
        screen.scrollOffs = 0.0F;
        screen.getMenu().scrollTo(0.0F);
    }

    /** Elige una sección. Sumando, se agrega a las que ya están o se saca. Sin sección es Todo, o Novedades. */
    public static void choose(CreativeModeInventoryScreen screen, CreativeSection section, boolean news, boolean adding) {
        boolean had = section != null && CHOSEN.contains(section);
        if (!adding || section == null) {
            CHOSEN.clear();
        }
        onlyNews = news;
        if (section != null) {
            if (adding && had) {
                CHOSEN.remove(section);
            } else {
                CHOSEN.add(section);
            }
        }
        fill(screen);
    }

    @SubscribeEvent
    public static void onBackground(ContainerScreenEvent.Render.Background event) {
        if (!isOurs(event.getContainerScreen())) {
            return;
        }
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        for (Button button : buttons()) {
            int x = button.x(screen);
            int y = button.y(screen);
            boolean on = button.isOn();
            int look = on ? 2 : button.holds(screen, event.getMouseX(), event.getMouseY()) ? 1 : 0;
            part(graphics, x, y, look * 24, 0, WIDTH, HEIGHT);
            if (button.section() != null) {
                graphics.renderItem(button.section().icon(), x + 4, y + 2);
            } else {
                part(graphics, x + 4, y + 2, button.news() ? 16 : 0, 24, 16, 16);
            }
        }
        // La perilla de la barra, encima de la del juego.
        int travel = (int) (95.0F * screen.scrollOffs);
        part(graphics, screen.getGuiLeft() + 175, screen.getGuiTop() + 18 + travel, screen.getMenu().items.size() > SHOWN ? 36 : 50, 24, 12, 15);
    }

    /** La pestaña de arriba, de cuero como el resto. El dibujo del juego queda abajo y el ícono, arriba. */
    public static void tab(CreativeModeInventoryScreen screen, GuiGraphics graphics, CreativeModeTab tab, int column) {
        if (tab == ModCreativeTabs.MAIN.get()) {
            part(graphics, screen.getGuiLeft() + column, screen.getGuiTop() - 28, CreativeModeInventoryScreen.selectedTab == tab ? 28 : 0, 44, 26, 32);
        }
    }

    /** Los dibujos están al doble de detalle: 256 de lado para 128 de pantalla. */
    private static void part(GuiGraphics graphics, int x, int y, int u, int v, int width, int height) {
        graphics.blit(PARTS, x, y, width, height, u * 2.0F, v * 2.0F, width * 2, height * 2, 256, 256);
    }

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!isOurs(event.getContainerScreen())) {
            return;
        }
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getContainerScreen();
        GuiGraphics graphics = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        List<Button> buttons = buttons();
        List<Button> on = buttons.stream().filter(Button::isOn).toList();
        Component title = on.size() == 1 ? on.getFirst().title() : Component.translatable("menu.finalera.several", on.size());
        graphics.drawString(font, title, 9, 6, INK, true);
        if (onlyNews && screen.getMenu().items.isEmpty()) {
            Component none = Component.translatable("menu.finalera.nothing_new");
            graphics.drawString(font, none, 90 - font.width(none) / 2, 58, 0xFF4A3420, false);
        }
        Slot under = screen.getSlotUnderMouse();
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 300.0F);
        for (int i = 0; i < SHOWN; i++) {
            Slot slot = screen.getMenu().slots.get(i);
            if (slot.hasItem() && MenuMemory.isUnseen(slot.getItem().getItem())) {
                if (slot == under) {
                    MenuMemory.see(slot.getItem().getItem());
                } else {
                    part(graphics, slot.x + 11, slot.y - 1, 64, 24, 6, 6);
                }
            }
        }
        // Cuántas cosas nuevas quedan por mirar.
        int unseen = MenuMemory.unseen();
        if (unseen > 0) {
            Button news = buttons.get(1);
            String count = unseen > 99 ? "99+" : Integer.toString(unseen);
            int right = news.x(screen) - screen.getGuiLeft() + WIDTH - 1;
            int top = news.y(screen) - screen.getGuiTop() + 10;
            graphics.fill(right - font.width(count) - 2, top - 1, right, top + 8, 0xE02A190E);
            graphics.drawString(font, count, right - font.width(count) - 1, top, 0xFFFFD36A, false);
        }
        graphics.pose().popPose();
    }

    @SubscribeEvent
    public static void onTooltip(ScreenEvent.Render.Post event) {
        if (!isOurs(event.getScreen())) {
            return;
        }
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getScreen();
        for (Button button : buttons()) {
            if (button.holds(screen, event.getMouseX(), event.getMouseY())) {
                List<Component> lines = new ArrayList<>();
                lines.add(button.title());
                if (button.news()) {
                    lines.add(Component.translatable("menu.finalera.news.hint").withStyle(ChatFormatting.GRAY));
                } else if (button.section() == CreativeSection.UNSORTED) {
                    lines.add(Component.translatable("menu.finalera.unsorted.hint").withStyle(ChatFormatting.GRAY));
                } else if (button.section() != null) {
                    lines.add(Component.translatable("menu.finalera.hint").withStyle(ChatFormatting.GRAY));
                }
                event.getGuiGraphics().renderComponentTooltip(Minecraft.getInstance().font, lines, event.getMouseX(), event.getMouseY());
            }
        }
    }

    @SubscribeEvent
    public static void onPress(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!isOurs(event.getScreen())) {
            return;
        }
        CreativeModeInventoryScreen screen = (CreativeModeInventoryScreen) event.getScreen();
        for (Button button : buttons()) {
            if (button.holds(screen, event.getMouseX(), event.getMouseY())) {
                if (button.news() && event.getButton() == 1) {
                    MenuMemory.seeAll();
                } else {
                    choose(screen, button.section(), button.news(), Screen.hasShiftDown());
                }
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.1F));
                // Que no lo tome como un clic afuera: tiraría lo que se lleva en la mano.
                event.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onRelease(ScreenEvent.MouseButtonReleased.Pre event) {
        if (isOurs(event.getScreen()) && over((CreativeModeInventoryScreen) event.getScreen(), event.getMouseX(), event.getMouseY())) {
            event.setCanceled(true);
        }
    }

    /** Con la rueda arriba de los botones se pasa de una sección a la otra. */
    @SubscribeEvent
    public static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!isOurs(event.getScreen()) || !over((CreativeModeInventoryScreen) event.getScreen(), event.getMouseX(), event.getMouseY()) || event.getScrollDeltaY() == 0.0) {
            return;
        }
        List<Button> buttons = buttons();
        int now = 0;
        while (now < buttons.size() - 1 && !buttons.get(now).isOn()) {
            now++;
        }
        Button next = buttons.get(Math.floorMod(now - (int) Math.signum(event.getScrollDeltaY()), buttons.size()));
        choose((CreativeModeInventoryScreen) event.getScreen(), next.section(), next.news(), false);
        event.setCanceled(true);
    }

    private static boolean over(CreativeModeInventoryScreen screen, double mouseX, double mouseY) {
        return buttons().stream().anyMatch(button -> button.holds(screen, mouseX, mouseY));
    }

    @SubscribeEvent
    public static void onClose(ScreenEvent.Closing event) {
        if (event.getScreen() instanceof CreativeModeInventoryScreen) {
            MenuMemory.save();
        }
    }

    private CreativeMenu() {
    }
}
