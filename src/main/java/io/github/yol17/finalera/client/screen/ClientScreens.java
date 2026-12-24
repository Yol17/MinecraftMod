package io.github.yol17.finalera.client.screen;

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

    private ClientScreens() {
    }
}
