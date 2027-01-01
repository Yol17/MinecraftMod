package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.client.CreativeMenu;
import io.github.yol17.finalera.client.MenuMemory;
import io.github.yol17.finalera.registry.CreativeSection;
import io.github.yol17.finalera.registry.ModCreativeTabs;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.level.GameType;

/** Fotos del menú creativo, escena «menu». */
final class FotosMenu {
    static void run(Minecraft mc, int ticks) throws Exception {
        if (ticks == 40) {
            Fotografo.onServer(mc, player -> {
                player.setGameMode(GameType.CREATIVE);
                player.serverLevel().setDayTime(5000);
            });
        }
        if (ticks == 80) {
            mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false));
        }
        if (ticks < 90 || !(mc.screen instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        switch (ticks) {
            case 90 -> {
                // La pestaña del mod está en la página de atrás.
                screen.children().stream().filter(Button.class::isInstance).map(Button.class::cast).filter(button -> button.getMessage().getString().equals(">")).findFirst().ifPresent(Button::onPress);
                screen.selectTab(ModCreativeTabs.MAIN.get());
            }
            case 100 -> Fotografo.shoot(mc, "menu_1_todo");
            case 101 -> CreativeMenu.choose(screen, null, true, false);
            case 110 -> Fotografo.shoot(mc, "menu_2_novedades");
            case 111 -> CreativeMenu.choose(screen, CreativeSection.GEAR, false, false);
            case 120 -> Fotografo.shoot(mc, "menu_3_equipo");
            case 121 -> CreativeMenu.choose(screen, CreativeSection.TREES, false, false);
            case 130 -> Fotografo.shoot(mc, "menu_4_arboles");
            case 131 -> {
                CreativeMenu.choose(screen, CreativeSection.SEA, false, false);
                CreativeMenu.choose(screen, CreativeSection.CAVES, false, true);
            }
            case 140 -> Fotografo.shoot(mc, "menu_5_dos_juntas");
            case 141 -> {
                var window = mc.getWindow();
                double scale = window.getGuiScale();
                org.lwjgl.glfw.GLFW.glfwSetCursorPos(window.getWindow(), (screen.getGuiLeft() - 12) * scale, (screen.getGuiTop() + 66) * scale);
                // Un clic de verdad en el botón del mar, y que no salga nada de la mano.
                double x = screen.getGuiLeft() - 12;
                double y = screen.getGuiTop() + 8;
                boolean canceled = net.neoforged.neoforge.client.ClientHooks.onScreenMouseClickedPre(screen, x, y, 0);
                System.out.println("MENU clic cancelado " + canceled + ", quedaron " + screen.getMenu().items.size());
            }
            case 150 -> Fotografo.shoot(mc, "menu_6_cartel");
            case 152 -> {
                // Como si se cerrara el juego y se abriera con una versión que suma el ámbar.
                MenuMemory.seeAll();
                MenuMemory.reload();
                int seen = MenuMemory.unseen();
                var file = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("finalera-menu.txt");
                java.nio.file.Files.write(file, java.nio.file.Files.readAllLines(file).stream().filter(line -> !line.startsWith("amber ")).toList());
                MenuMemory.reload();
                long news = ModItems.ITEMS.getEntries().stream().filter(item -> MenuMemory.isNovelty(item.get())).count();
                System.out.println("MENU visto todo quedan " + seen + "; con una cosa nueva: sin mirar " + MenuMemory.unseen() + ", novedades " + news + ", es el ámbar " + MenuMemory.isNovelty(ModItems.AMBER.get()));
                CreativeMenu.choose(screen, null, true, false);
            }
            case 160 -> Fotografo.shoot(mc, "menu_7_version_nueva");
            case 165 -> {
                System.out.println("FOTO listo");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private FotosMenu() {
    }
}
