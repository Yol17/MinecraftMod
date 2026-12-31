package io.github.yol17.finalera.client.screen;

import io.github.yol17.finalera.ship.Room;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Puerta de entrada a las pantallas: el código común solo la toca del lado del cliente. */
public final class ClientScreens {
    public static void openNotebook() {
        Minecraft.getInstance().setScreen(new NotebookScreen());
    }

    public static void openTimeMachine(BlockPos pos) {
        Minecraft.getInstance().setScreen(new TimeMachineScreen(pos));
    }

    public static void openRoom(BlockPos pos) {
        Minecraft.getInstance().setScreen(new RoomScreen(pos));
    }

    /** El último cofre personal que tocó: su ventana es la de cualquier cofre y no sabe dónde está. */
    private static BlockPos chest;

    public static void openUpgrade(BlockPos pos) {
        Minecraft.getInstance().setScreen(new RoomScreen(pos));
    }

    public static void openCollections(BlockPos pos) {
        Minecraft.getInstance().setScreen(new CollectionScreen(pos));
    }

    public static void touched(BlockPos pos) {
        chest = pos;
    }

    /** Le agrega el botón de mejorar a la ventana del cofre personal. */
    public static void onInit(net.neoforged.neoforge.client.event.ScreenEvent.Init.Post event) {
        if (chest != null && event.getScreen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen
                && screen.getTitle().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents title && title.getKey().equals("block.finalera.cabin_chest")) {
            event.addListener(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.translatable("screen.finalera.improve"), button -> {
                Minecraft.getInstance().player.closeContainer();
                openUpgrade(chest);
            }).bounds(screen.getGuiLeft() + screen.getXSize() - 64, screen.getGuiTop() - 18, 60, 16).build());
        }
    }

    public static void openStation(BlockPos pos, Room room) {
        Minecraft.getInstance().setScreen(new StationScreen(pos, room));
    }

    private ClientScreens() {
    }
}
